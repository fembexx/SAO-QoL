package core;

import java.io.File;
import java.io.InputStream;
import java.lang.instrument.ClassDefinition;
import java.lang.instrument.Instrumentation;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;

/**
 * Hot-reloadable entry point invoked by QoLAgent's ChildFirstLoader.
 * Launches CoreEngine + Mapper inside an isolated URLClassLoader parented directly to
 * PlatformClassLoader (bypassing any stale AppClassLoader classes from previous hot-injections
 * in the same Minecraft session), after ensuring bootstrap hook singletons are available.
 */
public final class QoLCore {

    private volatile URLClassLoader engineLoader;
    private volatile Object engineInstance;

    public QoLCore() {}

    public void install(Instrumentation inst) throws Exception {
        ensureClassBootstrapped(inst, "painting.PaintingHook", "/painting/PaintingHook.class", "Painting-hook-cls-");
        ensureClassBootstrapped(inst, "painting.PaintingColorCheck", "/painting/PaintingColorCheck.class", "Painting-colorchk-cls-");
        ensureClassBootstrapped(inst, "painting.PaintingOverlay", "/painting/PaintingOverlay.class", "Painting-overlay-cls-");
        ensureClassBootstrapped(inst, "painting.PaintingPan", "/painting/PaintingPan.class", "Painting-pan-cls-");
        ensureClassBootstrapped(inst, "blacksmithing.BlacksmithHook", "/blacksmithing/BlacksmithHook.class", "Painting-bshook-cls-");
        ensureClassBootstrapped(inst, "blacksmithing.BlacksmithOverlay", "/blacksmithing/BlacksmithOverlay.class", "Painting-bsoverlay-cls-");
        ensureClassBootstrapped(inst, "blacksmithing.BlacksmithOverlay$BlueprintGrid", "/blacksmithing/BlacksmithOverlay$BlueprintGrid.class", "Painting-bsovgrid-cls-");
        ensureClassBootstrapped(inst, "blacksmithing.BlacksmithOverlay$StepBuilder", "/blacksmithing/BlacksmithOverlay$StepBuilder.class", "Painting-bsovstep-cls-");
        ensureClassBootstrapped(inst, "blacksmithing.BlacksmithOverlay$UiBlueprintSummary", "/blacksmithing/BlacksmithOverlay$UiBlueprintSummary.class", "Painting-bsovsum-cls-");
        ensureClassBootstrapped(inst, "blacksmithing.BlacksmithOverlay$UiStepInfo", "/blacksmithing/BlacksmithOverlay$UiStepInfo.class", "Painting-bsovinfo-cls-");
        ensureClassBootstrapped(inst, "blacksmithing.BlacksmithQuad", "/blacksmithing/BlacksmithQuad.class", "Painting-bsquad-cls-");
        ensureClassBootstrapped(inst, "blacksmithing.AnvilInspectHook", "/blacksmithing/AnvilInspectHook.class", "Painting-anvilhook-cls-");
        ensureClassBootstrapped(inst, "misc.MenuInspectExtents", "/misc/MenuInspectExtents.class", "Painting-menuextents-cls-");
        ensureClassBootstrapped(inst, "misc.MenuInspectHook", "/misc/MenuInspectHook.class", "Painting-menuinspect-cls-");
        ensureClassBootstrapped(inst, "fishing.FishingHudHook", "/fishing/FishingHudHook.class", "Painting-fishhook-cls-");
        redefineLoadedAppAgentIfPossible(inst);

        URL selfUrl = QoLCore.class.getProtectionDomain().getCodeSource().getLocation();
        boolean isUninjectJar = selfUrl != null && selfUrl.getPath() != null
                && selfUrl.getPath().contains("-uninject-");

        URLClassLoader loader = new URLClassLoader(new URL[] { selfUrl }, ClassLoader.getPlatformClassLoader());
        preloadEngineClasses(selfUrl, loader);
        Class<?> engineCls = Class.forName("core.CoreEngine", true, loader);
        Object engine = engineCls.getDeclaredConstructor().newInstance();

        if (isUninjectJar) {
            try {
                engineCls.getMethod("forceUninstallAll", Instrumentation.class).invoke(engine, inst);
            } finally {
                try {
                    loader.close();
                } catch (Exception ignored) {
                }
            }
            return;
        }

        this.engineLoader = loader;
        this.engineInstance = engine;
        engineCls.getMethod("install", Instrumentation.class).invoke(engine, inst);
    }

    private static void redefineLoadedAppAgentIfPossible(Instrumentation inst) {
        if (!inst.isRedefineClassesSupported()) {
            return;
        }
        try (InputStream is = QoLCore.class.getResourceAsStream("/core/QoLAgent.class")) {
            if (is == null) {
                return;
            }
            byte[] agentBytes = is.readAllBytes();
            for (Class<?> cls : inst.getAllLoadedClasses()) {
                if ("core.QoLAgent".equals(cls.getName()) && inst.isModifiableClass(cls)) {
                    inst.redefineClasses(new ClassDefinition(cls, agentBytes));
                    break;
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void preloadEngineClasses(URL jarUrl, ClassLoader loader) {
        if (jarUrl == null) {
            return;
        }
        try {
            File f = new File(jarUrl.toURI());
            if (!f.isFile()) {
                return;
            }
            try (JarFile jf = new JarFile(f)) {
                Enumeration<JarEntry> en = jf.entries();
                while (en.hasMoreElements()) {
                    JarEntry je = en.nextElement();
                    String name = je.getName();
                    if (!name.endsWith(".class")) {
                        continue;
                    }
                    if (name.startsWith("core/CoreEngine") || name.startsWith("mapper/")) {
                        String dot = name.substring(0, name.length() - 6).replace('/', '.');
                        try {
                            Class.forName(dot, false, loader);
                        } catch (Throwable ignored) {
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public void uninstall(Instrumentation inst) throws Exception {
        Object engine = this.engineInstance;
        URLClassLoader loader = this.engineLoader;
        this.engineInstance = null;
        this.engineLoader = null;
        try {
            if (engine != null) {
                engine.getClass().getMethod("uninstall", Instrumentation.class).invoke(engine, inst);
            }
        } finally {
            if (loader != null) {
                try {
                    loader.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static void ensureClassBootstrapped(
            Instrumentation inst,
            String dotName,
            String resourcePath,
            String tempPrefix) throws Exception {
        try {
            Class<?> existing = Class.forName(dotName, false, null);
            if (inst.isRedefineClassesSupported()) {
                try (InputStream is = QoLCore.class.getResourceAsStream(resourcePath)) {
                    if (is != null) {
                        inst.redefineClasses(new ClassDefinition(existing, is.readAllBytes()));
                    }
                } catch (Throwable ignored) {
                }
            }
            return;
        } catch (ClassNotFoundException ignored) {
        }
        String entryName = resourcePath.startsWith("/") ? resourcePath.substring(1) : resourcePath;
        try (InputStream is = QoLCore.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                return;
            }
            byte[] bytes = is.readAllBytes();
            Path tmp = Files.createTempFile(tempPrefix, ".jar");
            tmp.toFile().deleteOnExit();
            try (JarOutputStream jos = new JarOutputStream(Files.newOutputStream(tmp))) {
                jos.putNextEntry(new JarEntry(entryName));
                jos.write(bytes);
                jos.closeEntry();
            }
            inst.appendToBootstrapClassLoaderSearch(new JarFile(tmp.toFile()));
        }
    }
}
