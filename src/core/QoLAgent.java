package core;

import java.io.File;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.instrument.Instrumentation;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;

/**
 * Thin, stable Java agent shim.
 * Loads Hook, Overlay, and Pan into the bootstrap classloader once, and loads
 * QoLCore plus Mapper in a child-first URLClassLoader so a rebuilt JAR
 * can be hot-reloaded or cleanly uninjected without restarting Minecraft.
 */
public final class QoLAgent {

    private static volatile boolean hookBootstrapped = false;
    private static volatile URLClassLoader activeLoader = null;
    private static volatile Object activeCore = null;

    private QoLAgent() {}

    public static synchronized void agentmain(String agentArgs, Instrumentation inst) throws Exception {
        try {
            if (!hookBootstrapped) {
                File hookJar = createBootstrapHookJar();
                inst.appendToBootstrapClassLoaderSearch(new JarFile(hookJar));
                hookBootstrapped = true;
            }

            if ("uninject".equals(agentArgs)) {
                uninstallActive(inst);
                return;
            }

            if (agentArgs == null || agentArgs.isBlank()) {
                throw new IllegalArgumentException("Missing agent jar path argument");
            }
            File coreJar = new File(agentArgs);
            if (!coreJar.isFile()) {
                throw new IllegalArgumentException("Agent jar not found: " + agentArgs);
            }

            uninstallActive(inst);

            ChildFirstLoader loader = new ChildFirstLoader(
                    new URL[] { coreJar.toURI().toURL() },
                    QoLAgent.class.getClassLoader());
            Class<?> coreClass = Class.forName("core.QoLCore", true, loader);
            Object core = coreClass.getDeclaredConstructor().newInstance();
            if (coreJar.getName().contains("-uninject-")) {
                try {
                    coreClass.getMethod("install", Instrumentation.class).invoke(core, inst);
                } finally {
                    try {
                        loader.close();
                    } catch (Exception ignored) {
                    }
                }
                return;
            }
            activeLoader = loader;
            activeCore = core;
            coreClass.getMethod("install", Instrumentation.class).invoke(core, inst);
        } catch (Throwable t) {
            logError("agentmain failed", t);
            throw t;
        }
    }

    private static void uninstallActive(Instrumentation inst) {
        Object core = activeCore;
        URLClassLoader loader = activeLoader;
        activeCore = null;
        activeLoader = null;

        if (core != null) {
            try {
                core.getClass().getMethod("uninstall", Instrumentation.class).invoke(core, inst);
            } catch (Throwable t) {
                logError("uninstall failed", t);
            }
        }
        if (loader != null) {
            try {
                loader.close();
            } catch (Exception ignored) {
            }
        }
    }

    static void logError(String msg, Throwable t) {
        System.err.println("[SAO-QoL-Tool] " + msg + ": " + t);
        t.printStackTrace(System.err);
        try {
            StringWriter sw = new StringWriter();
            sw.append(msg).append('\n');
            t.printStackTrace(new PrintWriter(sw));
            Files.writeString(Path.of(System.getProperty("java.io.tmpdir"), "Painting-agent.log"), sw.toString());
        } catch (Exception ignored) {
        }
    }

    private static File createBootstrapHookJar() throws Exception {
        Path tempHookJar = Files.createTempFile("Painting-hook-", ".jar");
        tempHookJar.toFile().deleteOnExit();
        try (JarOutputStream jos = new JarOutputStream(Files.newOutputStream(tempHookJar))) {
            writeResourceToJar(jos, "painting/PaintingHook.class");
            writeResourceToJar(jos, "painting/PaintingColorCheck.class");
            writeResourceToJar(jos, "painting/PaintingOverlay.class");
            writeResourceToJar(jos, "painting/PaintingPan.class");
            writeResourceToJar(jos, "blacksmithing/BlacksmithHook.class");
            writeResourceToJar(jos, "blacksmithing/BlacksmithOverlay.class");
            writeResourceToJar(jos, "blacksmithing/BlacksmithOverlay$BlueprintGrid.class");
            writeResourceToJar(jos, "blacksmithing/BlacksmithOverlay$StepBuilder.class");
            writeResourceToJar(jos, "blacksmithing/BlacksmithOverlay$UiBlueprintSummary.class");
            writeResourceToJar(jos, "blacksmithing/BlacksmithOverlay$UiStepInfo.class");
            writeResourceToJar(jos, "blacksmithing/BlacksmithQuad.class");
            writeResourceToJar(jos, "blacksmithing/AnvilInspectHook.class");
            writeResourceToJar(jos, "misc/MenuInspectExtents.class");
            writeResourceToJar(jos, "misc/MenuInspectHook.class");
            writeResourceToJar(jos, "fishing/FishingHudHook.class");
        }
        return tempHookJar.toFile();
    }

    private static void writeResourceToJar(JarOutputStream jos, String entryPath) throws Exception {
        try (InputStream is = QoLAgent.class.getResourceAsStream("/" + entryPath)) {
            if (is == null) {
                throw new IllegalStateException("Missing /" + entryPath + " resource");
            }
            jos.putNextEntry(new JarEntry(entryPath));
            jos.write(is.readAllBytes());
            jos.closeEntry();
        }
    }

    private static final class ChildFirstLoader extends URLClassLoader {

        ChildFirstLoader(URL[] urls, ClassLoader parent) {
            super(urls, parent);
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            synchronized (getClassLoadingLock(name)) {
                Class<?> loaded = findLoadedClass(name);
                if (loaded != null) {
                    if (resolve) {
                        resolveClass(loaded);
                    }
                    return loaded;
                }
                if (name.startsWith("core.QoLCore")
                        || name.startsWith("core.CoreEngine")
                        || name.startsWith("mapper.")) {
                    try {
                        Class<?> c = findClass(name);
                        if (resolve) {
                            resolveClass(c);
                        }
                        return c;
                    } catch (ClassNotFoundException ignored) {
                        // Fall through to parent
                    }
                }
                return super.loadClass(name, resolve);
            }
        }
    }
}
