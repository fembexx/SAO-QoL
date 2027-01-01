package core;

import blacksmithing.AnvilInspectHook;
import blacksmithing.BlacksmithHook;
import blacksmithing.BlacksmithOverlay;
import blacksmithing.BlacksmithQuad;
import fishing.FishingHudHook;
import mapper.Mapper;
import misc.MenuInspectExtents;
import misc.MenuInspectHook;
import painting.PaintingColorCheck;
import painting.PaintingHook;
import painting.PaintingOverlay;
import painting.PaintingPan;

import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassHierarchyResolver;
import java.lang.classfile.ClassModel;
import java.lang.classfile.ClassTransform;
import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeModel;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.Label;
import java.lang.classfile.MethodModel;
import java.lang.classfile.MethodTransform;
import java.lang.classfile.Opcode;
import java.lang.classfile.TypeKind;
import java.lang.classfile.instruction.ConstantInstruction;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.StoreInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.MethodTypeDesc;
import java.lang.instrument.ClassDefinition;
import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.lang.invoke.MethodHandles;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.ProtectionDomain;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;

import static java.lang.constant.ConstantDescs.CD_boolean;
import static java.lang.constant.ConstantDescs.CD_byte;
import static java.lang.constant.ConstantDescs.CD_double;
import static java.lang.constant.ConstantDescs.CD_float;
import static java.lang.constant.ConstantDescs.CD_int;
import static java.lang.constant.ConstantDescs.CD_long;
import static java.lang.constant.ConstantDescs.CD_Object;
import static java.lang.constant.ConstantDescs.CD_String;
import static java.lang.constant.ConstantDescs.CD_void;

/**
 * Hot-reloadable transformer core loaded in a child-first URLClassLoader by QoLAgent.
 */
public final class CoreEngine {

    private static final ClassDesc CD_HOOK = ClassDesc.of("painting.PaintingHook");
    private static final ClassDesc CD_PAINT_CHECK = ClassDesc.of("painting.PaintingColorCheck");
    private static final ClassDesc CD_OVERLAY = ClassDesc.of("painting.PaintingOverlay");
    private static final ClassDesc CD_PAN = ClassDesc.of("painting.PaintingPan");
    private static final ClassDesc CD_BLACKSMITH = ClassDesc.of("blacksmithing.BlacksmithHook");
    private static final ClassDesc CD_BS_OVERLAY = ClassDesc.of("blacksmithing.BlacksmithOverlay");
    private static final ClassDesc CD_BS_QUAD = ClassDesc.of("blacksmithing.BlacksmithQuad");
    private static final ClassDesc CD_ANVIL_INSPECT = ClassDesc.of("blacksmithing.AnvilInspectHook");
    private static final ClassDesc CD_MENU_INSPECT = ClassDesc.of("misc.MenuInspectHook");
    private static final ClassDesc CD_MENU_EXTENTS = ClassDesc.of("misc.MenuInspectExtents");
    private static final ClassDesc CD_FISHING_HOOK = ClassDesc.of("fishing.FishingHudHook");
    private static final ClassDesc CD_FISHING_BOBBER = ClassDesc.ofInternalName("net/minecraft/world/entity/projectile/FishingHook");
    private static final ClassDesc CD_PLAYER = ClassDesc.ofInternalName("net/minecraft/world/entity/player/Player");
    private static final ClassDesc CD_DELTA_TRACKER = ClassDesc.ofInternalName("net/minecraft/client/DeltaTracker");
    private static final ClassDesc CD_KEY_MAPPING = ClassDesc.ofInternalName("net/minecraft/client/KeyMapping");
    private static final ClassDesc CD_ENUM = ClassDesc.of("java.lang.Enum");
    private static final ClassDesc CD_LIST = ClassDesc.of("java.util.List");
    private static final ClassDesc CD_MC_GUI = ClassDesc.ofInternalName("net/minecraft/client/gui/Gui");
    private static final ClassDesc CD_MC_SCREEN = ClassDesc.ofInternalName("net/minecraft/client/gui/screens/Screen");
    private static final ClassDesc CD_LOCAL_PLAYER = ClassDesc.ofInternalName("net/minecraft/client/player/LocalPlayer");
    private static final ClassDesc CD_DIRECTION = ClassDesc.ofInternalName("net/minecraft/core/Direction");
    private static final ClassDesc CD_POSE_ENTRY = ClassDesc.ofInternalName("com/mojang/blaze3d/vertex/PoseStack$Pose");
    private static final ClassDesc CD_VERTEX_CONSUMER = ClassDesc.ofInternalName("com/mojang/blaze3d/vertex/VertexConsumer");
    private static final ClassDesc CD_CUSTOM_GEOM_RENDERER =
            ClassDesc.ofInternalName("net/minecraft/client/renderer/SubmitNodeCollector$CustomGeometryRenderer");
    private static final ClassDesc CD_RENDER_TYPES = ClassDesc.ofInternalName("net/minecraft/client/renderer/rendertype/RenderTypes");
    private static final ClassDesc CD_RENDER_TYPE = ClassDesc.ofInternalName("net/minecraft/client/renderer/rendertype/RenderType");
    private static final ClassDesc CD_ITEM_MODEL_RESOLVER = ClassDesc.ofInternalName("net/minecraft/client/renderer/item/ItemModelResolver");
    private static final ClassDesc CD_ITEM_STACK = ClassDesc.ofInternalName("net/minecraft/world/item/ItemStack");
    private static final ClassDesc CD_ITEM_DISPLAY_CTX = ClassDesc.ofInternalName("net/minecraft/world/item/ItemDisplayContext");
    private static final ClassDesc CD_LEVEL = ClassDesc.ofInternalName("net/minecraft/world/level/Level");
    private static final ClassDesc CD_ITEM_OWNER = ClassDesc.ofInternalName("net/minecraft/world/entity/ItemOwner");
    private static final ClassDesc CD_SUBMIT_COLLECTOR = ClassDesc.ofInternalName("net/minecraft/client/renderer/SubmitNodeCollector");
    private static final ClassDesc CD_SUBMIT_GEOM_EVENT = ClassDesc.ofInternalName("net/neoforged/neoforge/client/event/SubmitCustomGeometryEvent");
    private static final ClassDesc CD_RENDER_HAND_EVENT = ClassDesc.ofInternalName("net/neoforged/neoforge/client/event/RenderHandEvent");
    private static final ClassDesc CD_OVERLAY_TEX = ClassDesc.ofInternalName("net/minecraft/client/renderer/texture/OverlayTexture");
    private static final ClassDesc CD_OPTIONS = ClassDesc.ofInternalName("net/minecraft/client/Options");
    private static final ClassDesc CD_CAMERA_TYPE = ClassDesc.ofInternalName("net/minecraft/client/CameraType");
    private static final ClassDesc CD_GAME_RENDERER = ClassDesc.ofInternalName("net/minecraft/client/renderer/GameRenderer");
    private static final ClassDesc CD_MC_CAMERA = ClassDesc.ofInternalName("net/minecraft/client/Camera");
    private static final ClassDesc CD_COMPONENT = ClassDesc.ofInternalName("net/minecraft/network/chat/Component");
    private static final ClassDesc CD_MUTABLE_COMP = ClassDesc.ofInternalName("net/minecraft/network/chat/MutableComponent");
    private static final ClassDesc CD_ITEM_RENDER_STATE = ClassDesc.ofInternalName("net/minecraft/client/renderer/item/ItemStackRenderState");
    private static final ClassDesc CD_POSE_STACK = ClassDesc.ofInternalName("com/mojang/blaze3d/vertex/PoseStack");
    private static final ClassDesc CD_AXIS = ClassDesc.ofInternalName("com/mojang/math/Axis");
    private static final ClassDesc CD_QUAT = ClassDesc.ofInternalName("org/joml/Quaternionf");
    private static final ClassDesc CD_QUATC = ClassDesc.ofInternalName("org/joml/Quaternionfc");
    private static final ClassDesc CD_VEC3FC = ClassDesc.ofInternalName("org/joml/Vector3fc");
    private static final ClassDesc CD_MOUSE_EVENT = ClassDesc.ofInternalName("net/minecraft/client/input/MouseButtonEvent");
    private static final ClassDesc CD_KEY_EVENT = ClassDesc.ofInternalName("net/minecraft/client/input/KeyEvent");
    private static final ClassDesc CD_COMPUTE_FOV = ClassDesc.ofInternalName("net/neoforged/neoforge/client/event/ViewportEvent$ComputeFov");
    private static final ClassDesc CD_GLFW = ClassDesc.ofInternalName("org/lwjgl/glfw/GLFW");
    private static final String FOV_EVENT_DESC = "(Lnet/neoforged/neoforge/client/event/ViewportEvent$ComputeFov;)V";
    private static final ClassDesc CD_GUI = ClassDesc.ofInternalName("net/minecraft/client/gui/GuiGraphicsExtractor");
    private static final ClassDesc CD_NATIVE_IMAGE = ClassDesc.ofInternalName("com/mojang/blaze3d/platform/NativeImage");
    private static final ClassDesc CD_DYN_TEX = ClassDesc.ofInternalName("net/minecraft/client/renderer/texture/DynamicTexture");
    private static final ClassDesc CD_ABS_TEX = ClassDesc.ofInternalName("net/minecraft/client/renderer/texture/AbstractTexture");
    private static final ClassDesc CD_TEX_MGR = ClassDesc.ofInternalName("net/minecraft/client/renderer/texture/TextureManager");
    private static final ClassDesc CD_MC = ClassDesc.ofInternalName("net/minecraft/client/Minecraft");
    private static final ClassDesc CD_WINDOW = ClassDesc.ofInternalName("com/mojang/blaze3d/platform/Window");
    private static final String BLOCK_BEHAVIOUR_INTERNAL = "net/minecraft/world/level/block/state/BlockBehaviour";
    private static final ClassDesc CD_RENDER_SHAPE = ClassDesc.ofInternalName("net/minecraft/world/level/block/RenderShape");
    private static final ClassDesc CD_BLOCK_ENTITY_STATE = ClassDesc.ofInternalName("net/minecraft/client/renderer/blockentity/state/BlockEntityRenderState");
    private static final ClassDesc CD_BLOCK_POS = ClassDesc.ofInternalName("net/minecraft/core/BlockPos");
    private static final ClassDesc CD_CLIENT_LEVEL = ClassDesc.ofInternalName("net/minecraft/client/multiplayer/ClientLevel");
    private static final ClassDesc CD_ID = ClassDesc.ofInternalName("net/minecraft/resources/Identifier");
    private static final ClassDesc CD_PIPELINES = ClassDesc.ofInternalName("net/minecraft/client/renderer/RenderPipelines");
    private static final ClassDesc CD_PIPELINE = ClassDesc.ofInternalName("com/mojang/blaze3d/pipeline/RenderPipeline");
    private static final ClassDesc CD_SUPPLIER = ClassDesc.of("java.util.function.Supplier");
    private static final ClassDesc CD_RUNNABLE = ClassDesc.of("java.lang.Runnable");
    private static final ClassDesc CD_MATH = ClassDesc.of("java.lang.Math");

    private volatile ClassFileTransformer transformer;
    private volatile Mapper.Mappings mappings;
    private volatile Thread hiltCfgWatcher;

    public CoreEngine() {}

    private static final String PROP_TRANSFORMERS = "sao.qol.transformers";
    private static final String PROP_WATCHERS = "sao.qol.watchers";

    public void install(Instrumentation inst) throws Exception {
        removeAllTrackedTransformersAndWatchers(inst);
        removeLegacyOrphanedTransformersBestEffort(inst);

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

        System.setProperty("sao.qol.active", "true");
        System.setProperty("sao.qol.menuInspect", "true");
        System.setProperty("sao.qol.hiltSpin", "true");
        System.setProperty("sao.qol.paintZoom", "true");
        System.setProperty("sao.qol.paintPan", "true");
        System.setProperty("sao.qol.paintEyedropper", "true");
        System.setProperty("sao.qol.paintGrid", "true");
        System.setProperty("sao.qol.fishHud", "true");
        System.setProperty("sao.qol.fishRadar", "true");
        PaintingOverlay.ensureWatcher();
        BlacksmithHook.ensureWatcher();
        BlacksmithOverlay.ensureWatcher();
        startHiltConfigWatcher(inst);

        Mapper.Mappings resolved = Mapper.resolveFromInstrumentation(inst);
        this.mappings = resolved;
        System.out.println("[SAO-QoL-Tool] Auto-mapped: " + resolved.toSummaryString());

        ClassFileTransformer t = new ClassFileTransformer() {
            @Override
            public byte[] transform(
                    Module module,
                    ClassLoader loader,
                    String className,
                    Class<?> classBeingRedefined,
                    ProtectionDomain protectionDomain,
                    byte[] classfileBuffer) {
                if ("false".equals(System.getProperty("sao.qol.active"))) {
                    return null;
                }
                try {
                    if (resolved.cameraInternal.equals(className)) {
                        return transformCamera(classfileBuffer, classFileFor(loader), resolved);
                    }
                    if (resolved.blacksmith != null && resolved.blacksmith.cameraInternal.equals(className)) {
                        return transformBlacksmithCamera(classfileBuffer, classFileFor(loader), resolved.blacksmith);
                    }
                    if (resolved.blacksmith != null && resolved.blacksmith.screenInternal.equals(className)) {
                        return transformBlacksmithScreen(classfileBuffer, classFileFor(loader), resolved.blacksmith);
                    }
                    if (resolved.blacksmith != null
                            && resolved.blacksmith.bladeRendererInternal != null
                            && resolved.blacksmith.bladeRendererInternal.equals(className)) {
                        return transformBladeRenderer(classfileBuffer, classFileFor(loader), resolved.blacksmith);
                    }
                    if (resolved.blacksmith != null
                            && resolved.blacksmith.anvilRendererInternal != null
                            && resolved.blacksmith.anvilRendererInternal.equals(className)) {
                        return transformAnvilRenderer(classfileBuffer, classFileFor(loader), resolved.blacksmith);
                    }
                    if (resolved.menuInspect != null
                            && resolved.menuInspect.menuScreenInternal.equals(className)) {
                        return transformMenuScreen(classfileBuffer, classFileFor(loader), resolved.menuInspect);
                    }
                    if (resolved.menuInspect != null
                            && resolved.menuInspect.itemsPanelInternal.equals(className)) {
                        return transformItemsPanel(classfileBuffer, classFileFor(loader), resolved.menuInspect);
                    }
                    if (resolved.fishing != null
                            && resolved.fishing.managerInternal.equals(className)) {
                        return transformFishingManager(classfileBuffer, classFileFor(loader), resolved.fishing);
                    }
                    if (resolved.screenInternal.equals(className)) {
                        return transformScreen(classfileBuffer, classFileFor(loader), resolved);
                    }
                    if (resolved.easelRendererInternal != null && resolved.easelRendererInternal.equals(className)) {
                        return transformEaselRenderer(classfileBuffer, classFileFor(loader), resolved);
                    }
                    if (resolved.easelBlockInternal != null && BLOCK_BEHAVIOUR_INTERNAL.equals(className)) {
                        return transformBlockBehaviour(classfileBuffer, classFileFor(loader), resolved);
                    }
                } catch (Throwable ex) {
                    logTransformError("Transform error for " + className, ex);
                }
                return null;
            }
        };

        this.transformer = t;
        trackTransformer(t);
        inst.addTransformer(t, true);
        Class<?>[] targets = findLoadedTargetClasses(inst, resolved);
        int okCount = 0;
        for (Class<?> target : targets) {
            try {
                inst.retransformClasses(target);
                okCount++;
            } catch (Throwable ex) {
                logTransformError("Retransform install failed for " + target.getName(), ex);
            }
        }
        System.out.println("[SAO-QoL-Tool] Core installed (retransformed " + okCount + "/" + targets.length + " classes).");
    }

    public void forceUninstallAll(Instrumentation inst) throws Exception {
        uninstall(inst);
    }

    public void uninstall(Instrumentation inst) throws Exception {
        // 1) Immediately mark every SAO QoL feature inactive across all classloaders & bootstrap hooks
        System.setProperty("sao.qol.active", "false");
        System.setProperty("sao.qol.menuInspect", "false");
        System.setProperty("sao.qol.hiltSpin", "false");
        System.setProperty("sao.qol.paintZoom", "false");
        System.setProperty("sao.qol.paintPan", "false");
        System.setProperty("sao.qol.paintEyedropper", "false");
        System.setProperty("sao.qol.paintGrid", "false");
        System.setProperty("sao.qol.fishHud", "false");
        System.setProperty("sao.qol.fishRadar", "false");
        System.clearProperty("sao.qol.fishScale");
        System.clearProperty("sao.qol.fishYOffset");
        System.clearProperty("sao.qol.paintResetFov");
        System.clearProperty("sao.qol.weaponPreview");
        System.clearProperty("sao.qol.weaponPreviewCloseScreen");
        System.clearProperty("sao.qol.weaponPreviewPendingCloseScreen");

        // 2) Stop all config watcher threads and remove all active or orphaned QoL transformers
        Thread watcher = this.hiltCfgWatcher;
        this.hiltCfgWatcher = null;
        if (watcher != null) {
            watcher.interrupt();
        }
        ClassFileTransformer t = this.transformer;
        Mapper.Mappings m = this.mappings;
        this.transformer = null;
        this.mappings = null;
        if (t != null) {
            try {
                inst.removeTransformer(t);
            } catch (Throwable ignored) {
            }
        }
        removeAllTrackedTransformersAndWatchers(inst);
        removeLegacyOrphanedTransformersBestEffort(inst);

        // 3) Resolve mappings freshly if needed (e.g. cold uninject after tool restart)
        if (m == null) {
            try {
                m = Mapper.resolveFromInstrumentation(inst);
            } catch (Throwable ignored) {
            }
        }

        // 4) Capture any live textures / camera mode / easel state BEFORE clearing hook singletons
        boolean wasEaselHidden = true;
        MenuInspectHook.closeInspect();
        Object pendingRestoreCam = MenuInspectHook.consumePendingRestoreCameraType();
        Object paintTexId = PaintingOverlay.getTextureId();
        Object paintRelId = PaintingOverlay.consumePendingReleaseId();
        Object bsTexId = BlacksmithQuad.getTextureId();
        Object bsRelId = BlacksmithQuad.consumePendingReleaseId();

        // 5) Reset every module's bootstrap state completely
        PaintingHook.toggleGrid();
        PaintingPan.reset();
        BlacksmithHook.reset();
        AnvilInspectHook.reset();
        MenuInspectHook.reset();
        MenuInspectExtents.reset();
        try {
            ensureClassBootstrapped(inst, "fishing.FishingHudHook", "/fishing/FishingHudHook.class", "Painting-fishhook-cls-");
        } catch (Throwable ignored) {
        }
        try {
            FishingHudHook.reset();
        } catch (Throwable ignored) {
        }
        PaintingOverlay.clearCache();
        try {
            ensureClassBootstrapped(inst, "painting.PaintingColorCheck", "/painting/PaintingColorCheck.class", "Painting-colorchk-cls-");
        } catch (Throwable ignored) {
        }
        try {
            PaintingColorCheck.clearAll();
        } catch (Throwable ignored) {
        }
        BlacksmithOverlay.onExitAnvil();
        BlacksmithOverlay.clearCache();
        BlacksmithQuad.clearCache();

        // 6) Retransform every target class individually so one error never blocks restoring the rest
        List<Class<?>> targetList = new ArrayList<>();
        if (m != null) {
            java.util.Collections.addAll(targetList, findLoadedTargetClasses(inst, m));
        }
        if (m == null || m.fishing == null) {
            Class<?> fishFallback = findFishingManagerFallback(inst);
            if (fishFallback != null && !targetList.contains(fishFallback)) {
                targetList.add(fishFallback);
            }
        }
        Class<?>[] targets = targetList.toArray(new Class<?>[0]);
        int restoredCount = 0;
        for (Class<?> target : targets) {
            try {
                inst.retransformClasses(target);
                restoredCount++;
            } catch (Throwable ex) {
                logTransformError("Retransform restore failed for " + target.getName(), ex);
            }
        }

        restoreVanillaRuntimeState(
                inst, m, pendingRestoreCam,
                paintTexId != null ? paintTexId : paintRelId,
                bsTexId != null ? bsTexId : bsRelId,
                wasEaselHidden);

        System.out.println("[SAO-QoL-Tool] Core uninstalled (restored " + restoredCount + "/" + targets.length + " classes across all modules).");
    }

    @SuppressWarnings("unchecked")
    private static void trackTransformer(ClassFileTransformer t) {
        synchronized (System.getProperties()) {
            Object raw = System.getProperties().get(PROP_TRANSFORMERS);
            List<ClassFileTransformer> list;
            if (raw instanceof List<?> existing) {
                list = (List<ClassFileTransformer>) existing;
            } else {
                list = new java.util.concurrent.CopyOnWriteArrayList<>();
                System.getProperties().put(PROP_TRANSFORMERS, list);
            }
            list.add(t);
        }
    }

    @SuppressWarnings("unchecked")
    private static void trackWatcher(Thread watcher) {
        synchronized (System.getProperties()) {
            Object raw = System.getProperties().get(PROP_WATCHERS);
            List<Thread> list;
            if (raw instanceof List<?> existing) {
                list = (List<Thread>) existing;
            } else {
                list = new java.util.concurrent.CopyOnWriteArrayList<>();
                System.getProperties().put(PROP_WATCHERS, list);
            }
            list.add(watcher);
        }
    }

    private static void removeAllTrackedTransformersAndWatchers(Instrumentation inst) {
        Object rawWatchers;
        Object rawTransformers;
        synchronized (System.getProperties()) {
            rawWatchers = System.getProperties().remove(PROP_WATCHERS);
            rawTransformers = System.getProperties().remove(PROP_TRANSFORMERS);
        }
        if (rawWatchers instanceof List<?> wList) {
            for (Object obj : wList) {
                if (obj instanceof Thread th) {
                    try {
                        th.interrupt();
                    } catch (Throwable ignored) {
                    }
                }
            }
        }
        if (rawTransformers instanceof List<?> tList) {
            for (Object obj : tList) {
                if (obj instanceof ClassFileTransformer tr) {
                    try {
                        inst.removeTransformer(tr);
                    } catch (Throwable ignored) {
                    }
                }
            }
        }
    }

    private static void removeLegacyOrphanedTransformersBestEffort(Instrumentation inst) {
        try {
            Module instMod = inst.getClass().getModule();
            Module selfMod = CoreEngine.class.getModule();
            if (instMod != null && selfMod != null && instMod.isNamed()) {
                try {
                    inst.redefineModule(
                            instMod,
                            Set.of(),
                            Map.of(),
                            Map.of("sun.instrument", Set.of(selfMod)),
                            Set.of(),
                            Map.of());
                } catch (Throwable ignored) {
                }
            }
            for (String mgrFieldName : new String[] { "mRetransformableTransformerManager", "mTransformerManager" }) {
                try {
                    java.lang.reflect.Field mgrField = inst.getClass().getDeclaredField(mgrFieldName);
                    mgrField.setAccessible(true);
                    Object mgr = mgrField.get(inst);
                    if (mgr == null) {
                        continue;
                    }
                    java.lang.reflect.Field listField = mgr.getClass().getDeclaredField("mTransformerList");
                    listField.setAccessible(true);
                    Object arr = listField.get(mgr);
                    if (!(arr instanceof Object[] infos)) {
                        continue;
                    }
                    for (Object info : infos) {
                        if (info == null) continue;
                        java.lang.reflect.Field trField = info.getClass().getDeclaredField("mTransformer");
                        trField.setAccessible(true);
                        Object tr = trField.get(info);
                        if (tr instanceof ClassFileTransformer cft) {
                            String cn = cft.getClass().getName();
                            Class<?> enc = cft.getClass().getEnclosingClass();
                            String en = enc != null ? enc.getName() : "";
                            if (cn.startsWith("core.CoreEngine")
                                    || cn.startsWith("core.QoLCore")
                                    || cn.startsWith("painting.CoreEngine")
                                    || cn.startsWith("painting.PaintingCore")
                                    || cn.startsWith("paintzoom.")
                                    || en.startsWith("core.")
                                    || en.startsWith("painting.")
                                    || en.startsWith("paintzoom.")) {
                                try {
                                    inst.removeTransformer(cft);
                                } catch (Throwable ignored) {
                                }
                            }
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void restoreVanillaRuntimeState(
            Instrumentation inst,
            Mapper.Mappings m,
            Object savedCameraType,
            Object paintTexId,
            Object bsTexId,
            boolean reloadChunksForEasel) {
        try {
            Class<?> mcClass = null;
            Class<?> paintCamCls = null;
            Class<?> bsCamCls = null;
            String paintCamDot = (m != null && m.cameraInternal != null) ? m.cameraInternal.replace('/', '.') : null;
            String bsCamDot = (m != null && m.blacksmith != null && m.blacksmith.cameraInternal != null)
                    ? m.blacksmith.cameraInternal.replace('/', '.')
                    : null;

            for (Class<?> cls : inst.getAllLoadedClasses()) {
                String n = cls.getName();
                if ("net.minecraft.client.Minecraft".equals(n)) {
                    mcClass = cls;
                } else if (paintCamDot != null && paintCamDot.equals(n)) {
                    paintCamCls = cls;
                } else if (bsCamDot != null && bsCamDot.equals(n)) {
                    bsCamCls = cls;
                }
            }
            if (mcClass == null) {
                return;
            }
            final Class<?> fMcClass = mcClass;
            final Class<?> fPaintCam = paintCamCls;
            final Class<?> fBsCam = bsCamCls;
            Object mcInstance = fMcClass.getMethod("getInstance").invoke(null);
            if (mcInstance == null) {
                return;
            }
            Runnable cleanupTask = () -> {
                try {
                    FishingHudHook.reset();
                } catch (Throwable ignored) {
                }
                try {
                    if (fPaintCam != null && m != null && m.camFovField != null) {
                        java.lang.reflect.Field f = fPaintCam.getDeclaredField(m.camFovField);
                        f.setAccessible(true);
                        f.setFloat(null, PaintingPan.DEFAULT_FOV);
                    }
                } catch (Throwable ignored) {
                }
                try {
                    if (fBsCam != null && m != null && m.blacksmith != null) {
                        if (m.blacksmith.camTargetZoomField != null) {
                            java.lang.reflect.Field fz = fBsCam.getDeclaredField(m.blacksmith.camTargetZoomField);
                            fz.setAccessible(true);
                            fz.setFloat(null, 1.0f);
                        }
                        if (m.blacksmith.camTargetPanXField != null) {
                            java.lang.reflect.Field fp = fBsCam.getDeclaredField(m.blacksmith.camTargetPanXField);
                            fp.setAccessible(true);
                            fp.setFloat(null, -8.0f);
                        }
                    }
                } catch (Throwable ignored) {
                }
                try {
                    if (savedCameraType != null) {
                        Object options = fMcClass.getField("options").get(mcInstance);
                        if (options != null) {
                            options.getClass()
                                    .getMethod("setCameraType", savedCameraType.getClass())
                                    .invoke(options, savedCameraType);
                        }
                    }
                } catch (Throwable ignored) {
                }
                try {
                    if (paintTexId != null || bsTexId != null) {
                        Object texMgr = fMcClass.getMethod("getTextureManager").invoke(mcInstance);
                        if (texMgr != null) {
                            for (java.lang.reflect.Method rm : texMgr.getClass().getMethods()) {
                                if ("release".equals(rm.getName()) && rm.getParameterCount() == 1) {
                                    if (paintTexId != null) {
                                        try { rm.invoke(texMgr, paintTexId); } catch (Throwable ignored) {}
                                    }
                                    if (bsTexId != null) {
                                        try { rm.invoke(texMgr, bsTexId); } catch (Throwable ignored) {}
                                    }
                                    break;
                                }
                            }
                        }
                    }
                } catch (Throwable ignored) {
                }
                try {
                    if (reloadChunksForEasel) {
                        Object levelRenderer = fMcClass.getField("levelRenderer").get(mcInstance);
                        if (levelRenderer != null) {
                            levelRenderer.getClass().getMethod("allChanged").invoke(levelRenderer);
                        }
                    }
                } catch (Throwable ignored) {
                }
            };
            fMcClass.getMethod("execute", Runnable.class).invoke(mcInstance, cleanupTask);
        } catch (Throwable ignored) {
        }
    }

    private void startHiltConfigWatcher(Instrumentation inst) {
        Path cfgFile = Path.of(System.getProperty("java.io.tmpdir"), "Painting-overlay-cfg.txt");
        Runnable poll = new Runnable() {
            private long lastMtime = -1L;
            private boolean initializedSeq = false;
            private boolean lastHiltSpin = !"false".equals(System.getProperty("sao.qol.hiltSpin"));
            private boolean lastMiscInspect = !"false".equals(System.getProperty("sao.qol.menuInspect"));
            private boolean lastPaintZoom = !"false".equals(System.getProperty("sao.qol.paintZoom"));
            private boolean lastPaintPan = !"false".equals(System.getProperty("sao.qol.paintPan"));
            private boolean lastFishHud = !"false".equals(System.getProperty("sao.qol.fishHud"));
            private boolean lastFishRadar = !"false".equals(System.getProperty("sao.qol.fishRadar"));
            private int lastMiscResetSeq = Integer.MIN_VALUE;
            private int lastMiscShowWeaponSeq = 0;
            private int lastPaintResetSeq = Integer.MIN_VALUE;

            @Override
            public void run() {
                if ("false".equals(System.getProperty("sao.qol.active"))) {
                    return;
                }
                try {
                    if (!Files.isRegularFile(cfgFile)) {
                        initializedSeq = true;
                        return;
                    }
                    long mtime = Files.getLastModifiedTime(cfgFile).toMillis();
                    if (mtime == lastMtime) {
                        return;
                    }
                    String cfg = Files.readString(cfgFile, StandardCharsets.UTF_8);
                    lastMtime = mtime;
                    boolean nextHiltSpin = lastHiltSpin;
                    boolean nextMiscInspect = lastMiscInspect;
                    boolean nextPaintZoom = lastPaintZoom;
                    boolean nextPaintPan = lastPaintPan;
                    boolean nextPaintEyedropper = !"false".equals(System.getProperty("sao.qol.paintEyedropper"));
                    boolean nextPaintGrid = !"false".equals(System.getProperty("sao.qol.paintGrid"));
                    boolean nextFishHud = lastFishHud;
                    boolean nextFishRadar = lastFishRadar;
                    String nextFishScale = null;
                    String nextFishYOffset = null;
                    String nextPaintDragSens = null;
                    String nextPaintZoomSens = null;
                    String nextSens = null;
                    String nextZoomSens = null;
                    String nextMiscDragSens = null;
                    String nextMiscZoomSens = null;
                    int nextMiscResetSeq = lastMiscResetSeq;
                    int nextMiscShowWeaponSeq = lastMiscShowWeaponSeq;
                    int nextPaintResetSeq = lastPaintResetSeq;
                    int start = 0;
                    int len = cfg.length();
                    while (start < len) {
                        int nl = cfg.indexOf('\n', start);
                        String line = (nl < 0 ? cfg.substring(start) : cfg.substring(start, nl)).trim();
                        start = (nl < 0) ? len : nl + 1;
                        if (line.startsWith("paintZoom=")) {
                            nextPaintZoom = Boolean.parseBoolean(line.substring(10).trim());
                        } else if (line.startsWith("paintPan=")) {
                            nextPaintPan = Boolean.parseBoolean(line.substring(9).trim());
                        } else if (line.startsWith("paintEyedropper=")) {
                            nextPaintEyedropper = Boolean.parseBoolean(line.substring(16).trim());
                        } else if (line.startsWith("paintGrid=")) {
                            nextPaintGrid = Boolean.parseBoolean(line.substring(10).trim());
                        } else if (line.startsWith("paintDragSens=")) {
                            nextPaintDragSens = line.substring(14).trim();
                        } else if (line.startsWith("paintZoomSens=")) {
                            nextPaintZoomSens = line.substring(14).trim();
                        } else if (line.startsWith("paintResetSeq=")) {
                            try {
                                nextPaintResetSeq = Integer.parseInt(line.substring(14).trim());
                            } catch (NumberFormatException ignored) {
                            }
                        } else if (line.startsWith("forgeHiltSpin=")) {
                            nextHiltSpin = Boolean.parseBoolean(line.substring(14).trim());
                        } else if (line.startsWith("forgeSens=")) {
                            nextSens = line.substring(10).trim();
                        } else if (line.startsWith("forgeZoomSens=")) {
                            nextZoomSens = line.substring(14).trim();
                        } else if (line.startsWith("miscInspect=")) {
                            nextMiscInspect = Boolean.parseBoolean(line.substring(12).trim());
                        } else if (line.startsWith("miscDragSens=")) {
                            nextMiscDragSens = line.substring(13).trim();
                        } else if (line.startsWith("miscZoomSens=")) {
                            nextMiscZoomSens = line.substring(13).trim();
                        } else if (line.startsWith("miscResetSeq=")) {
                            try {
                                nextMiscResetSeq = Integer.parseInt(line.substring(13).trim());
                            } catch (NumberFormatException ignored) {
                            }
                        } else if (line.startsWith("miscShowWeaponSeq=")) {
                            try {
                                nextMiscShowWeaponSeq = Integer.parseInt(line.substring(18).trim());
                            } catch (NumberFormatException ignored) {
                            }
                        } else if (line.startsWith("fishHud=")) {
                            nextFishHud = Boolean.parseBoolean(line.substring(8).trim());
                        } else if (line.startsWith("fishRadar=")) {
                            nextFishRadar = Boolean.parseBoolean(line.substring(10).trim());
                        } else if (line.startsWith("fishScale=")) {
                            nextFishScale = line.substring(10).trim();
                        } else if (line.startsWith("fishYOffset=")) {
                            nextFishYOffset = line.substring(12).trim();
                        }
                    }
                    if (nextPaintDragSens != null && !nextPaintDragSens.isEmpty()) {
                        System.setProperty("sao.qol.paintDragSens", nextPaintDragSens);
                    }
                    if (nextPaintZoomSens != null && !nextPaintZoomSens.isEmpty()) {
                        System.setProperty("sao.qol.paintZoomSens", nextPaintZoomSens);
                    }
                    System.setProperty("sao.qol.paintZoom", Boolean.toString(nextPaintZoom));
                    System.setProperty("sao.qol.paintPan", Boolean.toString(nextPaintPan));
                    System.setProperty("sao.qol.paintEyedropper", Boolean.toString(nextPaintEyedropper));
                    System.setProperty("sao.qol.paintGrid", Boolean.toString(nextPaintGrid));
                    if (nextFishScale != null && !nextFishScale.isEmpty()) {
                        System.setProperty("sao.qol.fishScale", nextFishScale);
                    }
                    if (nextFishYOffset != null && !nextFishYOffset.isEmpty()) {
                        System.setProperty("sao.qol.fishYOffset", nextFishYOffset);
                    }
                    System.setProperty("sao.qol.fishHud", Boolean.toString(nextFishHud));
                    System.setProperty("sao.qol.fishRadar", Boolean.toString(nextFishRadar));
                    if ((!nextFishHud && lastFishHud && !nextFishRadar)
                            || (!nextFishRadar && lastFishRadar && !nextFishHud)) {
                        FishingHudHook.reset();
                    }
                    lastFishHud = nextFishHud;
                    lastFishRadar = nextFishRadar;
                    if (!nextPaintZoom && lastPaintZoom) {
                        PaintingPan.reset();
                        System.setProperty("sao.qol.paintResetFov", "true");
                    }
                    lastPaintZoom = nextPaintZoom;
                    lastPaintPan = nextPaintPan;

                    if (nextPaintResetSeq != Integer.MIN_VALUE) {
                        if (lastPaintResetSeq != Integer.MIN_VALUE && nextPaintResetSeq != lastPaintResetSeq) {
                            PaintingPan.reset();
                            System.setProperty("sao.qol.paintResetFov", "true");
                        }
                        lastPaintResetSeq = nextPaintResetSeq;
                    }

                    if (nextSens != null && !nextSens.isEmpty()) {
                        System.setProperty("sao.qol.forgeSens", nextSens);
                    }
                    if (nextZoomSens != null && !nextZoomSens.isEmpty()) {
                        System.setProperty("sao.qol.forgeZoomSens", nextZoomSens);
                    }
                    if (nextMiscDragSens != null && !nextMiscDragSens.isEmpty()) {
                        System.setProperty("sao.qol.miscDragSens", nextMiscDragSens);
                    }
                    if (nextMiscZoomSens != null && !nextMiscZoomSens.isEmpty()) {
                        System.setProperty("sao.qol.miscZoomSens", nextMiscZoomSens);
                    }
                    System.setProperty("sao.qol.hiltSpin", Boolean.toString(nextHiltSpin));
                    if (!nextHiltSpin && lastHiltSpin) {
                        AnvilInspectHook.resetInspectPose();
                    }
                    lastHiltSpin = nextHiltSpin;

                    System.setProperty("sao.qol.menuInspect", Boolean.toString(nextMiscInspect));
                    if (!nextMiscInspect && lastMiscInspect
                            && !"true".equals(System.getProperty("sao.qol.weaponPreview"))) {
                        MenuInspectHook.closeInspect();
                    }
                    lastMiscInspect = nextMiscInspect;

                    if (nextMiscResetSeq != Integer.MIN_VALUE) {
                        if (lastMiscResetSeq != Integer.MIN_VALUE && nextMiscResetSeq != lastMiscResetSeq) {
                            MenuInspectHook.resetPose();
                        }
                        lastMiscResetSeq = nextMiscResetSeq;
                    }

                    boolean triggerWeaponPreview = initializedSeq && nextMiscShowWeaponSeq != lastMiscShowWeaponSeq;
                    lastMiscShowWeaponSeq = nextMiscShowWeaponSeq;
                    initializedSeq = true;
                    if (triggerWeaponPreview) {
                        showPreviewWeaponInGame(inst);
                    }
                } catch (Throwable ignored) {
                }
            }
        };
        poll.run();
        Thread t = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    Thread.sleep(200L);
                    poll.run();
                } catch (InterruptedException e) {
                    return;
                } catch (Throwable ignored) {
                }
            }
        }, "SAO-QoL-HiltSpinCfgWatcher");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
        this.hiltCfgWatcher = t;
        trackWatcher(t);
    }

    private static void logTransformError(String msg, Throwable t) {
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

    private static final ClassDesc CD_VEC3 = ClassDesc.ofInternalName("net/minecraft/world/phys/Vec3");
    private static final ClassDesc CD_BOXED_FLOAT = ClassDesc.of("java.lang.Float");

    private static byte[] transformBlacksmithCamera(byte[] bytes, ClassFile cf, Mapper.BlacksmithMappings bm) {
        ClassModel cm = cf.parse(bytes);
        return cf.transformClass(cm, (cb, ce) -> {
            if (!(ce instanceof MethodModel mm)) {
                cb.with(ce);
                return;
            }
            String name = mm.methodName().stringValue();
            String desc = mm.methodTypeSymbol().descriptorString();

            if (bm.camEnterMethod.equals(name) && bm.camEnterDesc.equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emitted = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emitted) {
                            emitted = true;
                            Label skipNull = code.newLabel();
                            code.aload(0);
                            code.ifnull(skipNull);
                            code.aload(0);
                            code.invokevirtual(CD_BLOCK_POS, "asLong", MethodTypeDesc.of(CD_long));
                            code.invokestatic(CD_BLACKSMITH, "onEnterAnvil", MethodTypeDesc.of(CD_void, CD_long));
                            code.labelBinding(skipNull);
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            if (bm.camExitMethod.equals(name) && "()V".equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emitted = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emitted) {
                            emitted = true;
                            code.invokestatic(CD_BLACKSMITH, "onExitAnvil", MethodTypeDesc.of(CD_void));
                            code.invokestatic(CD_BS_OVERLAY, "onExitAnvil", MethodTypeDesc.of(CD_void));
                            code.invokestatic(CD_ANVIL_INSPECT, "reset", MethodTypeDesc.of(CD_void));
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            if (bm.camZoomMethod.equals(name) && "(ZLjava/lang/Float;)V".equals(desc)
                    && bm.camTargetZoomField != null && bm.camTargetPanXField != null) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emitted = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emitted) {
                            emitted = true;
                            Label vanillaZoom = code.newLabel();
                            code.invokestatic(CD_BLACKSMITH, "isZoomEnabled", MethodTypeDesc.of(CD_boolean));
                            code.ifeq(vanillaZoom);
                            code.iload(0);
                            code.aload(1);
                            code.getstatic(bm.cdCamera, bm.camTargetZoomField, CD_float);
                            code.getstatic(bm.cdCamera, bm.camTargetPanXField, CD_float);
                            code.invokestatic(CD_BLACKSMITH, "onZoomStep",
                                    MethodTypeDesc.of(CD_float, CD_boolean, CD_BOXED_FLOAT, CD_float, CD_float));
                            code.putstatic(bm.cdCamera, bm.camTargetZoomField, CD_float);
                            code.invokestatic(CD_BLACKSMITH, "getNextTargetPanX", MethodTypeDesc.of(CD_float));
                            code.putstatic(bm.cdCamera, bm.camTargetPanXField, CD_float);
                            code.return_();
                            code.labelBinding(vanillaZoom);
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            if (bm.camBasePoseMethod.equals(name) && bm.camBasePoseDesc.equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emittedEntry = false;
                    private boolean capturedTarget = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emittedEntry) {
                            emittedEntry = true;
                            if (bm.camTargetZoomField != null && bm.camTargetPanXField != null) {
                                Label noReset = code.newLabel();
                                code.invokestatic(CD_BLACKSMITH, "consumePendingVanillaFieldReset", MethodTypeDesc.of(CD_boolean));
                                code.ifeq(noReset);
                                code.fconst_1();
                                code.putstatic(bm.cdCamera, bm.camTargetZoomField, CD_float);
                                code.ldc(-8.0f);
                                code.putstatic(bm.cdCamera, bm.camTargetPanXField, CD_float);
                                code.invokestatic(CD_ANVIL_INSPECT, "resetInspectPose", MethodTypeDesc.of(CD_void));
                                code.labelBinding(noReset);
                            }
                        }
                        if (!capturedTarget
                                && e instanceof InvokeInstruction inv
                                && inv.opcode() == Opcode.INVOKEVIRTUAL
                                && "net/minecraft/world/phys/Vec3".equals(inv.owner().asInternalName())
                                && "subtract".equals(inv.name().stringValue())
                                && "(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"
                                        .equals(inv.typeSymbol().descriptorString())) {
                            capturedTarget = true;
                            int tSlot = code.allocateLocal(TypeKind.REFERENCE);
                            int cSlot = code.allocateLocal(TypeKind.REFERENCE);
                            code.astore(cSlot);
                            code.astore(tSlot);
                            code.aload(tSlot);
                            code.getfield(CD_VEC3, "x", CD_double);
                            code.aload(tSlot);
                            code.getfield(CD_VEC3, "y", CD_double);
                            code.aload(tSlot);
                            code.getfield(CD_VEC3, "z", CD_double);
                            code.aload(cSlot);
                            code.getfield(CD_VEC3, "x", CD_double);
                            code.aload(cSlot);
                            code.getfield(CD_VEC3, "y", CD_double);
                            code.aload(cSlot);
                            code.getfield(CD_VEC3, "z", CD_double);
                            code.invokestatic(CD_BLACKSMITH, "recordBaseTargetAndCam",
                                    MethodTypeDesc.of(CD_void, CD_double, CD_double, CD_double, CD_double, CD_double, CD_double));
                            code.aload(tSlot);
                            code.aload(cSlot);
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            if (bm.camPoseMethod.equals(name) && bm.camPoseDesc.equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode((code, e) -> {
                    if (e instanceof java.lang.classfile.instruction.ReturnInstruction ri && ri.opcode() == Opcode.ARETURN) {
                        int poseSlot = code.allocateLocal(TypeKind.REFERENCE);
                        int vecSlot = code.allocateLocal(TypeKind.REFERENCE);
                        int arrSlot = code.allocateLocal(TypeKind.REFERENCE);
                        Label done = code.newLabel();
                        Label hasCustom = code.newLabel();

                        code.dup();
                        code.ifnull(done);
                        code.astore(poseSlot);
                        code.aload(poseSlot);
                        code.invokevirtual(bm.cdPose, "position", MethodTypeDesc.of(CD_VEC3));
                        code.astore(vecSlot);

                        code.aload(vecSlot);
                        code.getfield(CD_VEC3, "x", CD_double);
                        code.aload(vecSlot);
                        code.getfield(CD_VEC3, "y", CD_double);
                        code.aload(vecSlot);
                        code.getfield(CD_VEC3, "z", CD_double);
                        code.aload(poseSlot);
                        code.invokevirtual(bm.cdPose, "yaw", MethodTypeDesc.of(CD_float));
                        code.aload(poseSlot);
                        code.invokevirtual(bm.cdPose, "pitch", MethodTypeDesc.of(CD_float));
                        code.invokestatic(CD_BLACKSMITH, "transformPose",
                                MethodTypeDesc.of(CD_double.arrayType(), CD_double, CD_double, CD_double, CD_float, CD_float));
                        code.astore(arrSlot);
                        code.aload(arrSlot);
                        code.ifnonnull(hasCustom);
                        code.aload(poseSlot);
                        code.goto_(done);

                        code.labelBinding(hasCustom);
                        code.new_(bm.cdPose);
                        code.dup();
                        code.new_(CD_VEC3);
                        code.dup();
                        code.aload(arrSlot);
                        code.iconst_0();
                        code.daload();
                        code.aload(arrSlot);
                        code.iconst_1();
                        code.daload();
                        code.aload(arrSlot);
                        code.iconst_2();
                        code.daload();
                        code.invokespecial(CD_VEC3, "<init>", MethodTypeDesc.of(CD_void, CD_double, CD_double, CD_double));
                        code.aload(arrSlot);
                        code.iconst_3();
                        code.daload();
                        code.d2f();
                        code.aload(arrSlot);
                        code.iconst_4();
                        code.daload();
                        code.d2f();
                        code.invokespecial(bm.cdPose, "<init>", MethodTypeDesc.of(CD_void, CD_VEC3, CD_float, CD_float));

                        code.labelBinding(done);
                        Label skipCamAngles = code.newLabel();
                        int outPoseSlot = code.allocateLocal(TypeKind.REFERENCE);
                        code.dup();
                        code.ifnull(skipCamAngles);
                        code.astore(outPoseSlot);
                        code.aload(outPoseSlot);
                        code.invokevirtual(bm.cdPose, "yaw", MethodTypeDesc.of(CD_float));
                        code.aload(outPoseSlot);
                        code.invokevirtual(bm.cdPose, "pitch", MethodTypeDesc.of(CD_float));
                        code.invokestatic(CD_ANVIL_INSPECT, "recordCameraAngles",
                                MethodTypeDesc.of(CD_void, CD_float, CD_float));
                        code.aload(outPoseSlot);
                        code.labelBinding(skipCamAngles);
                    }
                    code.with(e);
                }));
                return;
            }

            cb.with(ce);
        });
    }

    private static byte[] transformBlacksmithScreen(byte[] bytes, ClassFile cf, Mapper.BlacksmithMappings bm) {
        ClassModel cm = cf.parse(bytes);
        return cf.transformClass(cm, (cb, ce) -> {
            if (!(ce instanceof MethodModel mm)) {
                cb.with(ce);
                return;
            }
            String name = mm.methodName().stringValue();
            String desc = mm.methodTypeSymbol().descriptorString();

            if ("extractRenderState".equals(name)
                    && "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V".equals(desc)) {
                final boolean emitBladeOverlay = canEmitBladeOverlay(bm);
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emitted = false;
                    private boolean overlayEmitted = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emitted) {
                            emitted = true;
                            int winSlot = code.allocateLocal(TypeKind.REFERENCE);
                            int handleSlot = code.allocateLocal(TypeKind.LONG);
                            int lmbSlot = code.allocateLocal(TypeKind.INT);
                            int rmbSlot = code.allocateLocal(TypeKind.INT);
                            int shiftSlot = code.allocateLocal(TypeKind.INT);
                            int physHSlot = code.allocateLocal(TypeKind.INT);
                            int stageSlot = code.allocateLocal(TypeKind.REFERENCE);
                            Label afterStage = code.newLabel();
                            Label afterPoll = code.newLabel();

                            code.aload(0);
                            code.getfield(bm.cdScreen, bm.screenStageField, bm.cdStage);
                            code.astore(stageSlot);
                            code.aload(stageSlot);
                            code.ifnull(afterStage);
                            code.aload(stageSlot);
                            code.invokevirtual(CD_ENUM, "ordinal", MethodTypeDesc.of(CD_int));
                            code.invokestatic(CD_ANVIL_INSPECT, "onScreenFrame", MethodTypeDesc.of(CD_void, CD_int));
                            code.labelBinding(afterStage);

                            code.invokestatic(CD_MC, "getInstance", MethodTypeDesc.of(CD_MC));
                            code.invokevirtual(CD_MC, "getWindow", MethodTypeDesc.of(CD_WINDOW));
                            code.astore(winSlot);
                            code.aload(winSlot);
                            code.ifnull(afterPoll);

                            code.aload(winSlot);
                            code.invokevirtual(CD_WINDOW, "handle", MethodTypeDesc.of(CD_long));
                            code.lstore(handleSlot);

                            code.lload(handleSlot);
                            code.getstatic(CD_BLACKSMITH, "CURSOR_X", CD_double.arrayType());
                            code.getstatic(CD_BLACKSMITH, "CURSOR_Y", CD_double.arrayType());
                            code.invokestatic(CD_GLFW, "glfwGetCursorPos",
                                    MethodTypeDesc.of(CD_void, CD_long, CD_double.arrayType(), CD_double.arrayType()));

                            Label lmbFalse = code.newLabel();
                            Label lmbDone = code.newLabel();
                            code.lload(handleSlot);
                            code.iconst_0();
                            code.invokestatic(CD_GLFW, "glfwGetMouseButton", MethodTypeDesc.of(CD_int, CD_long, CD_int));
                            code.iconst_1();
                            code.if_icmpne(lmbFalse);
                            code.iconst_1();
                            code.goto_(lmbDone);
                            code.labelBinding(lmbFalse);
                            code.iconst_0();
                            code.labelBinding(lmbDone);
                            code.istore(lmbSlot);

                            Label rmbFalse = code.newLabel();
                            Label rmbDone = code.newLabel();
                            code.lload(handleSlot);
                            code.iconst_1();
                            code.invokestatic(CD_GLFW, "glfwGetMouseButton", MethodTypeDesc.of(CD_int, CD_long, CD_int));
                            code.iconst_1();
                            code.if_icmpne(rmbFalse);
                            code.iconst_1();
                            code.goto_(rmbDone);
                            code.labelBinding(rmbFalse);
                            code.iconst_0();
                            code.labelBinding(rmbDone);
                            code.istore(rmbSlot);

                            Label shiftTrue = code.newLabel();
                            Label shiftDone = code.newLabel();
                            code.lload(handleSlot);
                            code.sipush(340);
                            code.invokestatic(CD_GLFW, "glfwGetKey", MethodTypeDesc.of(CD_int, CD_long, CD_int));
                            code.iconst_1();
                            code.if_icmpeq(shiftTrue);
                            code.lload(handleSlot);
                            code.sipush(344);
                            code.invokestatic(CD_GLFW, "glfwGetKey", MethodTypeDesc.of(CD_int, CD_long, CD_int));
                            code.iconst_1();
                            code.if_icmpeq(shiftTrue);
                            code.iconst_0();
                            code.goto_(shiftDone);
                            code.labelBinding(shiftTrue);
                            code.iconst_1();
                            code.labelBinding(shiftDone);
                            code.istore(shiftSlot);

                            code.aload(0);
                            code.getfield(bm.cdScreen, "height", CD_int);
                            code.aload(winSlot);
                            code.invokevirtual(CD_WINDOW, "getGuiScale", MethodTypeDesc.of(CD_int));
                            code.imul();
                            code.istore(physHSlot);

                            code.iload(lmbSlot);
                            code.iload(shiftSlot);
                            code.iload(physHSlot);
                            code.invokestatic(CD_ANVIL_INSPECT, "onFrameInput",
                                    MethodTypeDesc.of(CD_void, CD_boolean, CD_boolean, CD_int));

                            code.iload(rmbSlot);
                            code.iload(shiftSlot);
                            code.iload(physHSlot);
                            code.invokestatic(CD_BLACKSMITH, "onFrameInput",
                                    MethodTypeDesc.of(CD_void, CD_boolean, CD_boolean, CD_int));

                            code.labelBinding(afterPoll);
                        }
                        if (emitBladeOverlay
                                && !overlayEmitted
                                && e instanceof InvokeInstruction inv
                                && "net/minecraft/client/gui/GuiGraphicsExtractor".equals(inv.owner().asInternalName())
                                && "pose".equals(inv.name().stringValue())) {
                            overlayEmitted = true;
                            code.pop();
                            emitDrawBlacksmithOverlay(code, bm);
                            code.aload(1);
                            code.with(e);
                            return;
                        }
                        if (e instanceof ConstantInstruction ci
                                && ci.constantValue() instanceof Float f
                                && Math.abs(f - 0.5f) < 0.001f) {
                            code.with(e);
                            code.invokestatic(CD_ANVIL_INSPECT, "adjustHiltBackdropAlpha",
                                    MethodTypeDesc.of(CD_float, CD_float));
                            return;
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            if ("mouseClicked".equals(name)
                    && "(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z".equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean injected = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!injected
                                && e instanceof FieldInstruction fi
                                && fi.opcode() == Opcode.GETFIELD
                                && fi.owner().asInternalName().equals(bm.screenInternal)
                                && fi.name().stringValue().equals(bm.screenStageField)
                                && fi.typeSymbol().equals(bm.cdStage)) {
                            injected = true;
                            // Stack currently has [this] right before GETFIELD this.<stage> (after all UI button checks)
                            Label notInspectClick = code.newLabel();
                            code.aload(1);
                            code.invokevirtual(CD_MOUSE_EVENT, "button", MethodTypeDesc.of(CD_int));
                            code.iload(2);
                            code.invokestatic(CD_ANVIL_INSPECT, "onMouseClicked",
                                    MethodTypeDesc.of(CD_boolean, CD_int, CD_boolean));
                            code.ifeq(notInspectClick);
                            code.pop();
                            code.iconst_1();
                            code.ireturn();
                            code.labelBinding(notInspectClick);

                            Label cont = code.newLabel();
                            code.aload(1);
                            code.invokevirtual(CD_MOUSE_EVENT, "button", MethodTypeDesc.of(CD_int));
                            code.invokestatic(bm.cdCamera, bm.camIsActiveMethod, MethodTypeDesc.of(CD_boolean));
                            code.invokestatic(CD_BLACKSMITH, "shouldInterceptRightPress",
                                    MethodTypeDesc.of(CD_boolean, CD_int, CD_boolean));
                            code.ifeq(cont);
                            code.pop();
                            code.iconst_1();
                            code.ireturn();
                            code.labelBinding(cont);
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            if ("mouseReleased".equals(name)
                    && "(Lnet/minecraft/client/input/MouseButtonEvent;)Z".equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emitted = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emitted) {
                            emitted = true;
                            code.aload(1);
                            code.invokevirtual(CD_MOUSE_EVENT, "button", MethodTypeDesc.of(CD_int));
                            code.invokestatic(CD_ANVIL_INSPECT, "onMouseReleased", MethodTypeDesc.of(CD_void, CD_int));

                            Label afterQuickTap = code.newLabel();
                            code.aload(1);
                            code.invokevirtual(CD_MOUSE_EVENT, "button", MethodTypeDesc.of(CD_int));
                            code.invokestatic(CD_BLACKSMITH, "onMouseReleaseCheckQuickTap",
                                    MethodTypeDesc.of(CD_boolean, CD_int));
                            code.ifeq(afterQuickTap);
                            code.invokestatic(CD_BLACKSMITH, "beginReplayRightClick", MethodTypeDesc.of(CD_void));
                            code.aload(0);
                            code.aload(1);
                            code.iconst_0();
                            code.invokevirtual(bm.cdScreen, "mouseClicked",
                                    MethodTypeDesc.of(CD_boolean, CD_MOUSE_EVENT, CD_boolean));
                            code.pop();
                            code.invokestatic(CD_BLACKSMITH, "endReplayRightClick", MethodTypeDesc.of(CD_void));
                            code.labelBinding(afterQuickTap);
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            if ("mouseScrolled".equals(name) && "(DDDD)Z".equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode((code, e) -> {
                    code.with(e);
                    if (e instanceof InvokeInstruction inv
                            && inv.opcode() == Opcode.INVOKESTATIC
                            && inv.owner().asInternalName().equals(bm.cameraInternal)
                            && "(FFFFFF)[F".equals(inv.typeSymbol().descriptorString())) {
                        code.dup();
                        code.invokestatic(CD_BLACKSMITH, "recordScrollFocusLocal",
                                MethodTypeDesc.of(CD_void, CD_float.arrayType()));
                    } else if (e instanceof InvokeInstruction inv
                            && inv.opcode() == Opcode.INVOKESPECIAL
                            && "mouseScrolled".equals(inv.name().stringValue())) {
                        Label skipExtraScroll = code.newLabel();
                        code.dload(7);
                        code.dconst_0();
                        code.dcmpl();
                        code.ifeq(skipExtraScroll);
                        code.invokestatic(bm.cdCamera, bm.camIsActiveMethod, MethodTypeDesc.of(CD_boolean));
                        code.ifeq(skipExtraScroll);
                        code.invokestatic(CD_BLACKSMITH, "isZoomEnabled", MethodTypeDesc.of(CD_boolean));
                        code.ifeq(skipExtraScroll);
                        Label zoomOutHilt = code.newLabel();
                        Label callZoomHilt = code.newLabel();
                        code.dload(7);
                        code.dconst_0();
                        code.dcmpl();
                        code.ifle(zoomOutHilt);
                        code.iconst_1();
                        code.goto_(callZoomHilt);
                        code.labelBinding(zoomOutHilt);
                        code.iconst_0();
                        code.labelBinding(callZoomHilt);
                        code.aconst_null();
                        code.invokestatic(bm.cdCamera, bm.camZoomMethod,
                                MethodTypeDesc.of(CD_void, CD_boolean, CD_BOXED_FLOAT));
                        code.pop();
                        code.iconst_1();
                        code.labelBinding(skipExtraScroll);
                    }
                }));
                return;
            }

            if (bm.screenHiltRenderMethod != null
                    && bm.screenHiltRenderMethod.equals(name)
                    && bm.screenHiltRenderDesc.equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode((code, e) -> {
                    if (e instanceof InvokeInstruction inv
                            && "net/minecraft/client/gui/GuiGraphicsExtractor".equals(inv.owner().asInternalName())
                            && "item".equals(inv.name().stringValue())
                            && "(Lnet/minecraft/world/item/ItemStack;II)V".equals(inv.typeSymbol().descriptorString())) {
                        code.invokestatic(CD_ANVIL_INSPECT, "beginPreviewCapture", MethodTypeDesc.of(CD_void));
                        code.with(e);
                        code.invokestatic(CD_ANVIL_INSPECT, "endPreviewCapture", MethodTypeDesc.of(CD_void));
                        return;
                    }
                    code.with(e);
                }));
                return;
            }

            if ("keyPressed".equals(name)
                    && "(Lnet/minecraft/client/input/KeyEvent;)Z".equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emitted = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emitted) {
                            emitted = true;
                            int keySlot = code.allocateLocal(TypeKind.INT);
                            Label pass = code.newLabel();
                            Label afterInspectKey = code.newLabel();
                            Label zoomInLbl = code.newLabel();
                            Label zoomOutLbl = code.newLabel();

                            code.aload(1);
                            code.invokevirtual(CD_KEY_EVENT, "key", MethodTypeDesc.of(CD_int));
                            code.istore(keySlot);

                            code.iload(keySlot);
                            if (bm.screenNamingField != null) {
                                code.aload(0);
                                code.getfield(bm.cdScreen, bm.screenNamingField, CD_boolean);
                            } else {
                                code.iconst_0();
                            }
                            code.invokestatic(CD_ANVIL_INSPECT, "onKeyPressed",
                                    MethodTypeDesc.of(CD_boolean, CD_int, CD_boolean));
                            code.ifeq(afterInspectKey);
                            code.iconst_1();
                            code.ireturn();
                            code.labelBinding(afterInspectKey);

                            if (bm.screenNamingField != null) {
                                code.aload(0);
                                code.getfield(bm.cdScreen, bm.screenNamingField, CD_boolean);
                                code.ifne(pass);
                            }
                            code.invokestatic(bm.cdCamera, bm.camIsActiveMethod, MethodTypeDesc.of(CD_boolean));
                            code.ifeq(pass);
                            code.invokestatic(CD_BLACKSMITH, "isZoomEnabled", MethodTypeDesc.of(CD_boolean));
                            code.ifeq(pass);

                            code.iload(keySlot);
                            code.bipush(61); // '=' / '+'
                            code.if_icmpeq(zoomInLbl);
                            code.iload(keySlot);
                            code.sipush(334); // KP_ADD
                            code.if_icmpeq(zoomInLbl);

                            code.iload(keySlot);
                            code.bipush(45); // '-'
                            code.if_icmpeq(zoomOutLbl);
                            code.iload(keySlot);
                            code.sipush(333); // KP_SUBTRACT
                            code.if_icmpeq(zoomOutLbl);
                            code.goto_(pass);

                            code.labelBinding(zoomInLbl);
                            code.iconst_1();
                            code.aconst_null();
                            code.invokestatic(bm.cdCamera, bm.camZoomMethod,
                                    MethodTypeDesc.of(CD_void, CD_boolean, CD_BOXED_FLOAT));
                            code.iconst_1();
                            code.ireturn();

                            code.labelBinding(zoomOutLbl);
                            code.iconst_0();
                            code.aconst_null();
                            code.invokestatic(bm.cdCamera, bm.camZoomMethod,
                                    MethodTypeDesc.of(CD_void, CD_boolean, CD_BOXED_FLOAT));
                            code.iconst_1();
                            code.ireturn();

                            code.labelBinding(pass);
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            if (("onClose".equals(name) || "removed".equals(name)) && "()V".equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emitted = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emitted) {
                            emitted = true;
                            code.invokestatic(CD_BS_OVERLAY, "onExitAnvil", MethodTypeDesc.of(CD_void));
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            cb.with(ce);
        });
    }

    public static byte[] transformBladeRenderer(byte[] bytes, ClassFile cf, Mapper.BlacksmithMappings bm) {
        ClassModel cm = cf.parse(bytes);
        return cf.transformClass(cm, (cb, ce) -> {
            if (!(ce instanceof MethodModel mm)) {
                cb.with(ce);
                return;
            }
            String name = mm.methodName().stringValue();
            String desc = mm.methodTypeSymbol().descriptorString();

            if ("extractArgument".equals(name)
                    && "(Lnet/minecraft/world/item/ItemStack;)Ljava/lang/Object;".equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode((code, e) -> {
                    if (e instanceof java.lang.classfile.instruction.ReturnInstruction ri && ri.opcode() == Opcode.ARETURN) {
                        code.dup();
                        code.invokestatic(CD_ANVIL_INSPECT, "onExtractArgument", MethodTypeDesc.of(CD_void, CD_Object));
                    }
                    code.with(e);
                }));
                return;
            }

            cb.with(ce);
        });
    }

    public static byte[] transformAnvilRenderer(byte[] bytes, ClassFile cf, Mapper.BlacksmithMappings bm) {
        ClassModel cm = cf.parse(bytes);
        return cf.transformClass(cm, (cb, ce) -> {
            if (!(ce instanceof MethodModel mm)) {
                cb.with(ce);
                return;
            }
            String name = mm.methodName().stringValue();
            String desc = mm.methodTypeSymbol().descriptorString();

            if ("onRenderHand".equals(name)
                    && "(Lnet/neoforged/neoforge/client/event/RenderHandEvent;)V".equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emitted = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emitted) {
                            emitted = true;
                            Label cont = code.newLabel();
                            code.invokestatic(CD_MENU_INSPECT, "isInspectOpen", MethodTypeDesc.of(CD_boolean));
                            code.ifeq(cont);
                            code.aload(0);
                            code.iconst_1();
                            code.invokevirtual(CD_RENDER_HAND_EVENT, "setCanceled", MethodTypeDesc.of(CD_void, CD_boolean));
                            code.return_();
                            code.labelBinding(cont);
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            if ("submit".equals(name)
                    && "(Lnet/neoforged/neoforge/client/event/SubmitCustomGeometryEvent;)V".equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emitted = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emitted) {
                            emitted = true;
                            emitMenuInspect3DSubmit(code);
                            emitBlacksmithOverlayFrameMaintenance(code, bm);
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            if (bm.anvilShimmerMethod != null
                    && bm.anvilShimmerMethod.equals(name)
                    && bm.anvilShimmerDesc.equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emitted = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emitted) {
                            emitted = true;
                            Label cont = code.newLabel();
                            code.invokestatic(CD_ANVIL_INSPECT, "isInspectActive", MethodTypeDesc.of(CD_boolean));
                            code.ifeq(cont);
                            code.return_();
                            code.labelBinding(cont);
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            if (bm.anvilWeaponMethod != null
                    && bm.anvilWeaponMethod.equals(name)
                    && bm.anvilWeaponDesc.equals(desc)
                    && bm.cdBladeComponent != null
                    && bm.cdBladeQuad != null
                    && bm.bladeMeshMethod != null
                    && bm.bladeMeshDesc != null
                    && bm.bladeSubmitQuadsMethod != null
                    && bm.bladeSubmitQuadsDesc != null) {
                MethodTypeDesc mtd = mm.methodTypeSymbol();
                int slotCursor = 0;
                int foundBoolSlot = -1;
                for (int i = 0; i < mtd.parameterCount(); i++) {
                    ClassDesc pt = mtd.parameterType(i);
                    if (CD_boolean.equals(pt)) {
                        foundBoolSlot = slotCursor;
                    }
                    slotCursor += (CD_long.equals(pt) || CD_double.equals(pt)) ? 2 : 1;
                }
                if (foundBoolSlot < 0) {
                    cb.with(ce);
                    return;
                }
                final int boolParamSlot = foundBoolSlot;

                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emittedEntry = false;
                    private boolean replacedComp = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emittedEntry) {
                            emittedEntry = true;
                            code.iload(boolParamSlot);
                            code.invokestatic(CD_ANVIL_INSPECT, "beginAnvilWeaponSubmit",
                                    MethodTypeDesc.of(CD_void, CD_boolean));
                        }

                        if (!replacedComp
                                && e instanceof InvokeInstruction inv
                                && inv.typeSymbol().returnType().equals(bm.cdBladeComponent)) {
                            replacedComp = true;
                            code.with(e);
                            code.iload(boolParamSlot);
                            code.invokestatic(CD_ANVIL_INSPECT, "selectAnvilComponent",
                                    MethodTypeDesc.of(CD_Object, CD_Object, CD_boolean));
                            code.checkcast(bm.cdBladeComponent);
                            return;
                        }

                        if (bm.anvilLocalMeshMethod != null
                                && e instanceof InvokeInstruction inv
                                && inv.opcode() == Opcode.INVOKESTATIC
                                && bm.anvilRendererInternal.equals(inv.owner().asInternalName())
                                && bm.anvilLocalMeshMethod.equals(inv.name().stringValue())
                                && bm.bladeMeshDesc.equals(inv.typeSymbol().descriptorString())) {
                            Label useLocal = code.newLabel();
                            Label meshReady = code.newLabel();
                            code.iload(boolParamSlot);
                            code.invokestatic(CD_ANVIL_INSPECT, "shouldUseDirectMesh",
                                    MethodTypeDesc.of(CD_boolean, CD_boolean));
                            code.ifeq(useLocal);
                            code.invokestatic(bm.cdBladeRenderer, bm.bladeMeshMethod,
                                    MethodTypeDesc.ofDescriptor(bm.bladeMeshDesc));
                            code.goto_(meshReady);
                            code.labelBinding(useLocal);
                            code.with(e);
                            code.labelBinding(meshReady);
                            return;
                        }

                        if (e instanceof InvokeInstruction inv
                                && inv.opcode() == Opcode.INVOKESTATIC
                                && bm.bladeRendererInternal.equals(inv.owner().asInternalName())
                                && bm.bladeSubmitQuadsMethod.equals(inv.name().stringValue())
                                && bm.bladeSubmitQuadsDesc.equals(inv.typeSymbol().descriptorString())) {
                            Label doSubmit = code.newLabel();
                            code.invokestatic(CD_ANVIL_INSPECT, "isSubmittingInspectedWeapon",
                                    MethodTypeDesc.of(CD_boolean));
                            code.ifeq(doSubmit);

                            int tintSlot = code.allocateLocal(TypeKind.INT);
                            int overlaySlot = code.allocateLocal(TypeKind.INT);
                            int lightSlot = code.allocateLocal(TypeKind.INT);
                            int engSlot = code.allocateLocal(TypeKind.REFERENCE);
                            int listSlot = code.allocateLocal(TypeKind.REFERENCE);
                            int poseSlot = code.allocateLocal(TypeKind.REFERENCE);
                            int sizeSlot = code.allocateLocal(TypeKind.INT);
                            int idxSlot = code.allocateLocal(TypeKind.INT);
                            int xfSlot = code.allocateLocal(TypeKind.REFERENCE);

                            code.istore(tintSlot);
                            code.istore(overlaySlot);
                            code.istore(lightSlot);
                            code.astore(engSlot);
                            code.astore(listSlot);
                            code.astore(poseSlot);

                            code.aload(listSlot);
                            code.invokeinterface(CD_LIST, "size", MethodTypeDesc.of(CD_int));
                            code.istore(sizeSlot);
                            code.iconst_0();
                            code.istore(idxSlot);

                            Label scanHead = code.newLabel();
                            Label scanEnd = code.newLabel();
                            code.labelBinding(scanHead);
                            code.iload(idxSlot);
                            code.iload(sizeSlot);
                            code.if_icmpge(scanEnd);
                            code.aload(listSlot);
                            code.iload(idxSlot);
                            code.invokeinterface(CD_LIST, "get", MethodTypeDesc.of(CD_Object, CD_int));
                            code.checkcast(bm.cdBladeQuad);
                            code.invokevirtual(bm.cdBladeQuad, "xyz", MethodTypeDesc.of(CD_float.arrayType()));
                            code.invokestatic(CD_ANVIL_INSPECT, "accumulateQuadXyz",
                                    MethodTypeDesc.of(CD_void, CD_float.arrayType()));
                            code.iinc(idxSlot, 1);
                            code.goto_(scanHead);
                            code.labelBinding(scanEnd);

                            code.invokestatic(CD_ANVIL_INSPECT, "computeInspectTransform",
                                    MethodTypeDesc.of(CD_float.arrayType()));
                            code.astore(xfSlot);

                            code.aload(poseSlot);
                            code.aload(xfSlot);
                            code.iconst_0();
                            code.faload();
                            code.aload(xfSlot);
                            code.iconst_1();
                            code.faload();
                            code.aload(xfSlot);
                            code.iconst_2();
                            code.faload();
                            code.invokevirtual(CD_POSE_STACK, "translate",
                                    MethodTypeDesc.of(CD_void, CD_float, CD_float, CD_float));

                            code.aload(poseSlot);
                            code.new_(CD_QUAT);
                            code.dup();
                            code.aload(xfSlot);
                            code.iconst_3();
                            code.faload();
                            code.aload(xfSlot);
                            code.iconst_4();
                            code.faload();
                            code.aload(xfSlot);
                            code.iconst_5();
                            code.faload();
                            code.aload(xfSlot);
                            code.bipush(6);
                            code.faload();
                            code.invokespecial(CD_QUAT, "<init>",
                                    MethodTypeDesc.of(CD_void, CD_float, CD_float, CD_float, CD_float));
                            code.invokevirtual(CD_POSE_STACK, "mulPose", MethodTypeDesc.of(CD_void, CD_QUATC));

                            code.aload(poseSlot);
                            code.aload(xfSlot);
                            code.bipush(7);
                            code.faload();
                            code.aload(xfSlot);
                            code.bipush(8);
                            code.faload();
                            code.aload(xfSlot);
                            code.bipush(9);
                            code.faload();
                            code.invokevirtual(CD_POSE_STACK, "translate",
                                    MethodTypeDesc.of(CD_void, CD_float, CD_float, CD_float));

                            code.aload(poseSlot);
                            code.aload(listSlot);
                            code.aload(engSlot);
                            code.iload(lightSlot);
                            code.iload(overlaySlot);
                            code.iload(tintSlot);

                            code.labelBinding(doSubmit);
                            code.with(e);
                            return;
                        }

                        if (e instanceof java.lang.classfile.instruction.ReturnInstruction) {
                            code.invokestatic(CD_ANVIL_INSPECT, "endAnvilWeaponSubmit", MethodTypeDesc.of(CD_void));
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            cb.with(ce);
        });
    }

    public static boolean canEmitBladeOverlay(Mapper.BlacksmithMappings bm) {
        return bm != null
                && bm.screenStageField != null
                && bm.cdStage != null
                && bm.camIsActiveMethod != null
                && bm.camActivePosMethod != null
                && bm.camIsFlippedMethod != null
                && bm.camBladeTransformMethod != null
                && bm.camProjectLocalMethod != null
                && bm.cdBsScreenProj != null
                && bm.camTotalLenMethod != null
                && bm.camMaxThickMethod != null
                && bm.cdAnvilRenderer != null
                && bm.anvilHearthProgMethod != null
                && bm.cdSession != null
                && bm.sessionTemplateMethod != null
                && bm.cdTemplate != null
                && bm.cdSection != null
                && bm.screenBuildGridMethod != null
                && bm.cdBladeGrid != null
                && bm.cdForgeClientState != null
                && bm.forgeSessionField != null
                && bm.forgeRowsField != null
                && bm.forgeColsField != null
                && bm.forgeC0Field != null
                && bm.forgeCellsField != null
                && bm.forgeShadesField != null
                && bm.forgeInlaysField != null;
    }

    private static void emitBlacksmithOverlayFrameMaintenance(CodeBuilder code, Mapper.BlacksmithMappings bm) {
        int relSlot = code.allocateLocal(TypeKind.REFERENCE);
        Label noRel = code.newLabel();
        code.invokestatic(CD_BS_QUAD, "consumePendingReleaseId", MethodTypeDesc.of(CD_Object));
        code.astore(relSlot);
        code.aload(relSlot);
        code.ifnull(noRel);
        code.invokestatic(CD_MC, "getInstance", MethodTypeDesc.of(CD_MC));
        code.invokevirtual(CD_MC, "getTextureManager", MethodTypeDesc.of(CD_TEX_MGR));
        code.aload(relSlot);
        code.checkcast(CD_ID);
        code.invokevirtual(CD_TEX_MGR, "release", MethodTypeDesc.of(CD_void, CD_ID));
        code.labelBinding(noRel);
    }

    /**
     * Emits Blacksmithing Blade Overlay rendering directly inside BlacksmithScreen.extractRenderState
     * in unscaled GUI coordinates right before SAO scales and draws its left/bottom tool buttons.
     * Compatible with Iris Shaders, Distant Horizons, and 3rd-party multiplayer servers.
     */
    private static void emitDrawBlacksmithOverlay(CodeBuilder code, Mapper.BlacksmithMappings bm) {
        int relSlot = code.allocateLocal(TypeKind.REFERENCE);
        Label noRel = code.newLabel();
        code.invokestatic(CD_BS_QUAD, "consumePendingReleaseId", MethodTypeDesc.of(CD_Object));
        code.astore(relSlot);
        code.aload(relSlot);
        code.ifnull(noRel);
        code.invokestatic(CD_MC, "getInstance", MethodTypeDesc.of(CD_MC));
        code.invokevirtual(CD_MC, "getTextureManager", MethodTypeDesc.of(CD_TEX_MGR));
        code.aload(relSlot);
        code.checkcast(CD_ID);
        code.invokevirtual(CD_TEX_MGR, "release", MethodTypeDesc.of(CD_void, CD_ID));
        code.labelBinding(noRel);

        Label ret = code.newLabel();
        Label stageOk = code.newLabel();

        int stSlot = code.allocateLocal(TypeKind.REFERENCE);
        int stageOrdSlot = code.allocateLocal(TypeKind.INT);
        code.aload(0);
        code.getfield(bm.cdScreen, bm.screenStageField, bm.cdStage);
        code.astore(stSlot);
        code.aload(stSlot);
        code.ifnull(ret);
        code.aload(stSlot);
        code.invokevirtual(CD_ENUM, "ordinal", MethodTypeDesc.of(CD_int));
        code.istore(stageOrdSlot);

        code.iload(stageOrdSlot);
        code.iconst_1();
        code.if_icmpeq(stageOk);
        code.iload(stageOrdSlot);
        code.iconst_2();
        code.if_icmpne(ret);

        code.labelBinding(stageOk);
        code.invokestatic(bm.cdCamera, bm.camIsActiveMethod, MethodTypeDesc.of(CD_boolean));
        code.ifeq(ret);

        code.invokestatic(CD_BS_OVERLAY, "hasBlueprint", MethodTypeDesc.of(CD_boolean));
        code.ifeq(ret);

        int sessSlot = code.allocateLocal(TypeKind.REFERENCE);
        code.getstatic(bm.cdForgeClientState, bm.forgeSessionField, bm.cdSession);
        code.astore(sessSlot);
        code.aload(sessSlot);
        code.ifnull(ret);

        // Compute template baseC0 inline from session.template().guide()
        int tmplSlot = code.allocateLocal(TypeKind.REFERENCE);
        int listSlot = code.allocateLocal(TypeKind.REFERENCE);
        int sizeSlot = code.allocateLocal(TypeKind.INT);
        int idxSlot = code.allocateLocal(TypeKind.INT);
        int minZSlot = code.allocateLocal(TypeKind.FLOAT);
        int secSlot = code.allocateLocal(TypeKind.REFERENCE);
        int zSlot = code.allocateLocal(TypeKind.FLOAT);
        int baseC0Slot = code.allocateLocal(TypeKind.FLOAT);

        code.aload(sessSlot);
        code.invokevirtual(bm.cdSession, bm.sessionTemplateMethod, MethodTypeDesc.of(bm.cdTemplate));
        code.astore(tmplSlot);
        code.aload(tmplSlot);
        code.ifnull(ret);
        code.aload(tmplSlot);
        code.invokevirtual(bm.cdTemplate, "guide", MethodTypeDesc.of(CD_LIST));
        code.astore(listSlot);
        code.aload(listSlot);
        code.ifnull(ret);

        code.fconst_0();
        code.fstore(minZSlot);
        code.aload(listSlot);
        code.invokeinterface(CD_LIST, "size", MethodTypeDesc.of(CD_int));
        code.istore(sizeSlot);
        code.iconst_0();
        code.istore(idxSlot);

        Label gLoop = code.newLabel();
        Label gEnd = code.newLabel();
        Label gAssign = code.newLabel();
        Label gNext = code.newLabel();

        code.labelBinding(gLoop);
        code.iload(idxSlot);
        code.iload(sizeSlot);
        code.if_icmpge(gEnd);

        code.aload(listSlot);
        code.iload(idxSlot);
        code.invokeinterface(CD_LIST, "get", MethodTypeDesc.of(CD_Object, CD_int));
        code.checkcast(bm.cdSection);
        code.astore(secSlot);

        code.aload(secSlot);
        code.invokevirtual(bm.cdSection, "offsetPx", MethodTypeDesc.of(CD_float));
        code.aload(secSlot);
        code.invokevirtual(bm.cdSection, "widthPx", MethodTypeDesc.of(CD_float));
        code.ldc(0.5f);
        code.fmul();
        code.fsub();
        code.fstore(zSlot);

        code.iload(idxSlot);
        code.ifeq(gAssign);
        code.fload(zSlot);
        code.fload(minZSlot);
        code.fcmpg();
        code.ifge(gNext);

        code.labelBinding(gAssign);
        code.fload(zSlot);
        code.fstore(minZSlot);

        code.labelBinding(gNext);
        code.iinc(idxSlot, 1);
        code.goto_(gLoop);

        code.labelBinding(gEnd);
        code.fload(minZSlot);
        code.invokestatic(CD_BS_OVERLAY, "finishBaseC0", MethodTypeDesc.of(CD_float, CD_float));
        code.fstore(baseC0Slot);

        // Build BladeGrid & sync ForgeClientState via BlacksmithScreen's own grid helper
        int gridSlot = code.allocateLocal(TypeKind.REFERENCE);
        code.aload(0);
        code.aload(sessSlot);
        code.invokevirtual(bm.cdScreen, bm.screenBuildGridMethod,
                MethodTypeDesc.of(bm.cdBladeGrid, bm.cdSession));
        code.astore(gridSlot);
        code.aload(gridSlot);
        code.ifnull(ret);

        int verSlot = code.allocateLocal(TypeKind.INT);
        ClassDesc cdBool2D = CD_boolean.arrayType().arrayType();
        ClassDesc cdByteArr = CD_byte.arrayType();
        code.iload(stageOrdSlot);
        code.fload(baseC0Slot);
        code.aload(gridSlot);
        code.invokevirtual(bm.cdBladeGrid, "rows", MethodTypeDesc.of(CD_int));
        code.aload(gridSlot);
        code.invokevirtual(bm.cdBladeGrid, "cols", MethodTypeDesc.of(CD_int));
        code.aload(gridSlot);
        code.invokevirtual(bm.cdBladeGrid, "c0", MethodTypeDesc.of(CD_float));
        code.aload(gridSlot);
        code.invokevirtual(bm.cdBladeGrid, "filled", MethodTypeDesc.of(cdBool2D));
        code.getstatic(bm.cdForgeClientState, bm.forgeRowsField, CD_int);
        code.getstatic(bm.cdForgeClientState, bm.forgeColsField, CD_int);
        code.getstatic(bm.cdForgeClientState, bm.forgeC0Field, CD_float);
        code.getstatic(bm.cdForgeClientState, bm.forgeCellsField, cdByteArr);
        code.getstatic(bm.cdForgeClientState, bm.forgeShadesField, cdByteArr);
        code.getstatic(bm.cdForgeClientState, bm.forgeInlaysField, cdByteArr);
        code.invokestatic(CD_BS_OVERLAY, "updateFromAnvilSafe", MethodTypeDesc.of(
                CD_int,
                CD_int, CD_float, CD_int, CD_int, CD_float, cdBool2D,
                CD_int, CD_int, CD_float, cdByteArr, cdByteArr, cdByteArr));
        code.istore(verSlot);

        code.invokestatic(CD_BS_OVERLAY, "isActive", MethodTypeDesc.of(CD_boolean));
        code.ifeq(ret);

        int hearthSlot = code.allocateLocal(TypeKind.FLOAT);
        code.invokestatic(bm.cdAnvilRenderer, bm.anvilHearthProgMethod, MethodTypeDesc.of(CD_float));
        code.fstore(hearthSlot);
        code.fload(hearthSlot);
        code.ldc(0.15f);
        code.fcmpg();
        code.ifge(ret);

        int owSlot = code.allocateLocal(TypeKind.INT);
        int ohSlot = code.allocateLocal(TypeKind.INT);
        int srcPxSlot = code.allocateLocal(TypeKind.REFERENCE);
        code.invokestatic(CD_BS_OVERLAY, "getWidth", MethodTypeDesc.of(CD_int));
        code.istore(owSlot);
        code.invokestatic(CD_BS_OVERLAY, "getHeight", MethodTypeDesc.of(CD_int));
        code.istore(ohSlot);
        code.iload(owSlot);
        code.ifle(ret);
        code.iload(ohSlot);
        code.ifle(ret);
        code.invokestatic(CD_BS_OVERLAY, "getRenderPixels", MethodTypeDesc.of(CD_int.arrayType()));
        code.astore(srcPxSlot);
        code.aload(srcPxSlot);
        code.ifnull(ret);

        int totalLenSlot = code.allocateLocal(TypeKind.FLOAT);
        int maxThickSlot = code.allocateLocal(TypeKind.FLOAT);
        int x1Slot = code.allocateLocal(TypeKind.FLOAT);
        int z1Slot = code.allocateLocal(TypeKind.FLOAT);
        int yValSlot = code.allocateLocal(TypeKind.FLOAT);
        int activePosSlot = code.allocateLocal(TypeKind.REFERENCE);
        int flippedSlot = code.allocateLocal(TypeKind.INT);
        int swSlot = code.allocateLocal(TypeKind.INT);
        int shSlot = code.allocateLocal(TypeKind.INT);

        code.aload(sessSlot);
        code.invokestatic(bm.cdCamera, bm.camTotalLenMethod, MethodTypeDesc.of(CD_float, bm.cdSession));
        code.fstore(totalLenSlot);

        code.aload(sessSlot);
        code.invokestatic(bm.cdCamera, bm.camMaxThickMethod, MethodTypeDesc.of(CD_float, bm.cdSession));
        code.fstore(maxThickSlot);

        code.iload(owSlot);
        code.i2f();
        code.ldc(0.25f);
        code.fmul();
        code.fstore(x1Slot);

        code.fload(baseC0Slot);
        code.iload(ohSlot);
        code.i2f();
        code.ldc(0.25f);
        code.fmul();
        code.fadd();
        code.fstore(z1Slot);

        code.fload(maxThickSlot);
        code.ldc(0.5f);
        code.fmul();
        code.fstore(yValSlot);

        Label notFlipped = code.newLabel();
        Label gotFlipped = code.newLabel();
        code.invokestatic(bm.cdCamera, bm.camActivePosMethod, MethodTypeDesc.of(CD_BLOCK_POS));
        code.astore(activePosSlot);
        code.aload(activePosSlot);
        code.ifnull(notFlipped);
        code.aload(activePosSlot);
        code.invokestatic(bm.cdCamera, bm.camIsFlippedMethod, MethodTypeDesc.of(CD_boolean, CD_BLOCK_POS));
        code.istore(flippedSlot);
        code.goto_(gotFlipped);
        code.labelBinding(notFlipped);
        code.iconst_0();
        code.istore(flippedSlot);
        code.labelBinding(gotFlipped);

        code.aload(0);
        code.getfield(bm.cdScreen, "width", CD_int);
        code.istore(swSlot);
        code.aload(0);
        code.getfield(bm.cdScreen, "height", CD_int);
        code.istore(shSlot);

        int locTmpSlot = code.allocateLocal(TypeKind.REFERENCE);
        int[] projSlots = new int[4];
        for (int i = 0; i < 4; i++) {
            projSlots[i] = code.allocateLocal(TypeKind.REFERENCE);
            if (i == 0 || i == 3) {
                code.fconst_0();
            } else {
                code.fload(x1Slot);
            }
            if (i == 0 || i == 1) {
                code.fload(baseC0Slot);
            } else {
                code.fload(z1Slot);
            }
            code.fload(yValSlot);
            code.fload(totalLenSlot);
            code.fload(maxThickSlot);
            code.fload(hearthSlot);
            code.iload(flippedSlot);
            code.invokestatic(bm.cdCamera, bm.camBladeTransformMethod, MethodTypeDesc.of(
                    CD_float.arrayType(),
                    CD_float, CD_float, CD_float, CD_float, CD_float, CD_float, CD_boolean));
            code.astore(locTmpSlot);
            code.aload(locTmpSlot);
            code.ifnull(ret);

            code.aload(locTmpSlot);
            code.iconst_0();
            code.faload();
            code.aload(locTmpSlot);
            code.iconst_1();
            code.faload();
            code.aload(locTmpSlot);
            code.iconst_2();
            code.faload();
            code.iload(swSlot);
            code.iload(shSlot);
            code.invokestatic(bm.cdCamera, bm.camProjectLocalMethod,
                    MethodTypeDesc.of(bm.cdBsScreenProj, CD_float, CD_float, CD_float, CD_int, CD_int));
            code.astore(projSlots[i]);
            code.aload(projSlots[i]);
            code.ifnull(ret);
        }

        code.iload(verSlot);
        code.iload(owSlot);
        code.iload(ohSlot);
        code.aload(srcPxSlot);
        code.iload(swSlot);
        code.iload(shSlot);
        for (int i = 0; i < 4; i++) {
            code.aload(projSlots[i]);
            code.invokevirtual(bm.cdBsScreenProj, "x", MethodTypeDesc.of(CD_double));
            code.aload(projSlots[i]);
            code.invokevirtual(bm.cdBsScreenProj, "y", MethodTypeDesc.of(CD_double));
        }
        code.invokestatic(CD_BS_QUAD, "prepare", MethodTypeDesc.of(
                CD_boolean,
                CD_int, CD_int, CD_int, CD_int.arrayType(), CD_int, CD_int,
                CD_double, CD_double, CD_double, CD_double, CD_double, CD_double, CD_double, CD_double));
        code.ifeq(ret);

        int warpVerSlot = code.allocateLocal(TypeKind.INT);
        int texWSlot = code.allocateLocal(TypeKind.INT);
        int texHSlot = code.allocateLocal(TypeKind.INT);
        code.invokestatic(CD_BS_QUAD, "getWarpVersion", MethodTypeDesc.of(CD_int));
        code.istore(warpVerSlot);
        code.invokestatic(CD_BS_QUAD, "getTexW", MethodTypeDesc.of(CD_int));
        code.istore(texWSlot);
        code.invokestatic(CD_BS_QUAD, "getTexH", MethodTypeDesc.of(CD_int));
        code.istore(texHSlot);

        Label needUpload = code.newLabel();
        Label textureReady = code.newLabel();
        code.iload(warpVerSlot);
        code.invokestatic(CD_BS_QUAD, "getUploadedVersion", MethodTypeDesc.of(CD_int));
        code.if_icmpne(needUpload);
        code.invokestatic(CD_BS_QUAD, "getTextureId", MethodTypeDesc.of(CD_Object));
        code.ifnonnull(textureReady);

        code.labelBinding(needUpload);
        int pxSlot = code.allocateLocal(TypeKind.REFERENCE);
        int texSlot = code.allocateLocal(TypeKind.REFERENCE);
        int imgSlot = code.allocateLocal(TypeKind.REFERENCE);
        int idSlot = code.allocateLocal(TypeKind.REFERENCE);
        int ySlot = code.allocateLocal(TypeKind.INT);
        int xSlot = code.allocateLocal(TypeKind.INT);
        int rowOffSlot = code.allocateLocal(TypeKind.INT);

        code.invokestatic(CD_BS_QUAD, "getPixels", MethodTypeDesc.of(CD_int.arrayType()));
        code.astore(pxSlot);
        code.aload(pxSlot);
        code.ifnull(ret);

        code.new_(CD_DYN_TEX);
        code.dup();
        code.invokestatic(CD_BS_QUAD, "labelSupplier", MethodTypeDesc.of(CD_SUPPLIER));
        code.iload(texWSlot);
        code.iload(texHSlot);
        code.iconst_0();
        code.invokespecial(CD_DYN_TEX, "<init>",
                MethodTypeDesc.of(CD_void, CD_SUPPLIER, CD_int, CD_int, CD_boolean));
        code.astore(texSlot);

        code.aload(texSlot);
        code.invokevirtual(CD_DYN_TEX, "getPixels", MethodTypeDesc.of(CD_NATIVE_IMAGE));
        code.astore(imgSlot);

        code.iconst_0();
        code.istore(ySlot);
        Label yLoop = code.newLabel();
        Label yEnd = code.newLabel();
        code.labelBinding(yLoop);
        code.iload(ySlot);
        code.iload(texHSlot);
        code.if_icmpge(yEnd);

        code.iload(ySlot);
        code.iload(texWSlot);
        code.imul();
        code.istore(rowOffSlot);

        code.iconst_0();
        code.istore(xSlot);
        Label xLoop = code.newLabel();
        Label xEnd = code.newLabel();
        code.labelBinding(xLoop);
        code.iload(xSlot);
        code.iload(texWSlot);
        code.if_icmpge(xEnd);

        code.aload(imgSlot);
        code.iload(xSlot);
        code.iload(ySlot);
        code.aload(pxSlot);
        code.iload(rowOffSlot);
        code.iload(xSlot);
        code.iadd();
        code.iaload();
        code.invokevirtual(CD_NATIVE_IMAGE, "setPixel", MethodTypeDesc.of(CD_void, CD_int, CD_int, CD_int));

        code.iinc(xSlot, 1);
        code.goto_(xLoop);
        code.labelBinding(xEnd);

        code.iinc(ySlot, 1);
        code.goto_(yLoop);
        code.labelBinding(yEnd);

        code.aload(texSlot);
        code.invokevirtual(CD_DYN_TEX, "upload", MethodTypeDesc.of(CD_void));

        code.ldc("minecraft");
        code.ldc("blacksmith_overlay");
        code.invokestatic(CD_ID, "fromNamespaceAndPath", MethodTypeDesc.of(CD_ID, CD_String, CD_String));
        code.astore(idSlot);

        code.invokestatic(CD_MC, "getInstance", MethodTypeDesc.of(CD_MC));
        code.invokevirtual(CD_MC, "getTextureManager", MethodTypeDesc.of(CD_TEX_MGR));
        code.aload(idSlot);
        code.aload(texSlot);
        code.invokevirtual(CD_TEX_MGR, "register", MethodTypeDesc.of(CD_void, CD_ID, CD_ABS_TEX));

        code.iload(warpVerSlot);
        code.aload(idSlot);
        code.invokestatic(CD_BS_QUAD, "markUploaded", MethodTypeDesc.of(CD_void, CD_int, CD_Object));

        code.labelBinding(textureReady);
        code.aload(1);
        code.getstatic(CD_PIPELINES, "GUI_TEXTURED", CD_PIPELINE);
        code.invokestatic(CD_BS_QUAD, "getTextureId", MethodTypeDesc.of(CD_Object));
        code.checkcast(CD_ID);
        code.invokestatic(CD_BS_QUAD, "getBoxX", MethodTypeDesc.of(CD_int));
        code.invokestatic(CD_BS_QUAD, "getBoxY", MethodTypeDesc.of(CD_int));
        code.fconst_0();
        code.fconst_0();
        code.invokestatic(CD_BS_QUAD, "getBoxW", MethodTypeDesc.of(CD_int));
        code.invokestatic(CD_BS_QUAD, "getBoxH", MethodTypeDesc.of(CD_int));
        code.iload(texWSlot);
        code.iload(texHSlot);
        code.iload(texWSlot);
        code.iload(texHSlot);
        code.invokestatic(CD_BS_OVERLAY, "getTintArgb", MethodTypeDesc.of(CD_int));
        code.invokevirtual(CD_GUI, "blit", MethodTypeDesc.of(
                CD_void, CD_PIPELINE, CD_ID, CD_int, CD_int, CD_float, CD_float,
                CD_int, CD_int, CD_int, CD_int, CD_int, CD_int, CD_int));

        code.labelBinding(ret);
    }

    private static void emitRestoreCameraIfPending(CodeBuilder code) {
        int prevCamSlot = code.allocateLocal(TypeKind.REFERENCE);
        Label noRestore = code.newLabel();
        code.invokestatic(CD_MENU_INSPECT, "consumePendingRestoreCameraType", MethodTypeDesc.of(CD_Object));
        code.astore(prevCamSlot);
        code.aload(prevCamSlot);
        code.ifnull(noRestore);
        code.invokestatic(CD_MC, "getInstance", MethodTypeDesc.of(CD_MC));
        code.getfield(CD_MC, "options", CD_OPTIONS);
        code.aload(prevCamSlot);
        code.checkcast(CD_CAMERA_TYPE);
        code.invokevirtual(CD_OPTIONS, "setCameraType", MethodTypeDesc.of(CD_void, CD_CAMERA_TYPE));
        code.labelBinding(noRestore);
    }

    private static void emitMenuInspect3DSubmit(CodeBuilder code) {
        emitRestoreCameraIfPending(code);

        Label afterInspect = code.newLabel();
        code.invokestatic(CD_MENU_INSPECT, "isInspectOpen", MethodTypeDesc.of(CD_boolean));
        code.ifeq(afterInspect);

        int stackSlot = code.allocateLocal(TypeKind.REFERENCE);
        int mcSlot = code.allocateLocal(TypeKind.REFERENCE);
        int lvlSlot = code.allocateLocal(TypeKind.REFERENCE);
        int camSlot = code.allocateLocal(TypeKind.REFERENCE);
        int stateSlot = code.allocateLocal(TypeKind.REFERENCE);
        int xfSlot = code.allocateLocal(TypeKind.REFERENCE);
        int poseSlot = code.allocateLocal(TypeKind.REFERENCE);

        code.invokestatic(CD_MENU_INSPECT, "getInspectedStack", MethodTypeDesc.of(CD_Object));
        code.astore(stackSlot);
        code.aload(stackSlot);
        code.ifnull(afterInspect);

        code.invokestatic(CD_MC, "getInstance", MethodTypeDesc.of(CD_MC));
        code.astore(mcSlot);
        code.aload(mcSlot);
        code.ifnull(afterInspect);

        code.aload(mcSlot);
        code.getfield(CD_MC, "level", CD_CLIENT_LEVEL);
        code.astore(lvlSlot);
        code.aload(lvlSlot);
        code.ifnull(afterInspect);

        Label camAlreadySaved = code.newLabel();
        code.invokestatic(CD_MENU_INSPECT, "needsCameraSave", MethodTypeDesc.of(CD_boolean));
        code.ifeq(camAlreadySaved);
        code.aload(mcSlot);
        code.getfield(CD_MC, "options", CD_OPTIONS);
        code.invokevirtual(CD_OPTIONS, "getCameraType", MethodTypeDesc.of(CD_CAMERA_TYPE));
        code.invokestatic(CD_MENU_INSPECT, "recordSavedCameraType", MethodTypeDesc.of(CD_void, CD_Object));
        code.aload(mcSlot);
        code.getfield(CD_MC, "options", CD_OPTIONS);
        code.getstatic(CD_CAMERA_TYPE, "FIRST_PERSON", CD_CAMERA_TYPE);
        code.invokevirtual(CD_OPTIONS, "setCameraType", MethodTypeDesc.of(CD_void, CD_CAMERA_TYPE));
        code.labelBinding(camAlreadySaved);

        code.aload(mcSlot);
        code.getfield(CD_MC, "gameRenderer", CD_GAME_RENDERER);
        code.invokevirtual(CD_GAME_RENDERER, "mainCamera", MethodTypeDesc.of(CD_MC_CAMERA));
        code.astore(camSlot);
        code.aload(camSlot);
        code.invokevirtual(CD_MC_CAMERA, "yRot", MethodTypeDesc.of(CD_float));
        code.aload(camSlot);
        code.invokevirtual(CD_MC_CAMERA, "xRot", MethodTypeDesc.of(CD_float));
        code.invokestatic(CD_MENU_INSPECT, "recordCameraAngles", MethodTypeDesc.of(CD_void, CD_float, CD_float));

        Label stateReady = code.newLabel();
        code.invokestatic(CD_MENU_INSPECT, "getCachedRenderState", MethodTypeDesc.of(CD_Object));
        code.astore(stateSlot);
        code.aload(stateSlot);
        code.ifnonnull(stateReady);
        code.new_(CD_ITEM_RENDER_STATE);
        code.dup();
        code.invokespecial(CD_ITEM_RENDER_STATE, "<init>", MethodTypeDesc.of(CD_void));
        code.astore(stateSlot);
        code.aload(stateSlot);
        code.invokestatic(CD_MENU_INSPECT, "setCachedRenderState", MethodTypeDesc.of(CD_void, CD_Object));
        code.labelBinding(stateReady);

        code.invokestatic(CD_MENU_INSPECT, "beginUpdateInspectItem", MethodTypeDesc.of(CD_void));
        code.aload(mcSlot);
        code.invokevirtual(CD_MC, "getItemModelResolver", MethodTypeDesc.of(CD_ITEM_MODEL_RESOLVER));
        code.aload(stateSlot);
        code.checkcast(CD_ITEM_RENDER_STATE);
        code.aload(stackSlot);
        code.checkcast(CD_ITEM_STACK);
        code.getstatic(CD_ITEM_DISPLAY_CTX, "NONE", CD_ITEM_DISPLAY_CTX);
        code.aload(lvlSlot);
        code.aconst_null();
        code.iconst_0();
        code.invokevirtual(CD_ITEM_MODEL_RESOLVER, "updateForTopItem",
                MethodTypeDesc.of(CD_void, CD_ITEM_RENDER_STATE, CD_ITEM_STACK,
                        CD_ITEM_DISPLAY_CTX, CD_LEVEL, CD_ITEM_OWNER, CD_int));
        code.invokestatic(CD_MENU_INSPECT, "endUpdateInspectItem", MethodTypeDesc.of(CD_void));

        code.aload(stackSlot);
        code.aload(stateSlot);
        code.invokestatic(CD_MENU_EXTENTS, "updateForInspect",
                MethodTypeDesc.of(CD_void, CD_Object, CD_Object));

        code.invokestatic(CD_MENU_INSPECT, "computeWorldTransform", MethodTypeDesc.of(CD_float.arrayType()));
        code.astore(xfSlot);

        code.new_(CD_POSE_STACK);
        code.dup();
        code.invokespecial(CD_POSE_STACK, "<init>", MethodTypeDesc.of(CD_void));
        code.astore(poseSlot);

        code.aload(poseSlot);
        code.aload(xfSlot);
        code.iconst_0();
        code.faload();
        code.aload(xfSlot);
        code.iconst_1();
        code.faload();
        code.aload(xfSlot);
        code.iconst_2();
        code.faload();
        code.invokevirtual(CD_POSE_STACK, "translate",
                MethodTypeDesc.of(CD_void, CD_float, CD_float, CD_float));

        code.aload(poseSlot);
        code.new_(CD_QUAT);
        code.dup();
        code.aload(xfSlot);
        code.iconst_3();
        code.faload();
        code.aload(xfSlot);
        code.iconst_4();
        code.faload();
        code.aload(xfSlot);
        code.iconst_5();
        code.faload();
        code.aload(xfSlot);
        code.bipush(6);
        code.faload();
        code.invokespecial(CD_QUAT, "<init>",
                MethodTypeDesc.of(CD_void, CD_float, CD_float, CD_float, CD_float));
        code.invokevirtual(CD_POSE_STACK, "mulPose", MethodTypeDesc.of(CD_void, CD_QUATC));

        code.aload(poseSlot);
        code.aload(xfSlot);
        code.bipush(7);
        code.faload();
        code.aload(xfSlot);
        code.bipush(7);
        code.faload();
        code.aload(xfSlot);
        code.bipush(7);
        code.faload();
        code.invokevirtual(CD_POSE_STACK, "scale",
                MethodTypeDesc.of(CD_void, CD_float, CD_float, CD_float));

        // Center ALL layers together around the item's unified 3D bounding-box midpoint
        code.aload(poseSlot);
        code.invokestatic(CD_MENU_INSPECT, "getBladeCenterX", MethodTypeDesc.of(CD_float));
        code.fneg();
        code.invokestatic(CD_MENU_INSPECT, "getBladeCenterY", MethodTypeDesc.of(CD_float));
        code.fneg();
        code.invokestatic(CD_MENU_INSPECT, "getBladeCenterZ", MethodTypeDesc.of(CD_float));
        code.fneg();
        code.invokevirtual(CD_POSE_STACK, "translate",
                MethodTypeDesc.of(CD_void, CD_float, CD_float, CD_float));

        code.invokestatic(CD_MENU_INSPECT, "beginSubmitInspectItem", MethodTypeDesc.of(CD_void));
        code.aload(stateSlot);
        code.checkcast(CD_ITEM_RENDER_STATE);
        code.aload(poseSlot);
        code.aload(0);
        code.invokevirtual(CD_SUBMIT_GEOM_EVENT, "getSubmitNodeCollector", MethodTypeDesc.of(CD_SUBMIT_COLLECTOR));
        code.ldc(15728880);
        code.getstatic(CD_OVERLAY_TEX, "NO_OVERLAY", CD_int);
        code.iconst_0();
        code.invokevirtual(CD_ITEM_RENDER_STATE, "submit",
                MethodTypeDesc.of(CD_void, CD_POSE_STACK, CD_SUBMIT_COLLECTOR, CD_int, CD_int, CD_int));
        code.invokestatic(CD_MENU_INSPECT, "endSubmitInspectItem", MethodTypeDesc.of(CD_void));

        code.labelBinding(afterInspect);
    }

    public static byte[] transformMenuScreen(byte[] bytes, ClassFile cf, Mapper.MenuInspectMappings mim) {
        ClassModel cm = cf.parse(bytes);
        return cf.transformClass(cm, (cb, ce) -> {
            if (!(ce instanceof MethodModel mm)) {
                cb.with(ce);
                return;
            }
            String name = mm.methodName().stringValue();
            String desc = mm.methodTypeSymbol().descriptorString();

            if ("extractBackground".equals(name)
                    && "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V".equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emitted = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emitted) {
                            emitted = true;
                            Label cont = code.newLabel();
                            code.invokestatic(CD_MENU_INSPECT, "isInspectOpen", MethodTypeDesc.of(CD_boolean));
                            code.ifeq(cont);
                            code.return_();
                            code.labelBinding(cont);
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            if ("extractRenderState".equals(name)
                    && "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V".equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emitted = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emitted) {
                            emitted = true;
                            emitRestoreCameraIfPending(code);

                            Label normalMenu = code.newLabel();
                            code.invokestatic(CD_MENU_INSPECT, "isInspectOpen", MethodTypeDesc.of(CD_boolean));
                            code.ifeq(normalMenu);

                            // Poll GLFW cursor & mouse buttons for 100% smooth drag rotation & Shift-pan
                            int winSlot = code.allocateLocal(TypeKind.REFERENCE);
                            int handleSlot = code.allocateLocal(TypeKind.LONG);
                            int lmbSlot = code.allocateLocal(TypeKind.INT);
                            int rmbSlot = code.allocateLocal(TypeKind.INT);
                            int shiftSlot = code.allocateLocal(TypeKind.INT);
                            int physHSlot = code.allocateLocal(TypeKind.INT);
                            Label afterPoll = code.newLabel();

                            code.invokestatic(CD_MC, "getInstance", MethodTypeDesc.of(CD_MC));
                            code.invokevirtual(CD_MC, "getWindow", MethodTypeDesc.of(CD_WINDOW));
                            code.astore(winSlot);
                            code.aload(winSlot);
                            code.ifnull(afterPoll);

                            code.aload(winSlot);
                            code.invokevirtual(CD_WINDOW, "handle", MethodTypeDesc.of(CD_long));
                            code.lstore(handleSlot);

                            code.lload(handleSlot);
                            code.getstatic(CD_BLACKSMITH, "CURSOR_X", CD_double.arrayType());
                            code.getstatic(CD_BLACKSMITH, "CURSOR_Y", CD_double.arrayType());
                            code.invokestatic(CD_GLFW, "glfwGetCursorPos",
                                    MethodTypeDesc.of(CD_void, CD_long, CD_double.arrayType(), CD_double.arrayType()));

                            Label lmbF = code.newLabel();
                            Label lmbD = code.newLabel();
                            code.lload(handleSlot);
                            code.iconst_0();
                            code.invokestatic(CD_GLFW, "glfwGetMouseButton", MethodTypeDesc.of(CD_int, CD_long, CD_int));
                            code.iconst_1();
                            code.if_icmpne(lmbF);
                            code.iconst_1();
                            code.goto_(lmbD);
                            code.labelBinding(lmbF);
                            code.iconst_0();
                            code.labelBinding(lmbD);
                            code.istore(lmbSlot);

                            Label rmbF = code.newLabel();
                            Label rmbD = code.newLabel();
                            code.lload(handleSlot);
                            code.iconst_1();
                            code.invokestatic(CD_GLFW, "glfwGetMouseButton", MethodTypeDesc.of(CD_int, CD_long, CD_int));
                            code.iconst_1();
                            code.if_icmpne(rmbF);
                            code.iconst_1();
                            code.goto_(rmbD);
                            code.labelBinding(rmbF);
                            code.iconst_0();
                            code.labelBinding(rmbD);
                            code.istore(rmbSlot);

                            Label shT = code.newLabel();
                            Label shD = code.newLabel();
                            code.lload(handleSlot);
                            code.sipush(340);
                            code.invokestatic(CD_GLFW, "glfwGetKey", MethodTypeDesc.of(CD_int, CD_long, CD_int));
                            code.iconst_1();
                            code.if_icmpeq(shT);
                            code.lload(handleSlot);
                            code.sipush(344);
                            code.invokestatic(CD_GLFW, "glfwGetKey", MethodTypeDesc.of(CD_int, CD_long, CD_int));
                            code.iconst_1();
                            code.if_icmpeq(shT);
                            code.iconst_0();
                            code.goto_(shD);
                            code.labelBinding(shT);
                            code.iconst_1();
                            code.labelBinding(shD);
                            code.istore(shiftSlot);

                            code.aload(0);
                            code.getfield(mim.cdMenuScreen, "height", CD_int);
                            code.aload(winSlot);
                            code.invokevirtual(CD_WINDOW, "getGuiScale", MethodTypeDesc.of(CD_int));
                            code.imul();
                            code.istore(physHSlot);

                            code.iload(lmbSlot);
                            code.iload(rmbSlot);
                            code.iload(shiftSlot);
                            code.iload(physHSlot);
                            code.invokestatic(CD_MENU_INSPECT, "onFrameInput",
                                    MethodTypeDesc.of(CD_void, CD_boolean, CD_boolean, CD_boolean, CD_int));

                            code.labelBinding(afterPoll);

                            // Draw sleek SAO Inspect HUD (top item banner + bottom controls & native SAO buttons)
                            int wSlot = code.allocateLocal(TypeKind.INT);
                            int hSlot = code.allocateLocal(TypeKind.INT);
                            int startXSlot = code.allocateLocal(TypeKind.INT);
                            int btnYSlot = code.allocateLocal(TypeKind.INT);

                            code.aload(0);
                            code.getfield(mim.cdMenuScreen, "width", CD_int);
                            code.istore(wSlot);
                            code.aload(0);
                            code.getfield(mim.cdMenuScreen, "height", CD_int);
                            code.istore(hSlot);

                            // Top bar: dark panel surface + 1px subtle grey border
                            code.aload(1);
                            code.iconst_0();
                            code.iconst_0();
                            code.iload(wSlot);
                            code.bipush(26);
                            code.ldc(0xE00F1822);
                            code.invokevirtual(CD_GUI, "fill",
                                    MethodTypeDesc.of(CD_void, CD_int, CD_int, CD_int, CD_int, CD_int));

                            code.aload(1);
                            code.iconst_0();
                            code.bipush(25);
                            code.iload(wSlot);
                            code.bipush(26);
                            code.ldc(0xCC2D3A4A);
                            code.invokevirtual(CD_GUI, "fill",
                                    MethodTypeDesc.of(CD_void, CD_int, CD_int, CD_int, CD_int, CD_int));

                            // Bottom bar: dark panel surface + 1px subtle grey border
                            code.aload(1);
                            code.iconst_0();
                            code.iload(hSlot);
                            code.bipush(42);
                            code.isub();
                            code.iload(wSlot);
                            code.iload(hSlot);
                            code.ldc(0xE60F1822);
                            code.invokevirtual(CD_GUI, "fill",
                                    MethodTypeDesc.of(CD_void, CD_int, CD_int, CD_int, CD_int, CD_int));

                            code.aload(1);
                            code.iconst_0();
                            code.iload(hSlot);
                            code.bipush(42);
                            code.isub();
                            code.iload(wSlot);
                            code.iload(hSlot);
                            code.bipush(41);
                            code.isub();
                            code.ldc(0xCC2D3A4A);
                            code.invokevirtual(CD_GUI, "fill",
                                    MethodTypeDesc.of(CD_void, CD_int, CD_int, CD_int, CD_int, CD_int));

                            if (mim.cdSoundHelper != null && mim.soundCenteredTextMethod != null) {
                                // Item title centered in top bar
                                code.aload(1);
                                code.invokestatic(CD_MENU_INSPECT, "getInspectedTitle", MethodTypeDesc.of(CD_String));
                                code.invokestatic(CD_COMPONENT, "literal",
                                        MethodTypeDesc.of(CD_MUTABLE_COMP, CD_String), true);
                                code.iload(wSlot);
                                code.iconst_2();
                                code.idiv();
                                code.bipush(9);
                                code.ldc(0xFFE6ECF2);
                                code.invokestatic(mim.cdSoundHelper, mim.soundCenteredTextMethod,
                                        MethodTypeDesc.of(CD_void, CD_GUI, CD_COMPONENT, CD_int, CD_int, CD_int));

                                // Zoom readout on top-right (cyan accent)
                                code.aload(1);
                                code.invokestatic(CD_MENU_INSPECT, "getZoomLabel", MethodTypeDesc.of(CD_String));
                                code.invokestatic(CD_COMPONENT, "literal",
                                        MethodTypeDesc.of(CD_MUTABLE_COMP, CD_String), true);
                                code.iload(wSlot);
                                code.bipush(48);
                                code.isub();
                                code.bipush(9);
                                code.ldc(0xFF36CFFF);
                                code.invokestatic(mim.cdSoundHelper, mim.soundCenteredTextMethod,
                                        MethodTypeDesc.of(CD_void, CD_GUI, CD_COMPONENT, CD_int, CD_int, CD_int));

                                // Controls legend above bottom buttons (muted grey)
                                code.aload(1);
                                code.ldc("Drag: 360° Spin   •   Shift+Drag: Move   •   Scroll / ±: Zoom   •   F: CS:GO Showcase");
                                code.invokestatic(CD_COMPONENT, "literal",
                                        MethodTypeDesc.of(CD_MUTABLE_COMP, CD_String), true);
                                code.iload(wSlot);
                                code.iconst_2();
                                code.idiv();
                                code.iload(hSlot);
                                code.bipush(36);
                                code.isub();
                                code.ldc(0xFF8896A8);
                                code.invokestatic(mim.cdSoundHelper, mim.soundCenteredTextMethod,
                                        MethodTypeDesc.of(CD_void, CD_GUI, CD_COMPONENT, CD_int, CD_int, CD_int));
                            }

                            // 3 Native SAO Buttons: Showcase (F), Reset (R), Back (Esc)
                            // totalW = 76 * 3 + 8 * 2 = 244
                            code.iload(wSlot);
                            code.sipush(244);
                            code.isub();
                            code.iconst_2();
                            code.idiv();
                            code.istore(startXSlot);

                            code.iload(hSlot);
                            code.bipush(24);
                            code.isub();
                            code.istore(btnYSlot);

                            MethodTypeDesc drawBtnDesc = MethodTypeDesc.of(
                                    CD_boolean, CD_GUI, CD_COMPONENT,
                                    CD_int, CD_int, CD_int, CD_int, CD_int, CD_int, CD_boolean, CD_float);

                            code.aload(1);
                            code.ldc("Showcase (F)");
                            code.invokestatic(CD_COMPONENT, "literal",
                                    MethodTypeDesc.of(CD_MUTABLE_COMP, CD_String), true);
                            code.iload(startXSlot);
                            code.iload(btnYSlot);
                            code.bipush(76);
                            code.bipush(16);
                            code.iload(2);
                            code.iload(3);
                            code.iconst_1();
                            code.fconst_1();
                            code.invokestatic(mim.cdCardHelper, mim.cardDrawButtonMethod, drawBtnDesc);
                            code.pop();

                            code.aload(1);
                            code.ldc("Reset (R)");
                            code.invokestatic(CD_COMPONENT, "literal",
                                    MethodTypeDesc.of(CD_MUTABLE_COMP, CD_String), true);
                            code.iload(startXSlot);
                            code.bipush(84);
                            code.iadd();
                            code.iload(btnYSlot);
                            code.bipush(76);
                            code.bipush(16);
                            code.iload(2);
                            code.iload(3);
                            code.iconst_0();
                            code.fconst_1();
                            code.invokestatic(mim.cdCardHelper, mim.cardDrawButtonMethod, drawBtnDesc);
                            code.pop();

                            code.aload(1);
                            code.ldc("Back (Esc)");
                            code.invokestatic(CD_COMPONENT, "literal",
                                    MethodTypeDesc.of(CD_MUTABLE_COMP, CD_String), true);
                            code.iload(startXSlot);
                            code.sipush(168);
                            code.iadd();
                            code.iload(btnYSlot);
                            code.bipush(76);
                            code.bipush(16);
                            code.iload(2);
                            code.iload(3);
                            code.iconst_0();
                            code.fconst_1();
                            code.invokestatic(mim.cdCardHelper, mim.cardDrawButtonMethod, drawBtnDesc);
                            code.pop();

                            code.return_();
                            code.labelBinding(normalMenu);
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            if ("mouseClicked".equals(name)
                    && "(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z".equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emitted = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emitted) {
                            emitted = true;
                            Label cont = code.newLabel();
                            int actSlot = code.allocateLocal(TypeKind.INT);
                            code.invokestatic(CD_MENU_INSPECT, "isInspectOpen", MethodTypeDesc.of(CD_boolean));
                            code.ifeq(cont);

                            code.aload(1);
                            code.invokevirtual(CD_MOUSE_EVENT, "button", MethodTypeDesc.of(CD_int));
                            code.aload(1);
                            code.invokevirtual(CD_MOUSE_EVENT, "x", MethodTypeDesc.of(CD_double));
                            code.aload(1);
                            code.invokevirtual(CD_MOUSE_EVENT, "y", MethodTypeDesc.of(CD_double));
                            code.aload(0);
                            code.getfield(mim.cdMenuScreen, "width", CD_int);
                            code.aload(0);
                            code.getfield(mim.cdMenuScreen, "height", CD_int);
                            code.iload(2);
                            code.invokestatic(CD_MENU_INSPECT, "onInspectMouseClicked",
                                    MethodTypeDesc.of(CD_int, CD_int, CD_double, CD_double, CD_int, CD_int, CD_boolean));
                            code.istore(actSlot);

                            if (mim.cdSoundHelper != null && mim.soundClickMethod != null) {
                                Label checkBack = code.newLabel();
                                Label doClickSnd = code.newLabel();
                                code.iload(actSlot);
                                code.iconst_1();
                                code.if_icmpeq(doClickSnd);
                                code.iload(actSlot);
                                code.iconst_2();
                                code.if_icmpne(checkBack);
                                code.labelBinding(doClickSnd);
                                code.invokestatic(mim.cdSoundHelper, mim.soundClickMethod, MethodTypeDesc.of(CD_void));
                                code.labelBinding(checkBack);
                            }
                            if (mim.cdSoundHelper != null && mim.soundBackMethod != null) {
                                Label sndDone = code.newLabel();
                                code.iload(actSlot);
                                code.iconst_3();
                                code.if_icmpne(sndDone);
                                code.invokestatic(mim.cdSoundHelper, mim.soundBackMethod, MethodTypeDesc.of(CD_void));
                                code.labelBinding(sndDone);
                            }

                            Label skipAutoCloseClick = code.newLabel();
                            code.iload(actSlot);
                            code.iconst_3();
                            code.if_icmpne(skipAutoCloseClick);
                            emitCloseMenuIfStandalonePreviewExit(code, mim);
                            code.labelBinding(skipAutoCloseClick);

                            code.iconst_1();
                            code.ireturn();
                            code.labelBinding(cont);
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            if ("mouseDragged".equals(name)
                    && "(Lnet/minecraft/client/input/MouseButtonEvent;DD)Z".equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emitted = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emitted) {
                            emitted = true;
                            Label cont = code.newLabel();
                            code.invokestatic(CD_MENU_INSPECT, "isInspectOpen", MethodTypeDesc.of(CD_boolean));
                            code.ifeq(cont);
                            code.iconst_1();
                            code.ireturn();
                            code.labelBinding(cont);
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            if ("mouseReleased".equals(name)
                    && "(Lnet/minecraft/client/input/MouseButtonEvent;)Z".equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emitted = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emitted) {
                            emitted = true;
                            Label cont = code.newLabel();
                            code.invokestatic(CD_MENU_INSPECT, "isInspectOpen", MethodTypeDesc.of(CD_boolean));
                            code.ifeq(cont);
                            code.aload(1);
                            code.invokevirtual(CD_MOUSE_EVENT, "button", MethodTypeDesc.of(CD_int));
                            code.invokestatic(CD_MENU_INSPECT, "onMouseReleased", MethodTypeDesc.of(CD_void, CD_int));
                            code.iconst_1();
                            code.ireturn();
                            code.labelBinding(cont);
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            if ("mouseScrolled".equals(name) && "(DDDD)Z".equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emitted = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emitted) {
                            emitted = true;
                            Label cont = code.newLabel();
                            code.invokestatic(CD_MENU_INSPECT, "isInspectOpen", MethodTypeDesc.of(CD_boolean));
                            code.ifeq(cont);
                            code.dload(7);
                            code.invokestatic(CD_MENU_INSPECT, "onMouseScrolled", MethodTypeDesc.of(CD_void, CD_double));
                            code.iconst_1();
                            code.ireturn();
                            code.labelBinding(cont);
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            if ("keyPressed".equals(name)
                    && "(Lnet/minecraft/client/input/KeyEvent;)Z".equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emitted = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emitted) {
                            emitted = true;
                            Label cont = code.newLabel();
                            code.invokestatic(CD_MENU_INSPECT, "isInspectOpen", MethodTypeDesc.of(CD_boolean));
                            code.ifeq(cont);

                            code.aload(1);
                            code.invokevirtual(CD_KEY_EVENT, "key", MethodTypeDesc.of(CD_int));
                            code.aload(1);
                            code.invokevirtual(CD_KEY_EVENT, "isEscape", MethodTypeDesc.of(CD_boolean));
                            code.invokestatic(CD_MENU_INSPECT, "onInspectKeyPressed",
                                    MethodTypeDesc.of(CD_boolean, CD_int, CD_boolean));
                            Label noBackKey = code.newLabel();
                            code.ifeq(noBackKey);
                            if (mim.cdSoundHelper != null && mim.soundBackMethod != null) {
                                code.invokestatic(mim.cdSoundHelper, mim.soundBackMethod, MethodTypeDesc.of(CD_void));
                            }
                            emitCloseMenuIfStandalonePreviewExit(code, mim);
                            code.labelBinding(noBackKey);
                            code.iconst_1();
                            code.ireturn();
                            code.labelBinding(cont);
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            if (("onClose".equals(name) || "removed".equals(name)) && "()V".equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emitted = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emitted) {
                            emitted = true;
                            code.invokestatic(CD_MENU_INSPECT, "closeInspect", MethodTypeDesc.of(CD_void));
                            emitRestoreCameraIfPending(code);
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            cb.with(ce);
        });
    }

    public static byte[] transformItemsPanel(byte[] bytes, ClassFile cf, Mapper.MenuInspectMappings mim) {
        ClassModel cm = cf.parse(bytes);
        return cf.transformClass(cm, (cb, ce) -> {
            if (!(ce instanceof MethodModel mm)) {
                cb.with(ce);
                return;
            }
            String name = mm.methodName().stringValue();
            String desc = mm.methodTypeSymbol().descriptorString();
            int flags = mm.flags().flagsMask();
            boolean isPublic = (flags & ClassFile.ACC_PUBLIC) != 0;

            // Render "Inspect" button directly above "Give" (or above "Discard" / bottom action)
            if (isPublic
                    && mim.itemsCardRenderMethod.equals(name)
                    && "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIIIF)V".equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private int cardDrawCount = 0;
                    private int quickSlotSeq = 0;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (e instanceof InvokeInstruction inv
                                && inv.opcode() == Opcode.INVOKESTATIC
                                && inv.owner().asSymbol().equals(mim.cdCardHelper)
                                && mim.cardDrawItemCardMethod.equals(inv.name().stringValue())
                                && "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/item/ItemStack;IIIIFI)I"
                                        .equals(inv.typeSymbol().descriptorString())) {
                            cardDrawCount++;
                            if (cardDrawCount >= 2) {
                                // Reserve +20px bottom padding when Inventory 3D Inspect is enabled
                                Label skipPad = code.newLabel();
                                emitIfMenuInspectDisabledJump(code, skipPad);
                                code.bipush(20);
                                code.iadd();
                                code.labelBinding(skipPad);
                            }
                            code.with(e);

                            if (cardDrawCount >= 2) {
                                Label skipInspectBtn = code.newLabel();
                                emitIfMenuInspectDisabledJump(code, skipInspectBtn);
                                MethodTypeDesc drawBtnDesc = MethodTypeDesc.of(
                                        CD_boolean, CD_GUI, CD_COMPONENT,
                                        CD_int, CD_int, CD_int, CD_int, CD_int, CD_int, CD_boolean, CD_float);
                                int yInspectSlot = code.allocateLocal(TypeKind.INT);

                                if (cardDrawCount == 2) {
                                    // Vanity item card: 1 bottom button at y + h - 22 -> Inspect at y + h - 42
                                    code.iload(3);
                                    code.iload(5);
                                    code.iadd();
                                    code.bipush(42);
                                    code.isub();
                                    code.istore(yInspectSlot);
                                } else if (cardDrawCount == 3) {
                                    // Crystal item card: status label at y + h - 40 -> Inspect at y + h - 56
                                    code.iload(3);
                                    code.iload(5);
                                    code.iadd();
                                    code.bipush(56);
                                    code.isub();
                                    code.istore(yInspectSlot);
                                } else {
                                    // Main weapon / item card: yInspect = (y + h - 22) - discardGiveHeight(stack) - 20
                                    int entrySlot = code.allocateLocal(TypeKind.REFERENCE);
                                    int discardHSlot = code.allocateLocal(TypeKind.INT);
                                    Label gotDiscardH = code.newLabel();

                                    code.iconst_0();
                                    code.istore(discardHSlot);
                                    code.aload(0);
                                    code.getfield(mim.cdItemsPanel, mim.itemsListField, mim.cdItemsList);
                                    code.invokevirtual(mim.cdItemsList, mim.itemsListSelectedMethod,
                                            MethodTypeDesc.of(CD_Object));
                                    code.checkcast(mim.cdItemEntry);
                                    code.astore(entrySlot);
                                    code.aload(entrySlot);
                                    code.ifnull(gotDiscardH);
                                    code.aload(entrySlot);
                                    code.invokevirtual(mim.cdItemEntry, "stack", MethodTypeDesc.of(CD_ITEM_STACK));
                                    code.invokestatic(mim.cdItemsPanel, mim.itemsDiscardHeightMethod,
                                            MethodTypeDesc.of(CD_int, CD_ITEM_STACK));
                                    code.istore(discardHSlot);
                                    code.labelBinding(gotDiscardH);

                                    code.iload(3);
                                    code.iload(5);
                                    code.iadd();
                                    code.bipush(22);
                                    code.isub();
                                    code.iload(discardHSlot);
                                    code.isub();
                                    code.bipush(20);
                                    code.isub();
                                    code.istore(yInspectSlot);
                                }

                                code.aload(1);
                                code.ldc("Inspect");
                                code.invokestatic(CD_COMPONENT, "literal",
                                        MethodTypeDesc.of(CD_MUTABLE_COMP, CD_String), true);
                                code.iload(2);
                                code.bipush(8);
                                code.iadd();
                                code.iload(yInspectSlot);
                                code.iload(4);
                                code.bipush(16);
                                code.isub();
                                code.bipush(14);
                                code.iload(6);
                                code.iload(7);
                                code.iconst_0();
                                code.fload(8);
                                code.invokestatic(mim.cdCardHelper, mim.cardDrawButtonMethod, drawBtnDesc);
                                code.pop();
                                code.labelBinding(skipInspectBtn);
                            }
                            return;
                        }

                        code.with(e);
                        quickSlotSeq = advanceQuickSlotSubPattern(quickSlotSeq, e);
                        if (quickSlotSeq == 4) {
                            quickSlotSeq = 0;
                            Label skipQuickShift = code.newLabel();
                            emitIfMenuInspectDisabledJump(code, skipQuickShift);
                            code.bipush(20);
                            code.isub();
                            code.labelBinding(skipQuickShift);
                        }
                    }
                })));
                return;
            }

            // Handle clicks on "Inspect" button
            if (isPublic
                    && mim.itemsCardClickMethod.equals(name)
                    && "(DDI)Z".equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emittedEntry = false;
                    private int quickSlotSeq = 0;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emittedEntry) {
                            emittedEntry = true;
                            Label pass = code.newLabel();
                            int entrySlot = code.allocateLocal(TypeKind.REFERENCE);
                            int stackSlot = code.allocateLocal(TypeKind.REFERENCE);
                            int parentSlot = code.allocateLocal(TypeKind.REFERENCE);
                            int boundsSlot = code.allocateLocal(TypeKind.REFERENCE);
                            int yBottomSlot = code.allocateLocal(TypeKind.INT);
                            int yInspectSlot = code.allocateLocal(TypeKind.INT);

                            emitIfMenuInspectDisabledJump(code, pass);
                            code.iload(5);
                            code.ifne(pass);

                            if (mim.itemsSubModeField1 != null) {
                                code.aload(0);
                                code.getfield(mim.cdItemsPanel, mim.itemsSubModeField1, CD_boolean);
                                code.ifne(pass);
                            }
                            if (mim.itemsSubModeField2 != null) {
                                code.aload(0);
                                code.getfield(mim.cdItemsPanel, mim.itemsSubModeField2, CD_boolean);
                                code.ifne(pass);
                            }

                            code.aload(0);
                            code.getfield(mim.cdItemsPanel, mim.itemsListField, mim.cdItemsList);
                            code.invokevirtual(mim.cdItemsList, mim.itemsListSelectedMethod, MethodTypeDesc.of(CD_Object));
                            code.checkcast(mim.cdItemEntry);
                            code.astore(entrySlot);
                            code.aload(entrySlot);
                            code.ifnull(pass);

                            code.aload(entrySlot);
                            code.invokevirtual(mim.cdItemEntry, "stack", MethodTypeDesc.of(CD_ITEM_STACK));
                            code.astore(stackSlot);
                            code.aload(stackSlot);
                            code.ifnull(pass);

                            if (mim.cdLockedHelper != null && mim.lockedCheckMethod != null) {
                                code.aload(stackSlot);
                                code.invokestatic(mim.cdLockedHelper, mim.lockedCheckMethod,
                                        MethodTypeDesc.of(CD_boolean, CD_ITEM_STACK));
                                code.ifne(pass);
                            }

                            code.aload(0);
                            code.getfield(mim.cdPanelParentOwner, mim.panelParentScreenField, mim.cdMenuScreen);
                            code.astore(parentSlot);
                            code.aload(parentSlot);
                            code.ifnull(pass);

                            code.aload(parentSlot);
                            code.invokevirtual(mim.cdMenuScreen, mim.menuLeftBoundsMethod,
                                    MethodTypeDesc.of(CD_int.arrayType()));
                            code.astore(boundsSlot);
                            code.aload(boundsSlot);
                            code.ifnull(pass);

                            code.aload(boundsSlot);
                            code.iconst_1();
                            code.iaload();
                            code.aload(boundsSlot);
                            code.iconst_3();
                            code.iaload();
                            code.iadd();
                            code.bipush(22);
                            code.isub();
                            code.istore(yBottomSlot);

                            Label checkCrystal = code.newLabel();
                            Label checkMain = code.newLabel();
                            Label yReady = code.newLabel();

                            if (mim.cdVanityHelper != null && mim.vanityCheckMethod != null) {
                                code.aload(stackSlot);
                                code.invokestatic(mim.cdVanityHelper, mim.vanityCheckMethod,
                                        MethodTypeDesc.of(CD_boolean, CD_ITEM_STACK));
                                code.ifeq(checkCrystal);
                                code.iload(yBottomSlot);
                                code.bipush(20);
                                code.isub();
                                code.istore(yInspectSlot);
                                code.goto_(yReady);
                            }

                            code.labelBinding(checkCrystal);
                            if (mim.cdCrystalHelper != null && mim.crystalCheckMethod != null) {
                                code.aload(stackSlot);
                                code.invokestatic(mim.cdCrystalHelper, mim.crystalCheckMethod,
                                        MethodTypeDesc.of(CD_boolean, CD_ITEM_STACK));
                                code.ifeq(checkMain);
                                code.iload(yBottomSlot);
                                code.bipush(34);
                                code.isub();
                                code.istore(yInspectSlot);
                                code.goto_(yReady);
                            }

                            code.labelBinding(checkMain);
                            code.iload(yBottomSlot);
                            code.aload(stackSlot);
                            code.invokestatic(mim.cdItemsPanel, mim.itemsDiscardHeightMethod,
                                    MethodTypeDesc.of(CD_int, CD_ITEM_STACK));
                            code.isub();
                            code.bipush(20);
                            code.isub();
                            code.istore(yInspectSlot);

                            code.labelBinding(yReady);
                            code.aload(boundsSlot);
                            code.iconst_0();
                            code.iaload();
                            code.bipush(8);
                            code.iadd();
                            code.iload(yInspectSlot);
                            code.aload(boundsSlot);
                            code.iconst_2();
                            code.iaload();
                            code.bipush(16);
                            code.isub();
                            code.bipush(14);
                            code.dload(1);
                            code.dload(3);
                            code.invokestatic(mim.cdCardHelper, mim.cardHitTestMethod,
                                    MethodTypeDesc.of(CD_boolean, CD_int, CD_int, CD_int, CD_int, CD_double, CD_double));
                            code.ifeq(pass);

                            code.aload(stackSlot);
                            code.aload(stackSlot);
                            code.invokevirtual(CD_ITEM_STACK, "getHoverName", MethodTypeDesc.of(CD_COMPONENT));
                            code.invokeinterface(CD_COMPONENT, "getString", MethodTypeDesc.of(CD_String));
                            code.invokestatic(CD_MENU_INSPECT, "openInspect",
                                    MethodTypeDesc.of(CD_void, CD_Object, CD_String));

                            if (mim.cdSoundHelper != null && mim.soundClickMethod != null) {
                                code.invokestatic(mim.cdSoundHelper, mim.soundClickMethod, MethodTypeDesc.of(CD_void));
                            }
                            code.iconst_1();
                            code.ireturn();

                            code.labelBinding(pass);
                        }

                        code.with(e);
                        quickSlotSeq = advanceQuickSlotSubPattern(quickSlotSeq, e);
                        if (quickSlotSeq == 4) {
                            quickSlotSeq = 0;
                            Label skipClickShift = code.newLabel();
                            emitIfMenuInspectDisabledJump(code, skipClickShift);
                            code.bipush(20);
                            code.isub();
                            code.labelBinding(skipClickShift);
                        }
                    }
                })));
                return;
            }

            cb.with(ce);
        });
    }

    private static void emitIfPropDisabledJump(CodeBuilder code, String propName, Label targetIfDisabled) {
        code.ldc("false");
        code.ldc("sao.qol.active");
        code.invokestatic(ClassDesc.of("java.lang.System"), "getProperty",
                MethodTypeDesc.of(CD_String, CD_String));
        code.invokevirtual(CD_String, "equals", MethodTypeDesc.of(CD_boolean, CD_Object));
        code.ifne(targetIfDisabled);

        code.ldc("false");
        code.ldc(propName);
        code.invokestatic(ClassDesc.of("java.lang.System"), "getProperty",
                MethodTypeDesc.of(CD_String, CD_String));
        code.invokevirtual(CD_String, "equals", MethodTypeDesc.of(CD_boolean, CD_Object));
        code.ifne(targetIfDisabled);
    }

    private static void emitIfMenuInspectDisabledJump(CodeBuilder code, Label targetIfDisabled) {
        emitIfPropDisabledJump(code, "sao.qol.menuInspect", targetIfDisabled);
    }

    private static void emitCloseMenuIfStandalonePreviewExit(CodeBuilder code, Mapper.MenuInspectMappings mim) {
        Label keepMenu = code.newLabel();
        code.ldc("true");
        code.ldc("sao.qol.weaponPreviewPendingCloseScreen");
        code.invokestatic(ClassDesc.of("java.lang.System"), "clearProperty",
                MethodTypeDesc.of(CD_String, CD_String));
        code.invokevirtual(CD_String, "equals", MethodTypeDesc.of(CD_boolean, CD_Object));
        code.ifeq(keepMenu);
        code.invokestatic(CD_MC, "getInstance", MethodTypeDesc.of(CD_MC));
        code.getfield(CD_MC, "gui", CD_MC_GUI);
        code.aconst_null();
        code.invokevirtual(CD_MC_GUI, "setScreen", MethodTypeDesc.of(CD_void, CD_MC_SCREEN));
        code.labelBinding(keepMenu);
    }

    private void showPreviewWeaponInGame(Instrumentation inst) {
        if ("false".equals(System.getProperty("sao.qol.active"))) {
            return;
        }
        Mapper.Mappings m = this.mappings;
        if (m == null || m.blacksmith == null || m.menuInspect == null) {
            return;
        }
        Path previewFile = Path.of(System.getProperty("java.io.tmpdir"), "Misc-weapon-preview.json");
        if (!Files.isRegularFile(previewFile)) {
            return;
        }
        final String json;
        try {
            json = Files.readString(previewFile, StandardCharsets.UTF_8);
        } catch (Throwable ex) {
            logTransformError("Failed reading Misc-weapon-preview.json", ex);
            return;
        }
        if (json == null || json.isBlank()) {
            return;
        }

        Class<?> mcClass = null;
        Class<?> saoAnchor = null;
        for (Class<?> cls : inst.getAllLoadedClasses()) {
            String n = cls.getName();
            if ("net.minecraft.client.Minecraft".equals(n)) {
                mcClass = cls;
            } else if ("com.cxrpss.saomod.SaoMod".equals(n) || "com.cxrpss.saomod.SaoModClient".equals(n)) {
                saoAnchor = cls;
            } else if (saoAnchor == null && n.startsWith("com.cxrpss.saomod.")) {
                saoAnchor = cls;
            }
        }
        if (mcClass == null || saoAnchor == null) {
            return;
        }

        final Class<?> fMcClass = mcClass;
        final ClassLoader saoLoader = saoAnchor.getClassLoader();
        final Mapper.BlacksmithMappings bm = m.blacksmith;
        final Mapper.MenuInspectMappings mim = m.menuInspect;

        try {
            Object mcInstance = fMcClass.getMethod("getInstance").invoke(null);
            if (mcInstance == null) {
                return;
            }
            Runnable task = () -> {
                if ("false".equals(System.getProperty("sao.qol.active"))) {
                    return;
                }
                try {
                    Object level = fMcClass.getField("level").get(mcInstance);
                    Object player = fMcClass.getField("player").get(mcInstance);
                    if (level == null || player == null) {
                        System.out.println("[SAO-QoL-Tool] Join a world first to preview a 3D weapon in-game.");
                        return;
                    }
                    String[] titleOut = { "Weapon Preview" };
                    Object stack = WeaponPreviewBuilder.buildForgedWeaponStack(
                            json, bm, saoLoader, fMcClass.getClassLoader(), titleOut);
                    if (stack == null) {
                        return;
                    }

                    Class<?> menuScrCls = Class.forName(
                            mim.menuScreenInternal.replace('/', '.'), true, saoLoader);
                    Object guiObj = fMcClass.getField("gui").get(mcInstance);
                    Object curScreen = (guiObj != null)
                            ? guiObj.getClass().getMethod("screen").invoke(guiObj)
                            : null;
                    if (!menuScrCls.isInstance(curScreen)) {
                        Object newMenuScr = menuScrCls.getDeclaredConstructor().newInstance();
                        Class<?> screenBaseCls = Class.forName(
                                "net.minecraft.client.gui.screens.Screen", false, fMcClass.getClassLoader());
                        if (guiObj != null) {
                            guiObj.getClass().getMethod("setScreen", screenBaseCls).invoke(guiObj, newMenuScr);
                        }
                        System.setProperty("sao.qol.weaponPreview", "true");
                        System.setProperty("sao.qol.weaponPreviewCloseScreen", "true");
                    } else {
                        System.setProperty("sao.qol.weaponPreview", "true");
                        System.clearProperty("sao.qol.weaponPreviewCloseScreen");
                    }
                    MenuInspectHook.openInspect(stack, titleOut[0]);

                    try {
                        Object win = fMcClass.getMethod("getWindow").invoke(mcInstance);
                        if (win != null) {
                            long handle = (Long) win.getClass().getMethod("handle").invoke(win);
                            if (handle != 0L) {
                                Class<?> glfwCls = Class.forName(
                                        "org.lwjgl.glfw.GLFW", false, fMcClass.getClassLoader());
                                glfwCls.getMethod("glfwFocusWindow", long.class).invoke(null, handle);
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                } catch (Throwable ex) {
                    logTransformError("Show Weapon In-Game failed", ex);
                }
            };
            fMcClass.getMethod("execute", Runnable.class).invoke(mcInstance, task);
        } catch (Throwable ex) {
            logTransformError("Failed scheduling Show Weapon In-Game", ex);
        }
    }

    private static final class WeaponPreviewBuilder {
        private static final java.util.regex.Pattern P_TMPL = java.util.regex.Pattern.compile("\"template\"\\s*:\\s*\"([^\"]+)\"");
        private static final java.util.regex.Pattern P_NAME = java.util.regex.Pattern.compile("\"name\"\\s*:\\s*\"([^\"]+)\"");
        private static final java.util.regex.Pattern P_CNAME = java.util.regex.Pattern.compile("\"weaponCustomName\"\\s*:\\s*\"([^\"]+)\"");
        private static final java.util.regex.Pattern P_VER = java.util.regex.Pattern.compile("\"version\"\\s*:\\s*(\\d+)");
        private static final java.util.regex.Pattern P_SHADE_SGN = java.util.regex.Pattern.compile("\"shadeSigned\"\\s*:\\s*(true|false)");
        private static final java.util.regex.Pattern P_CORE = java.util.regex.Pattern.compile("\"core\"\\s*:\\s*\"([^\"]+)\"");
        private static final java.util.regex.Pattern P_EDGE = java.util.regex.Pattern.compile("\"edge\"\\s*:\\s*\"([^\"]+)\"");
        private static final java.util.regex.Pattern P_INLAY = java.util.regex.Pattern.compile("\"inlay\"\\s*:\\s*\"([^\"]+)\"");
        private static final java.util.regex.Pattern P_PATTERN = java.util.regex.Pattern.compile("\"pattern\"\\s*:\\s*\"([^\"]+)\"");
        private static final java.util.regex.Pattern P_GUARD = java.util.regex.Pattern.compile("\"guard\"\\s*:\\s*\"([^\"]+)\"");
        private static final java.util.regex.Pattern P_GUARD_FIN = java.util.regex.Pattern.compile("\"guardFinish\"\\s*:\\s*\"([^\"]+)\"");
        private static final java.util.regex.Pattern P_GRIP = java.util.regex.Pattern.compile("\"grip\"\\s*:\\s*\"([^\"]+)\"");
        private static final java.util.regex.Pattern P_GRIP_FIN = java.util.regex.Pattern.compile("\"gripFinish\"\\s*:\\s*\"([^\"]+)\"");
        private static final java.util.regex.Pattern P_POMMEL = java.util.regex.Pattern.compile("\"pommel\"\\s*:\\s*\"([^\"]+)\"");
        private static final java.util.regex.Pattern P_POMMEL_FIN = java.util.regex.Pattern.compile("\"pommelFinish\"\\s*:\\s*\"([^\"]+)\"");

        private static final java.util.regex.Pattern P_MARK_ENTRY = java.util.regex.Pattern.compile(
                "\"(-?\\d+)\\s*,\\s*(-?\\d+)\"\\s*:\\s*\\{([^}]*)\\}");
        private static final java.util.regex.Pattern P_MARK_OBJ = java.util.regex.Pattern.compile("\\{([^}]*)\\}");
        private static final java.util.regex.Pattern P_MR = java.util.regex.Pattern.compile("\"r\"\\s*:\\s*(-?\\d+)");
        private static final java.util.regex.Pattern P_MDR = java.util.regex.Pattern.compile("\"dr\"\\s*:\\s*(-?\\d+)");
        private static final java.util.regex.Pattern P_MTOOL = java.util.regex.Pattern.compile("\"(?:tool|mark)\"\\s*:\\s*\"([^\"]+)\"");
        private static final java.util.regex.Pattern P_MID = java.util.regex.Pattern.compile("\"(?:id|inlay)\"\\s*:\\s*\"([^\"]*)\"");
        private static final java.util.regex.Pattern P_MSTYLE = java.util.regex.Pattern.compile("\"(?:style|wireStyle)\"\\s*:\\s*\"([^\"]*)\"");
        private static final java.util.regex.Pattern P_MTEMPER = java.util.regex.Pattern.compile("\"temper\"\\s*:\\s*(-?\\d+)");
        private static final java.util.regex.Pattern P_MSHADE = java.util.regex.Pattern.compile("\"shade\"\\s*:\\s*(-?\\d+)");
        private static final java.util.regex.Pattern P_MWELDED = java.util.regex.Pattern.compile("\"welded\"\\s*:\\s*(true|false)");

        private static final String[] INLAY_ENUM_IDS = {
            "NONE",
            "GOLD_WIRE", "COPPER_WIRE", "STEEL_WIRE", "ELVEN_WIRE", "EMBERITE_WIRE",
            "PYROSTEEL_WIRE", "HEARTFLAME_WIRE", "UMBRITE_WIRE", "LUNARITE_WIRE",
            "VERDANITE_WIRE", "CINNABRITE_WIRE", "CAELIUM_WIRE", "ORICHALCUM_WIRE",
            "ASTRALITE_WIRE",
            "GLOWMOSS", "EMBER", "FROST", "AMETHYST", "SPIRELIGHT", "LUMEN",
            "STORMLIGHT", "PRISMATIC", "SUNSIGIL", "RIMELIGHT", "MAGMA", "PEARL",
            "OATHFLAME", "HELLCINDER", "VENOMGLOW", "RAINSTONE", "WHITECOIL",
            "WRAITHSILVER_WIRE", "ECTOPLASM", "COBALTIN_WIRE"
        };

        private static final Map<String, Integer> INLAY_ORD_MAP = new java.util.HashMap<>();
        static {
            for (int i = 0; i < INLAY_ENUM_IDS.length; i++) {
                INLAY_ORD_MAP.put(INLAY_ENUM_IDS[i], i);
            }
        }

        @SuppressWarnings({ "unchecked", "rawtypes" })
        static Object buildForgedWeaponStack(
                String json,
                Mapper.BlacksmithMappings bm,
                ClassLoader saoLoader,
                ClassLoader mcLoader,
                String[] titleOut) throws Exception {
            String rawTmpl = match(P_TMPL, json, "").trim().toLowerCase();
            if (rawTmpl.isEmpty()
                    || bm.cdBladeComponent == null
                    || bm.cdTemplate == null
                    || bm.templateRegistryInternal == null
                    || bm.weaponItemsOwner == null
                    || bm.weaponItemsMapField == null
                    || bm.bladeDataCompOwner == null
                    || bm.bladeDataCompField == null) {
                return null;
            }

            String canonicalTmpl = normalizeTemplateId(rawTmpl);
            String title = match(P_CNAME, json, match(P_NAME, json, "Forged Weapon")).trim();
            if (title.isEmpty()) {
                title = "Forged Weapon";
            }
            titleOut[0] = title;

            int version = parseInt(match(P_VER, json, "1"), 1);
            boolean shadeSigned = version >= 2 || "true".equalsIgnoreCase(match(P_SHADE_SGN, json, "false"));

            String coreId = match(P_CORE, json, "IRON").trim().toUpperCase();
            String edgeId = match(P_EDGE, json, coreId).trim().toUpperCase();
            String inlayId = match(P_INLAY, json, coreId).trim().toUpperCase();
            String patternId = match(P_PATTERN, json, "NONE").trim().toUpperCase();

            Class<?> tmplCls = Class.forName(classDescToDot(bm.cdTemplate), true, saoLoader);
            Class<?> tmplRegCls = Class.forName(bm.templateRegistryInternal.replace('/', '.'), true, saoLoader);
            Object templateObj = null;
            Object firstTemplate = null;
            for (java.lang.reflect.Field f : tmplRegCls.getFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers()) && tmplCls.isAssignableFrom(f.getType())) {
                    Object cand = f.get(null);
                    if (cand == null) continue;
                    if (firstTemplate == null) firstTemplate = cand;
                    String candId = String.valueOf(tmplCls.getMethod("id").invoke(cand));
                    String candType = String.valueOf(tmplCls.getMethod("weaponType").invoke(cand));
                    if (canonicalTmpl.equalsIgnoreCase(candId)
                            || rawTmpl.equalsIgnoreCase(candId)
                            || rawTmpl.equalsIgnoreCase(candType)) {
                        templateObj = cand;
                        break;
                    }
                }
            }
            if (templateObj == null) {
                templateObj = firstTemplate;
            }
            if (templateObj == null) {
                return null;
            }

            String templateId = (String) tmplCls.getMethod("id").invoke(templateObj);
            String weaponType = (String) tmplCls.getMethod("weaponType").invoke(templateObj);
            List<?> guide = (List<?>) tmplCls.getMethod("guide").invoke(templateObj);
            Object defFit = tmplCls.getMethod("fittings").invoke(templateObj);

            Class<?> weaponItemsCls = Class.forName(bm.weaponItemsOwner.replace('/', '.'), true, saoLoader);
            java.lang.reflect.Field mapField = weaponItemsCls.getDeclaredField(bm.weaponItemsMapField);
            mapField.setAccessible(true);
            Map<?, ?> weaponMap = (Map<?, ?>) mapField.get(null);
            Object deferredItem = weaponMap.get(weaponType);
            if (!(deferredItem instanceof java.util.function.Supplier<?> itemSup)) {
                return null;
            }
            Object item = itemSup.get();
            if (item == null) {
                return null;
            }

            Class<?> itemStackCls = Class.forName("net.minecraft.world.item.ItemStack", false, mcLoader);
            Class<?> itemLikeCls = Class.forName("net.minecraft.world.level.ItemLike", false, mcLoader);
            Object stack = itemStackCls.getConstructor(itemLikeCls).newInstance(item);

            Class<?> bladeCompCls = Class.forName(classDescToDot(bm.cdBladeComponent), true, saoLoader);
            java.lang.reflect.Constructor<?> ctor8 = null;
            for (java.lang.reflect.Constructor<?> c : bladeCompCls.getConstructors()) {
                if (c.getParameterCount() == 8) {
                    ctor8 = c;
                    break;
                }
            }
            if (ctor8 == null) {
                return null;
            }

            Class<?>[] pTypes = ctor8.getParameterTypes();
            Class<?> layersCls = pTypes[3];
            Class<?> fittingsCls = pTypes[4];
            Class<?> defectsCls = pTypes[5];
            Class<?> engravingCls = pTypes[6];
            Class<?> marksCls = pTypes[7];

            java.lang.reflect.Constructor<?> layersCtor = null;
            for (java.lang.reflect.Constructor<?> c : layersCls.getConstructors()) {
                if (c.getParameterCount() == 5 && c.getParameterTypes()[4].isEnum()) {
                    layersCtor = c;
                    break;
                }
            }
            if (layersCtor == null) {
                return null;
            }

            Class<? extends Enum> metalEnumCls = (Class<? extends Enum>) layersCtor.getParameterTypes()[0];
            Class<? extends Enum> patternEnumCls = (Class<? extends Enum>) layersCtor.getParameterTypes()[4];
            Object coreMetal = resolveEnum(metalEnumCls, coreId, "IRON");
            Object edgeMetal = resolveEnum(metalEnumCls, edgeId, coreId);
            Object inlayMetal = resolveEnum(metalEnumCls, inlayId, coreId);
            Object patternEnum = resolveEnum(patternEnumCls, patternId, "NONE");
            int inlayWidth = !inlayMetal.equals(coreMetal) ? 4 : 0;
            Object layersObj = layersCtor.newInstance(coreMetal, edgeMetal, inlayMetal, inlayWidth, patternEnum);

            String defGuard = (String) fittingsCls.getMethod("guard").invoke(defFit);
            String defGuardFin = (String) fittingsCls.getMethod("guardFinish").invoke(defFit);
            String defGrip = (String) fittingsCls.getMethod("grip").invoke(defFit);
            String defGripFin = (String) fittingsCls.getMethod("gripFinish").invoke(defFit);
            String defPommel = (String) fittingsCls.getMethod("pommel").invoke(defFit);
            String defPommelFin = (String) fittingsCls.getMethod("pommelFinish").invoke(defFit);

            String guard = nonEmptyLower(match(P_GUARD, json, ""), defGuard);
            String guardFin = nonEmptyLower(match(P_GUARD_FIN, json, ""), coreId.toLowerCase().isEmpty() ? defGuardFin : defGuardFin);
            if (!match(P_GUARD_FIN, json, "").isBlank()) {
                guardFin = match(P_GUARD_FIN, json, "").trim().toLowerCase();
            } else if (!coreId.isEmpty()) {
                guardFin = coreId.toLowerCase();
            }
            String grip = nonEmptyLower(match(P_GRIP, json, ""), defGrip);
            String gripFin = nonEmptyLower(match(P_GRIP_FIN, json, ""), defGripFin);
            String pommel = nonEmptyLower(match(P_POMMEL, json, ""), defPommel);
            String pommelFin = nonEmptyLower(match(P_POMMEL_FIN, json, ""), guardFin);

            Object fittingsObj = fittingsCls
                    .getConstructor(String.class, String.class, String.class, String.class, String.class, String.class)
                    .newInstance(guard, guardFin, grip, gripFin, pommel, pommelFin);

            Object defectsObj = findStaticSelfSingleton(defectsCls);
            if (defectsObj == null) {
                defectsObj = defectsCls.getConstructor(List.class, int.class).newInstance(List.of(), 0);
            }
            Object engravingObj = findStaticSelfSingleton(engravingCls);
            Object emptyMarksObj = findStaticSelfSingleton(marksCls);

            int rows = 78;
            int cols = 35;
            boolean[][] filled2D = null;
            if (bm.cdGridBuilder != null && bm.gridBuildMethod != null && bm.cdBladeGrid != null && emptyMarksObj != null) {
                Object prelimComp = ctor8.newInstance(
                        1, templateId, guide, layersObj, fittingsObj, defectsObj, engravingObj, emptyMarksObj);
                Class<?> gridBuilderCls = Class.forName(classDescToDot(bm.cdGridBuilder), true, saoLoader);
                Class<?> bladeGridCls = Class.forName(classDescToDot(bm.cdBladeGrid), true, saoLoader);
                java.lang.reflect.Method gridBuildM = null;
                for (java.lang.reflect.Method gm : gridBuilderCls.getMethods()) {
                    if (bm.gridBuildMethod.equals(gm.getName())
                            && gm.getParameterCount() == 1
                            && gm.getParameterTypes()[0].equals(bladeCompCls)
                            && bladeGridCls.equals(gm.getReturnType())) {
                        gridBuildM = gm;
                        break;
                    }
                }
                Object bladeGrid = (gridBuildM != null) ? gridBuildM.invoke(null, prelimComp) : null;
                if (bladeGrid != null) {
                    rows = (Integer) bladeGridCls.getMethod("rows").invoke(bladeGrid);
                    cols = (Integer) bladeGridCls.getMethod("cols").invoke(bladeGrid);
                    filled2D = (boolean[][]) bladeGridCls.getMethod("filled").invoke(bladeGrid);
                }
            }

            int total = rows * cols;
            byte[] cells = new byte[total];
            byte[] shades = new byte[total];
            byte[] inlays = new byte[total];
            int midC = cols / 2;

            List<String[]> rawMarks = extractRawMarks(json);
            for (String[] itemMark : rawMarks) {
                int r = parseInt(itemMark[0], -1);
                int dr = parseInt(itemMark[1], -9999);
                int c = dr + midC;
                if (r < 0 || r >= rows || c < 0 || c >= cols) {
                    continue;
                }
                String body = itemMark[2];
                String tool = match(P_MTOOL, body, "").trim().toUpperCase();
                if (tool.isEmpty()) continue;
                if ("FILE".equals(tool)) tool = "CUT";

                String mId = match(P_MID, body, "").trim().toUpperCase();
                String mStyle = match(P_MSTYLE, body, "PLAIN").trim().toUpperCase();
                int mTemper = Math.max(0, Math.min(7, parseInt(match(P_MTEMPER, body, "0"), 0)));
                int mShade = parseInt(match(P_MSHADE, body, "0"), 0);
                boolean mWelded = "WELD".equals(tool)
                        || "true".equalsIgnoreCase(match(P_MWELDED, body, "false"));

                if ("NONE".equals(tool)) {
                    if (!mId.isEmpty() && !"NONE".equals(mId)) {
                        tool = mId.endsWith("_WIRE") ? "WIRE" : "GLOW";
                    } else if (mTemper > 0) {
                        tool = "TEMPER";
                    } else if (mShade != 0) {
                        tool = "SHADE";
                    } else if (mWelded) {
                        tool = "WELD";
                    } else {
                        continue;
                    }
                }
                if (!shadeSigned && mShade > 0 && ("SHADE".equals(tool) || mShade != 0)) {
                    if ("SHADE".equals(tool)) {
                        mShade = -mShade;
                    }
                }
                mShade = Math.max(-15, Math.min(15, mShade));

                int idx = r * cols + c;
                boolean inBase = (filled2D != null && r < filled2D.length && filled2D[r] != null && c < filled2D[r].length)
                        ? filled2D[r][c]
                        : true;
                if ("CUT".equals(tool)) {
                    if (!inBase || r < 4) continue;
                    cells[idx] = (byte) 7;
                    shades[idx] = 0;
                    inlays[idx] = 0;
                    continue;
                }
                boolean welded = !inBase;

                int markOrd = welded ? 8 : 0;
                int temperBits = mTemper > 0 ? Math.max(1, Math.min(7, mTemper)) : 0;

                switch (tool) {
                    case "FULLER":
                        markOrd = 1;
                        break;
                    case "ETCH":
                        markOrd = 5;
                        break;
                    case "POLISH":
                        markOrd = 6;
                        break;
                    case "HONE":
                        markOrd = welded ? 15 : 14;
                        break;
                    case "WELD":
                        if (inBase && temperBits == 0 && mShade == 0) continue;
                        break;
                    case "TEMPER":
                        temperBits = Math.max(1, Math.min(7, mTemper == 0 ? 5 : mTemper));
                        break;
                    case "SHADE":
                        break;
                    case "WIRE": {
                        String wireId = mId.isEmpty() ? "GOLD_WIRE" : mId;
                        int ord = INLAY_ORD_MAP.getOrDefault(wireId, 1);
                        int stOrd = "TWISTED".equals(mStyle) ? 1 : ("BEADED".equals(mStyle) ? 2 : ("BRAIDED".equals(mStyle) ? 3 : 0));
                        inlays[idx] = (byte) ((ord & 0x3F) | ((stOrd & 0x03) << 6));
                        break;
                    }
                    case "GLOW": {
                        String glowId = mId.isEmpty() ? "GLOWMOSS" : ("SPIRE".equals(mId) ? "SPIRELIGHT" : mId);
                        int ord = INLAY_ORD_MAP.getOrDefault(glowId, 15);
                        inlays[idx] = (byte) (ord & 0x3F);
                        break;
                    }
                    default:
                        break;
                }

                if (mShade != 0) {
                    shades[idx] = (byte) mShade;
                }
                cells[idx] = (byte) ((markOrd & 0x0F) | ((temperBits & 0x07) << 4) | (welded ? 0x80 : 0));
            }

            Object marksObj = marksCls
                    .getMethod("of", int.class, int.class, byte[].class, byte[].class, byte[].class)
                    .invoke(null, rows, cols, cells, shades, inlays);

            Object finalBladeComp = ctor8.newInstance(
                    1, templateId, guide, layersObj, fittingsObj, defectsObj, engravingObj, marksObj);

            Class<?> compOwnerCls = Class.forName(bm.bladeDataCompOwner.replace('/', '.'), true, saoLoader);
            java.lang.reflect.Field compSupField = compOwnerCls.getDeclaredField(bm.bladeDataCompField);
            compSupField.setAccessible(true);
            Object bladeDataCompType = ((java.util.function.Supplier<?>) compSupField.get(null)).get();

            Class<?> dataCompTypeCls = Class.forName(
                    "net.minecraft.core.component.DataComponentType", false, mcLoader);
            java.lang.reflect.Method stackSetMethod = itemStackCls.getMethod("set", dataCompTypeCls, Object.class);
            stackSetMethod.invoke(stack, bladeDataCompType, finalBladeComp);

            try {
                Class<?> dataCompsCls = Class.forName("net.minecraft.core.component.DataComponents", false, mcLoader);
                Object customNameType = dataCompsCls.getField("CUSTOM_NAME").get(null);
                Class<?> componentCls = Class.forName("net.minecraft.network.chat.Component", false, mcLoader);
                Object literalComp = componentCls.getMethod("literal", String.class).invoke(null, title);
                stackSetMethod.invoke(stack, customNameType, literalComp);
            } catch (Throwable ignored) {
            }

            return stack;
        }

        private static String normalizeTemplateId(String id) {
            return switch (id) {
                case "sword" -> "arming_blade";
                case "rapier" -> "needle_blade";
                case "dagger" -> "dirk_blade";
                case "katana" -> "curved_blade";
                case "greatsword" -> "great_blade";
                case "axe", "battle_axe" -> "bearded_head";
                case "spear" -> "leaf_head";
                default -> id;
            };
        }

        private static String classDescToDot(ClassDesc cd) {
            String d = cd.descriptorString();
            return d.substring(1, d.length() - 1).replace('/', '.');
        }

        @SuppressWarnings({ "unchecked", "rawtypes" })
        private static Object resolveEnum(Class<? extends Enum> enumCls, String name, String fallbackName) {
            if (name != null && !name.isEmpty()) {
                try {
                    return Enum.valueOf(enumCls, name);
                } catch (IllegalArgumentException ignored) {
                }
            }
            if (fallbackName != null && !fallbackName.isEmpty()) {
                try {
                    return Enum.valueOf(enumCls, fallbackName);
                } catch (IllegalArgumentException ignored) {
                }
            }
            Object[] vals = enumCls.getEnumConstants();
            return (vals != null && vals.length > 0) ? vals[0] : null;
        }

        private static Object findStaticSelfSingleton(Class<?> cls) {
            for (java.lang.reflect.Field f : cls.getFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers()) && cls.isAssignableFrom(f.getType())) {
                    try {
                        return f.get(null);
                    } catch (Throwable ignored) {
                    }
                }
            }
            return null;
        }

        private static String nonEmptyLower(String val, String fallback) {
            if (val != null && !val.isBlank()) {
                return val.trim().toLowerCase();
            }
            return fallback != null ? fallback : "";
        }

        private static String match(java.util.regex.Pattern p, String text, String fallback) {
            java.util.regex.Matcher m = p.matcher(text);
            return m.find() ? m.group(1) : fallback;
        }

        private static int parseInt(String s, int fallback) {
            try {
                return Integer.parseInt(s.trim());
            } catch (Exception e) {
                return fallback;
            }
        }

        private static List<String[]> extractRawMarks(String json) {
            List<String[]> out = new ArrayList<>();
            int objStart = findBlockStart(json, "\"rawMarks\"", '{');
            if (objStart < 0) {
                objStart = findBlockStart(json, "\"marks\"", '{');
            }
            if (objStart >= 0) {
                String block = extractBalanced(json, objStart, '{', '}');
                java.util.regex.Matcher me = P_MARK_ENTRY.matcher(block);
                while (me.find()) {
                    out.add(new String[] { me.group(1), me.group(2), me.group(3) });
                }
                return out;
            }
            int arrStart = findBlockStart(json, "\"marks\"", '[');
            if (arrStart >= 0) {
                String arrBlock = extractBalanced(json, arrStart, '[', ']');
                java.util.regex.Matcher ma = P_MARK_OBJ.matcher(arrBlock);
                while (ma.find()) {
                    String body = ma.group(1);
                    String rStr = match(P_MR, body, "");
                    String drStr = match(P_MDR, body, "");
                    if (!rStr.isEmpty() && !drStr.isEmpty()) {
                        out.add(new String[] { rStr, drStr, body });
                    }
                }
            }
            return out;
        }

        private static int findBlockStart(String json, String keyQuoted, char openCh) {
            int idx = json.indexOf(keyQuoted);
            if (idx < 0) return -1;
            int colon = json.indexOf(':', idx + keyQuoted.length());
            if (colon < 0) return -1;
            for (int i = colon + 1; i < json.length(); i++) {
                char ch = json.charAt(i);
                if (Character.isWhitespace(ch)) continue;
                return ch == openCh ? i : -1;
            }
            return -1;
        }

        private static String extractBalanced(String json, int openIdx, char openCh, char closeCh) {
            int depth = 0;
            boolean inStr = false;
            boolean esc = false;
            int len = json.length();
            for (int i = openIdx; i < len; i++) {
                char ch = json.charAt(i);
                if (esc) {
                    esc = false;
                } else if (ch == '\\' && inStr) {
                    esc = true;
                } else if (ch == '"') {
                    inStr = !inStr;
                } else if (!inStr) {
                    if (ch == openCh) depth++;
                    else if (ch == closeCh) {
                        depth--;
                        if (depth == 0) {
                            return json.substring(openIdx + 1, i);
                        }
                    }
                }
            }
            return json.substring(openIdx + 1);
        }
    }

    private static int advanceQuickSlotSubPattern(int state, CodeElement e) {
        if (state == 0) {
            return (e instanceof ConstantInstruction ci && Integer.valueOf(14).equals(ci.constantValue())) ? 1 : 0;
        }
        if (state == 1) {
            return (e instanceof java.lang.classfile.instruction.OperatorInstruction oi && oi.opcode() == Opcode.ISUB) ? 2 : 0;
        }
        if (state == 2) {
            return (e instanceof ConstantInstruction ci && Integer.valueOf(6).equals(ci.constantValue())) ? 3 : 0;
        }
        if (state == 3) {
            return (e instanceof java.lang.classfile.instruction.OperatorInstruction oi && oi.opcode() == Opcode.ISUB) ? 4 : 0;
        }
        return 0;
    }

    private static void ensureClassBootstrapped(
            Instrumentation inst,
            String dotName,
            String resourcePath,
            String tempPrefix) throws Exception {
        try {
            Class<?> existing = Class.forName(dotName, false, null);
            if (inst.isRedefineClassesSupported()) {
                try (InputStream is = CoreEngine.class.getResourceAsStream(resourcePath)) {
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
        try (InputStream is = CoreEngine.class.getResourceAsStream(resourcePath)) {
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

    private static Class<?> findFishingManagerFallback(Instrumentation inst) {
        for (Class<?> cls : inst.getAllLoadedClasses()) {
            String name = cls.getName();
            if (!name.startsWith("com.cxrpss.saomod.") || name.contains("$") || !inst.isModifiableClass(cls)) {
                continue;
            }
            try {
                boolean hasMovement = false;
                boolean hasGuiLayers = false;
                boolean hasFishingHook = false;
                for (java.lang.reflect.Method mm : cls.getDeclaredMethods()) {
                    String mn = mm.getName();
                    Class<?>[] pts = mm.getParameterTypes();
                    if ("onMovementInput".equals(mn) && pts.length == 1
                            && "net.neoforged.neoforge.client.event.MovementInputUpdateEvent".equals(pts[0].getName())) {
                        hasMovement = true;
                    } else if ("registerGuiLayers".equals(mn) && pts.length == 1
                            && "net.neoforged.neoforge.client.event.RegisterGuiLayersEvent".equals(pts[0].getName())) {
                        hasGuiLayers = true;
                    }
                    if (!hasFishingHook) {
                        for (Class<?> pt : pts) {
                            if ("net.minecraft.world.entity.projectile.FishingHook".equals(pt.getName())) {
                                hasFishingHook = true;
                                break;
                            }
                        }
                    }
                }
                if (hasMovement && hasGuiLayers && hasFishingHook) {
                    return cls;
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static Class<?>[] findLoadedTargetClasses(Instrumentation inst, Mapper.Mappings m) {
        List<Class<?>> toRetransform = new ArrayList<>();
        String cameraDot = m.cameraInternal.replace('/', '.');
        String screenDot = m.screenInternal.replace('/', '.');
        String bsScreenDot = m.blacksmith != null ? m.blacksmith.screenInternal.replace('/', '.') : null;
        String bsCameraDot = m.blacksmith != null ? m.blacksmith.cameraInternal.replace('/', '.') : null;
        String bsBladeDot = (m.blacksmith != null && m.blacksmith.bladeRendererInternal != null)
                ? m.blacksmith.bladeRendererInternal.replace('/', '.')
                : null;
        String bsAnvilDot = (m.blacksmith != null && m.blacksmith.anvilRendererInternal != null)
                ? m.blacksmith.anvilRendererInternal.replace('/', '.')
                : null;
        String menuScrDot = (m.menuInspect != null) ? m.menuInspect.menuScreenInternal.replace('/', '.') : null;
        String itemsPanelDot = (m.menuInspect != null) ? m.menuInspect.itemsPanelInternal.replace('/', '.') : null;
        String fishingMgrDot = (m.fishing != null) ? m.fishing.managerInternal.replace('/', '.') : null;
        String easelDot = m.easelRendererInternal != null ? m.easelRendererInternal.replace('/', '.') : null;
        String blockBehaviourDot = m.easelBlockInternal != null ? BLOCK_BEHAVIOUR_INTERNAL.replace('/', '.') : null;
        for (Class<?> cls : inst.getAllLoadedClasses()) {
            String name = cls.getName();
            if ((cameraDot.equals(name)
                    || screenDot.equals(name)
                    || (bsScreenDot != null && bsScreenDot.equals(name))
                    || (bsCameraDot != null && bsCameraDot.equals(name))
                    || (bsBladeDot != null && bsBladeDot.equals(name))
                    || (bsAnvilDot != null && bsAnvilDot.equals(name))
                    || (menuScrDot != null && menuScrDot.equals(name))
                    || (itemsPanelDot != null && itemsPanelDot.equals(name))
                    || (fishingMgrDot != null && fishingMgrDot.equals(name))
                    || (easelDot != null && easelDot.equals(name))
                    || (blockBehaviourDot != null && blockBehaviourDot.equals(name)))
                    && inst.isModifiableClass(cls)) {
                toRetransform.add(cls);
            }
        }
        return toRetransform.toArray(new Class<?>[0]);
    }

    private static ClassFile classFileFor(ClassLoader loader) {
        if (loader == null) {
            return ClassFile.of();
        }
        ClassHierarchyResolver resolver = ClassHierarchyResolver.ofClassLoading(loader)
                .orElse(ClassHierarchyResolver.ofResourceParsing(loader))
                .orElse(ClassHierarchyResolver.defaultResolver())
                .cached();
        return ClassFile.of(ClassFile.ClassHierarchyResolverOption.of(resolver));
    }

    public static byte[] transformFishingManager(byte[] bytes, ClassFile cf, Mapper.FishingMappings fm) {
        ClassModel cm = cf.parse(bytes);
        // Idempotency guard: never transform a class that already invokes fishing/FishingHudHook
        for (MethodModel existing : cm.methods()) {
            if (existing.code().isPresent()) {
                for (CodeElement ce : existing.code().get()) {
                    if (ce instanceof InvokeInstruction inv
                            && "fishing/FishingHudHook".equals(inv.owner().asInternalName())) {
                        return null;
                    }
                }
            }
        }
        return cf.transformClass(cm, (cb, ce) -> {
            if (!(ce instanceof MethodModel mm)) {
                cb.with(ce);
                return;
            }
            String name = mm.methodName().stringValue();
            String desc = mm.methodTypeSymbol().descriptorString();
            int flags = mm.flags().flagsMask();
            boolean isStatic = (flags & ClassFile.ACC_STATIC) != 0;

            // Hook A: Bite / Landed / Snapped / Escaped event packets
            if (isStatic
                    && fm.onEventPacketMethod != null
                    && fm.cdEventPacket != null
                    && fm.cdEventKindEnum != null
                    && fm.onEventPacketMethod.equals(name)
                    && ("(" + fm.cdEventPacket.descriptorString() + ")V").equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emitted = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!emitted) {
                            emitted = true;
                            int mcSlot = code.allocateLocal(TypeKind.REFERENCE);
                            int plSlot = code.allocateLocal(TypeKind.REFERENCE);
                            Label skipEvt = code.newLabel();
                            Label notLocal = code.newLabel();
                            Label gotLocal = code.newLabel();

                            code.invokestatic(CD_MC, "getInstance", MethodTypeDesc.of(CD_MC));
                            code.astore(mcSlot);
                            code.aload(mcSlot);
                            code.ifnull(skipEvt);
                            code.aload(mcSlot);
                            code.getfield(CD_MC, "player", CD_LOCAL_PLAYER);
                            code.astore(plSlot);
                            code.aload(plSlot);
                            code.ifnull(skipEvt);

                            code.aload(0);
                            code.invokevirtual(fm.cdEventPacket, "hook", MethodTypeDesc.of(CD_int));

                            code.aload(0);
                            code.invokevirtual(fm.cdEventPacket, "angler", MethodTypeDesc.of(CD_int));
                            code.aload(plSlot);
                            code.invokevirtual(CD_LOCAL_PLAYER, "getId", MethodTypeDesc.of(CD_int));
                            code.if_icmpne(notLocal);
                            code.iconst_1();
                            code.goto_(gotLocal);
                            code.labelBinding(notLocal);
                            code.iconst_0();
                            code.labelBinding(gotLocal);

                            code.aload(0);
                            code.invokevirtual(fm.cdEventPacket, "kind", MethodTypeDesc.of(fm.cdEventKindEnum));
                            code.invokevirtual(CD_ENUM, "ordinal", MethodTypeDesc.of(CD_int));

                            code.aload(0);
                            code.invokevirtual(fm.cdEventPacket, "rank", MethodTypeDesc.of(CD_int));

                            code.invokestatic(CD_FISHING_HOOK, "onFishEvent",
                                    MethodTypeDesc.of(CD_void, CD_int, CD_boolean, CD_int, CD_int));
                            code.labelBinding(skipEvt);
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            // Hook B: Fishing HUD render method (state prep + vanilla hint suppression + toast shift + draw buffers)
            if (isStatic
                    && fm.hudRenderMethod.equals(name)
                    && "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V".equals(desc)) {
                cb.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean prepared = false;

                    @Override
                    public void accept(CodeBuilder code, CodeElement e) {
                        if (!prepared
                                && e instanceof InvokeInstruction inv
                                && inv.opcode() == Opcode.INVOKEINTERFACE
                                && "net/minecraft/client/DeltaTracker".equals(inv.owner().asInternalName())
                                && "getGameTimeDeltaPartialTick".equals(inv.name().stringValue())
                                && "(Z)F".equals(inv.typeSymbol().descriptorString())) {
                            prepared = true;
                            int partialSlot = code.allocateLocal(TypeKind.FLOAT);
                            code.with(e);
                            code.dup();
                            code.fstore(partialSlot);
                            emitFishingPrepareFrame(code, fm, partialSlot);
                            return;
                        }
                        if (e instanceof InvokeInstruction inv
                                && inv.opcode() == Opcode.INVOKESTATIC
                                && fm.managerInternal.equals(inv.owner().asInternalName())
                                && fm.isFightingNoArgMethod.equals(inv.name().stringValue())
                                && "()Z".equals(inv.typeSymbol().descriptorString())) {
                            Label keepOrig = code.newLabel();
                            code.with(e);
                            code.invokestatic(CD_FISHING_HOOK, "shouldSuppressVanillaFightHint",
                                    MethodTypeDesc.of(CD_boolean));
                            code.ifeq(keepOrig);
                            code.pop();
                            code.iconst_0();
                            code.labelBinding(keepOrig);
                            return;
                        }
                        if (e instanceof InvokeInstruction inv
                                && inv.opcode() == Opcode.INVOKESTATIC
                                && fm.cdTextHelper.equals(inv.owner().asSymbol())
                                && fm.centeredTextMethod.equals(inv.name().stringValue())
                                && "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/network/chat/Component;III)V"
                                        .equals(inv.typeSymbol().descriptorString())) {
                            int argbSlot = code.allocateLocal(TypeKind.INT);
                            code.istore(argbSlot);
                            code.invokestatic(CD_FISHING_HOOK, "adjustVanillaToastY",
                                    MethodTypeDesc.of(CD_int, CD_int));
                            code.iload(argbSlot);
                            code.with(e);
                            return;
                        }
                        if (prepared
                                && e instanceof java.lang.classfile.instruction.ReturnInstruction ri
                                && ri.opcode() == Opcode.RETURN) {
                            emitFishingDrawBuffers(code, fm);
                            code.with(e);
                            return;
                        }
                        code.with(e);
                    }
                })));
                return;
            }

            cb.with(ce);
        });
    }

    private static void emitFishingPrepareFrame(
            CodeBuilder code,
            Mapper.FishingMappings fm,
            int partialSlot) {
        int mcSlot = code.allocateLocal(TypeKind.REFERENCE);
        int plSlot = code.allocateLocal(TypeKind.REFERENCE);
        int bobberSlot = code.allocateLocal(TypeKind.REFERENCE);
        int hookIdSlot = code.allocateLocal(TypeKind.INT);
        int entrySlot = code.allocateLocal(TypeKind.REFERENCE);
        int pktSlot = code.allocateLocal(TypeKind.REFERENCE);
        int guiWSlot = code.allocateLocal(TypeKind.INT);
        int guiHSlot = code.allocateLocal(TypeKind.INT);
        int optsSlot = code.allocateLocal(TypeKind.REFERENCE);
        int keysSlot = code.allocateLocal(TypeKind.INT);
        int cutSlot = code.allocateLocal(TypeKind.INT);
        int pulseSlot = code.allocateLocal(TypeKind.FLOAT);

        Label disabledLbl = code.newLabel();
        Label clearLbl = code.newLabel();
        Label doneLbl = code.newLabel();
        Label anyEnabledLbl = code.newLabel();

        // Check if either Fishing HUD or Radar is active
        code.invokestatic(CD_FISHING_HOOK, "isMinigameEnabled", MethodTypeDesc.of(CD_boolean));
        code.ifne(anyEnabledLbl);
        code.invokestatic(CD_FISHING_HOOK, "isRadarEnabled", MethodTypeDesc.of(CD_boolean));
        code.ifeq(disabledLbl);
        code.labelBinding(anyEnabledLbl);

        code.invokestatic(CD_MC, "getInstance", MethodTypeDesc.of(CD_MC));
        code.astore(mcSlot);
        code.aload(mcSlot);
        code.ifnull(clearLbl);
        code.aload(mcSlot);
        code.getfield(CD_MC, "player", CD_LOCAL_PLAYER);
        code.astore(plSlot);
        code.aload(plSlot);
        code.ifnull(clearLbl);

        code.aload(0);
        code.invokevirtual(CD_GUI, "guiWidth", MethodTypeDesc.of(CD_int));
        code.istore(guiWSlot);
        code.aload(0);
        code.invokevirtual(CD_GUI, "guiHeight", MethodTypeDesc.of(CD_int));
        code.istore(guiHSlot);

        code.aload(plSlot);
        code.getfield(CD_PLAYER, "fishing", CD_FISHING_BOBBER);
        code.astore(bobberSlot);
        code.aload(bobberSlot);
        code.ifnull(clearLbl);

        code.aload(bobberSlot);
        code.invokevirtual(CD_FISHING_BOBBER, "getId", MethodTypeDesc.of(CD_int));
        code.istore(hookIdSlot);

        code.iload(hookIdSlot);
        code.invokestatic(fm.cdManager, fm.getEntryByIdMethod, MethodTypeDesc.of(fm.cdEntry, CD_int));
        code.astore(entrySlot);
        code.aload(entrySlot);
        code.ifnull(clearLbl);

        code.aload(entrySlot);
        code.getfield(fm.cdEntry, fm.entryPacketField, fm.cdStatePacket);
        code.astore(pktSlot);
        code.aload(pktSlot);
        code.ifnull(clearLbl);

        // Compute 0ms clientKeysMask from mc.options (1=A, 2=D, 4=S)
        code.iconst_0();
        code.istore(keysSlot);
        code.aload(mcSlot);
        code.getfield(CD_MC, "options", CD_OPTIONS);
        code.astore(optsSlot);
        code.aload(optsSlot);
        Label afterKeysLbl = code.newLabel();
        code.ifnull(afterKeysLbl);

        Label noLeft = code.newLabel();
        code.aload(optsSlot);
        code.getfield(CD_OPTIONS, "keyLeft", CD_KEY_MAPPING);
        code.invokevirtual(CD_KEY_MAPPING, "isDown", MethodTypeDesc.of(CD_boolean));
        code.ifeq(noLeft);
        code.iload(keysSlot);
        code.iconst_1();
        code.ior();
        code.istore(keysSlot);
        code.labelBinding(noLeft);

        Label noRight = code.newLabel();
        code.aload(optsSlot);
        code.getfield(CD_OPTIONS, "keyRight", CD_KEY_MAPPING);
        code.invokevirtual(CD_KEY_MAPPING, "isDown", MethodTypeDesc.of(CD_boolean));
        code.ifeq(noRight);
        code.iload(keysSlot);
        code.iconst_2();
        code.ior();
        code.istore(keysSlot);
        code.labelBinding(noRight);

        Label noDown = code.newLabel();
        code.aload(optsSlot);
        code.getfield(CD_OPTIONS, "keyDown", CD_KEY_MAPPING);
        code.invokevirtual(CD_KEY_MAPPING, "isDown", MethodTypeDesc.of(CD_boolean));
        code.ifeq(noDown);
        code.iload(keysSlot);
        code.iconst_4();
        code.ior();
        code.istore(keysSlot);
        code.labelBinding(noDown);
        code.labelBinding(afterKeysLbl);

        if (fm.entryNibblePulseMethod != null) {
            code.aload(entrySlot);
            code.fload(partialSlot);
            code.invokevirtual(fm.cdEntry, fm.entryNibblePulseMethod, MethodTypeDesc.of(CD_float, CD_float));
            code.fstore(pulseSlot);
        } else {
            code.fconst_0();
            code.fstore(pulseSlot);
        }

        if (fm.cutHoldTicksField != null) {
            code.getstatic(fm.cdManager, fm.cutHoldTicksField, CD_int);
            code.istore(cutSlot);
        } else {
            code.iconst_0();
            code.istore(cutSlot);
        }

        // Call FishingHudHook.prepareFrame(...)
        code.iload(guiWSlot);
        code.iload(guiHSlot);
        code.iload(hookIdSlot);
        code.aload(pktSlot);
        code.invokevirtual(fm.cdStatePacket, "phase", MethodTypeDesc.of(fm.cdPhaseEnum));
        code.invokevirtual(CD_ENUM, "ordinal", MethodTypeDesc.of(CD_int));
        code.aload(pktSlot);
        code.invokevirtual(fm.cdStatePacket, "mode", MethodTypeDesc.of(fm.cdModeEnum));
        code.invokevirtual(CD_ENUM, "ordinal", MethodTypeDesc.of(CD_int));
        code.aload(pktSlot);
        code.invokevirtual(fm.cdStatePacket, "run", MethodTypeDesc.of(fm.cdRunEnum));
        code.invokevirtual(CD_ENUM, "ordinal", MethodTypeDesc.of(CD_int));
        code.aload(pktSlot);
        code.invokevirtual(fm.cdStatePacket, "tension", MethodTypeDesc.of(CD_float));
        code.aload(pktSlot);
        code.invokevirtual(fm.cdStatePacket, "strain", MethodTypeDesc.of(CD_float));
        code.aload(pktSlot);
        code.invokevirtual(fm.cdStatePacket, "stamina", MethodTypeDesc.of(CD_float));
        code.aload(pktSlot);
        code.invokevirtual(fm.cdStatePacket, "x", MethodTypeDesc.of(CD_double));
        code.aload(plSlot);
        code.invokevirtual(CD_LOCAL_PLAYER, "getX", MethodTypeDesc.of(CD_double));
        code.dsub();
        code.aload(pktSlot);
        code.invokevirtual(fm.cdStatePacket, "z", MethodTypeDesc.of(CD_double));
        code.aload(plSlot);
        code.invokevirtual(CD_LOCAL_PLAYER, "getZ", MethodTypeDesc.of(CD_double));
        code.dsub();
        code.invokestatic(CD_MATH, "hypot", MethodTypeDesc.of(CD_double, CD_double, CD_double));
        code.iload(keysSlot);
        code.aload(pktSlot);
        code.invokevirtual(fm.cdStatePacket, "pulls", MethodTypeDesc.of(CD_int));
        code.aload(pktSlot);
        code.invokevirtual(fm.cdStatePacket, "nibbles", MethodTypeDesc.of(CD_int));
        code.fload(pulseSlot);
        code.iload(cutSlot);
        code.fload(partialSlot);
        code.invokestatic(CD_FISHING_HOOK, "prepareFrame",
                MethodTypeDesc.of(CD_int,
                        CD_int, CD_int, CD_int, CD_int, CD_int, CD_int,
                        CD_float, CD_float, CD_float, CD_double,
                        CD_int, CD_int, CD_int, CD_float, CD_int, CD_float));
        code.pop();
        code.goto_(doneLbl);

        code.labelBinding(disabledLbl);
        code.invokestatic(CD_FISHING_HOOK, "reset", MethodTypeDesc.of(CD_void));
        code.goto_(doneLbl);

        code.labelBinding(clearLbl);
        code.iconst_0();
        code.iconst_0();
        code.iconst_m1();
        code.iconst_m1();
        code.iconst_0();
        code.iconst_0();
        code.fconst_0();
        code.fconst_0();
        code.fconst_0();
        code.dconst_0();
        code.iconst_0();
        code.iconst_0();
        code.iconst_0();
        code.fconst_0();
        code.iconst_0();
        code.fload(partialSlot);
        code.invokestatic(CD_FISHING_HOOK, "prepareFrame",
                MethodTypeDesc.of(CD_int,
                        CD_int, CD_int, CD_int, CD_int, CD_int, CD_int,
                        CD_float, CD_float, CD_float, CD_double,
                        CD_int, CD_int, CD_int, CD_float, CD_int, CD_float));
        code.pop();

        code.labelBinding(doneLbl);
    }

    private static void emitFishingDrawBuffers(CodeBuilder code, Mapper.FishingMappings fm) {
        int rectCntSlot = code.allocateLocal(TypeKind.INT);
        int rectBufSlot = code.allocateLocal(TypeKind.REFERENCE);
        int textCntSlot = code.allocateLocal(TypeKind.INT);
        int textStrSlot = code.allocateLocal(TypeKind.REFERENCE);
        int textDataSlot = code.allocateLocal(TypeKind.REFERENCE);
        int idxSlot = code.allocateLocal(TypeKind.INT);
        int baseSlot = code.allocateLocal(TypeKind.INT);

        Label endAll = code.newLabel();
        Label drawTexts = code.newLabel();

        code.invokestatic(CD_FISHING_HOOK, "isActive", MethodTypeDesc.of(CD_boolean));
        code.ifeq(endAll);

        code.invokestatic(CD_FISHING_HOOK, "getRectCount", MethodTypeDesc.of(CD_int));
        code.istore(rectCntSlot);
        code.iload(rectCntSlot);
        code.ifle(drawTexts);

        code.invokestatic(CD_FISHING_HOOK, "getRectBuffer", MethodTypeDesc.of(CD_int.arrayType()));
        code.astore(rectBufSlot);
        code.iconst_0();
        code.istore(idxSlot);

        Label rLoop = code.newLabel();
        code.labelBinding(rLoop);
        code.iload(idxSlot);
        code.iload(rectCntSlot);
        code.if_icmpge(drawTexts);

        code.iload(idxSlot);
        code.iconst_5();
        code.imul();
        code.istore(baseSlot);

        code.aload(0);
        code.aload(rectBufSlot);
        code.iload(baseSlot);
        code.iaload();
        code.aload(rectBufSlot);
        code.iload(baseSlot);
        code.iconst_1();
        code.iadd();
        code.iaload();
        code.aload(rectBufSlot);
        code.iload(baseSlot);
        code.iconst_2();
        code.iadd();
        code.iaload();
        code.aload(rectBufSlot);
        code.iload(baseSlot);
        code.iconst_3();
        code.iadd();
        code.iaload();
        code.aload(rectBufSlot);
        code.iload(baseSlot);
        code.iconst_4();
        code.iadd();
        code.iaload();
        code.invokevirtual(CD_GUI, "fill",
                MethodTypeDesc.of(CD_void, CD_int, CD_int, CD_int, CD_int, CD_int));

        code.iinc(idxSlot, 1);
        code.goto_(rLoop);

        code.labelBinding(drawTexts);
        code.invokestatic(CD_FISHING_HOOK, "getTextCount", MethodTypeDesc.of(CD_int));
        code.istore(textCntSlot);
        code.iload(textCntSlot);
        code.ifle(endAll);

        code.invokestatic(CD_FISHING_HOOK, "getTextStrings", MethodTypeDesc.of(CD_String.arrayType()));
        code.astore(textStrSlot);
        code.invokestatic(CD_FISHING_HOOK, "getTextData", MethodTypeDesc.of(CD_int.arrayType()));
        code.astore(textDataSlot);
        code.iconst_0();
        code.istore(idxSlot);

        Label tLoop = code.newLabel();
        code.labelBinding(tLoop);
        code.iload(idxSlot);
        code.iload(textCntSlot);
        code.if_icmpge(endAll);

        code.iload(idxSlot);
        code.iconst_3();
        code.imul();
        code.istore(baseSlot);

        code.aload(0);
        code.aload(textStrSlot);
        code.iload(idxSlot);
        code.aaload();
        code.invokestatic(CD_COMPONENT, "literal",
                MethodTypeDesc.of(CD_MUTABLE_COMP, CD_String), true);
        code.aload(textDataSlot);
        code.iload(baseSlot);
        code.iaload();
        code.aload(textDataSlot);
        code.iload(baseSlot);
        code.iconst_1();
        code.iadd();
        code.iaload();
        code.aload(textDataSlot);
        code.iload(baseSlot);
        code.iconst_2();
        code.iadd();
        code.iaload();
        code.invokestatic(fm.cdTextHelper, fm.centeredTextMethod,
                MethodTypeDesc.of(CD_void, CD_GUI, CD_COMPONENT, CD_int, CD_int, CD_int));

        code.iinc(idxSlot, 1);
        code.goto_(tLoop);

        code.labelBinding(endAll);
        code.invokestatic(CD_FISHING_HOOK, "finishFrameDraw", MethodTypeDesc.of(CD_void));
    }

    public static byte[] transformBlockBehaviour(byte[] classBytes, ClassFile cf, Mapper.Mappings m) {
        if (m.cdEaselBlock == null) {
            return null;
        }
        if (classBytesContainAscii(classBytes, "painting/PaintingOverlay")) {
            return null;
        }
        ClassModel cm = cf.parse(classBytes);
        return cf.transformClass(cm, (classBuilder, classElement) -> {
            if (!(classElement instanceof MethodModel mm)
                    || !"getRenderShape".equals(mm.methodName().stringValue())
                    || !"(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/level/block/RenderShape;"
                            .equals(mm.methodTypeSymbol().descriptorString())) {
                classBuilder.with(classElement);
                return;
            }
            classBuilder.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                private boolean emitted = false;

                @Override
                public void accept(CodeBuilder code, CodeElement ce) {
                    if (!emitted) {
                        emitted = true;
                        Label normal = code.newLabel();
                        code.aload(0);
                        code.instanceOf(m.cdEaselBlock);
                        code.ifeq(normal);
                        code.invokestatic(CD_OVERLAY, "isHideEasel", MethodTypeDesc.of(CD_boolean));
                        code.ifeq(normal);
                        code.invokestatic(m.cdCamera, m.camIsActiveMethod, MethodTypeDesc.of(CD_boolean));
                        code.ifeq(normal);
                        code.getstatic(CD_RENDER_SHAPE, "INVISIBLE", CD_RENDER_SHAPE);
                        code.areturn();
                        code.labelBinding(normal);
                    }
                    code.with(ce);
                }
            })));
        });
    }

    public static byte[] transformEaselRenderer(byte[] classBytes, ClassFile cf, Mapper.Mappings m) {
        if (classBytesContainAscii(classBytes, "painting/PaintingOverlay")) {
            return null;
        }
        ClassModel cm = cf.parse(classBytes);
        return cf.transformClass(cm, (classBuilder, classElement) -> {
            if (!(classElement instanceof MethodModel mm)) {
                classBuilder.with(classElement);
                return;
            }
            boolean hasSubmit = false;
            if (mm.code().isPresent()) {
                for (CodeElement ce : mm.code().get()) {
                    if (ce instanceof InvokeInstruction inv
                            && "net/minecraft/client/renderer/SubmitNodeCollector".equals(inv.owner().asInternalName())
                            && "submitBlockModel".equals(inv.name().stringValue())
                            && "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;Ljava/util/List;[IIII)V"
                                    .equals(inv.typeSymbol().descriptorString())) {
                        hasSubmit = true;
                        break;
                    }
                }
            }
            if (!hasSubmit) {
                classBuilder.with(mm);
                return;
            }
            classBuilder.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                private boolean emittedEntry = false;

                @Override
                public void accept(CodeBuilder code, CodeElement ce) {
                    if (!emittedEntry) {
                        emittedEntry = true;
                        int hiddenSlot = code.allocateLocal(TypeKind.INT);
                        int lvlSlot = code.allocateLocal(TypeKind.REFERENCE);
                        int posSlot = code.allocateLocal(TypeKind.REFERENCE);
                        int sxSlot = code.allocateLocal(TypeKind.INT);
                        int sySlot = code.allocateLocal(TypeKind.INT);
                        int szSlot = code.allocateLocal(TypeKind.INT);
                        int syTopSlot = code.allocateLocal(TypeKind.INT);
                        Label skipDirty = code.newLabel();
                        Label notHidden = code.newLabel();
                        Label gotHidden = code.newLabel();

                        code.invokestatic(CD_OVERLAY, "isHideEasel", MethodTypeDesc.of(CD_boolean));
                        code.ifeq(notHidden);
                        code.invokestatic(m.cdCamera, m.camIsActiveMethod, MethodTypeDesc.of(CD_boolean));
                        code.goto_(gotHidden);
                        code.labelBinding(notHidden);
                        code.iconst_0();
                        code.labelBinding(gotHidden);
                        code.istore(hiddenSlot);

                        code.iload(hiddenSlot);
                        code.invokestatic(CD_OVERLAY, "consumeEaselHideChanged", MethodTypeDesc.of(CD_boolean, CD_boolean));
                        code.ifeq(skipDirty);

                        code.invokestatic(CD_MC, "getInstance", MethodTypeDesc.of(CD_MC));
                        code.getfield(CD_MC, "level", CD_CLIENT_LEVEL);
                        code.astore(lvlSlot);
                        code.aload(lvlSlot);
                        code.ifnull(skipDirty);

                        code.aload(1);
                        code.getfield(CD_BLOCK_ENTITY_STATE, "blockPos", CD_BLOCK_POS);
                        code.astore(posSlot);
                        code.aload(posSlot);
                        code.ifnull(skipDirty);

                        code.aload(posSlot);
                        code.invokevirtual(CD_BLOCK_POS, "getX", MethodTypeDesc.of(CD_int));
                        code.iconst_4();
                        code.ishr();
                        code.istore(sxSlot);

                        code.aload(posSlot);
                        code.invokevirtual(CD_BLOCK_POS, "getY", MethodTypeDesc.of(CD_int));
                        code.dup();
                        code.iconst_4();
                        code.ishr();
                        code.istore(sySlot);
                        code.iconst_1();
                        code.iadd();
                        code.iconst_4();
                        code.ishr();
                        code.istore(syTopSlot);

                        code.aload(posSlot);
                        code.invokevirtual(CD_BLOCK_POS, "getZ", MethodTypeDesc.of(CD_int));
                        code.iconst_4();
                        code.ishr();
                        code.istore(szSlot);

                        code.aload(lvlSlot);
                        code.iload(sxSlot);
                        code.iload(sySlot);
                        code.iload(szSlot);
                        code.invokevirtual(CD_CLIENT_LEVEL, "setSectionDirtyWithNeighbors", MethodTypeDesc.of(CD_void, CD_int, CD_int, CD_int));

                        code.iload(syTopSlot);
                        code.iload(sySlot);
                        code.if_icmpeq(skipDirty);
                        code.aload(lvlSlot);
                        code.iload(sxSlot);
                        code.iload(syTopSlot);
                        code.iload(szSlot);
                        code.invokevirtual(CD_CLIENT_LEVEL, "setSectionDirtyWithNeighbors", MethodTypeDesc.of(CD_void, CD_int, CD_int, CD_int));

                        code.labelBinding(skipDirty);
                    }

                    if (ce instanceof InvokeInstruction inv
                            && "net/minecraft/client/renderer/SubmitNodeCollector".equals(inv.owner().asInternalName())
                            && "submitBlockModel".equals(inv.name().stringValue())
                            && "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;Ljava/util/List;[IIII)V"
                                    .equals(inv.typeSymbol().descriptorString())) {
                        Label doDraw = code.newLabel();
                        Label done = code.newLabel();
                        code.invokestatic(CD_OVERLAY, "isHideEasel", MethodTypeDesc.of(CD_boolean));
                        code.ifeq(doDraw);
                        code.invokestatic(m.cdCamera, m.camIsActiveMethod, MethodTypeDesc.of(CD_boolean));
                        code.ifeq(doDraw);
                        for (int i = 0; i < 8; i++) {
                            code.pop();
                        }
                        code.goto_(done);
                        code.labelBinding(doDraw);
                        code.with(inv);
                        code.labelBinding(done);
                    } else {
                        code.with(ce);
                    }
                }
            })));
        });
    }

    public static byte[] transformCamera(byte[] classBytes, ClassFile cf, Mapper.Mappings m) {
        if (classBytesContainAscii(classBytes, "painting/PaintingPan")) {
            return null;
        }
        ClassModel cm = cf.parse(classBytes);
        return cf.transformClass(cm, (classBuilder, classElement) -> {
            if (!(classElement instanceof MethodModel mm)) {
                classBuilder.with(classElement);
                return;
            }
            String name = mm.methodName().stringValue();
            String desc = mm.methodTypeSymbol().descriptorString();

            if (m.camEnterMethod.equals(name) && "(Lnet/minecraft/core/BlockPos;)V".equals(desc)) {
                classBuilder.transformMethod(mm, MethodTransform.transformingCode((cb, ce) -> {
                    if (ce instanceof FieldInstruction fi
                            && fi.opcode() == Opcode.PUTSTATIC
                            && fi.owner().asInternalName().equals(m.cameraInternal)
                            && fi.name().stringValue().equals(m.camFovField)
                            && fi.typeSymbol().equals(CD_float)) {
                        cb.invokestatic(CD_PAN, "reset", MethodTypeDesc.of(CD_void));
                    }
                    cb.with(ce);
                }));
            } else if (m.camExitMethod.equals(name) && "()V".equals(desc)) {
                classBuilder.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emitted = false;

                    @Override
                    public void accept(CodeBuilder cb, CodeElement ce) {
                        if (!emitted) {
                            emitted = true;
                            cb.invokestatic(CD_PAN, "reset", MethodTypeDesc.of(CD_void));
                        }
                        cb.with(ce);
                    }
                })));
            } else if (m.camZoomStepMethod.equals(name) && "(I)V".equals(desc)) {
                classBuilder.transformMethod(mm, (mb, me) -> {
                    if (me instanceof CodeModel) {
                        mb.withCode(cb -> {
                            Label done = cb.newLabel();
                            emitIfPropDisabledJump(cb, "sao.qol.paintZoom", done);
                            cb.invokestatic(m.cdCamera, m.camIsActiveMethod, MethodTypeDesc.of(CD_boolean));
                            cb.ifeq(done);
                            cb.getstatic(m.cdCamera, m.camFovField, CD_float);
                            cb.iload(0);
                            cb.invokestatic(CD_PAN, "onZoomStep", MethodTypeDesc.of(CD_float, CD_float, CD_int));
                            cb.putstatic(m.cdCamera, m.camFovField, CD_float);
                            cb.labelBinding(done);
                            cb.return_();
                        });
                    } else {
                        mb.with(me);
                    }
                });
            } else if (m.camUnprojectMethod.equals(name) && m.camUnprojectDesc.equals(desc)) {
                String canvasPosInternal = m.cdCanvasPos.descriptorString()
                        .substring(1, m.cdCanvasPos.descriptorString().length() - 1);
                classBuilder.transformMethod(mm, MethodTransform.transformingCode((cb, ce) -> {
                    cb.with(ce);
                    if (ce instanceof InvokeInstruction inv
                            && inv.opcode() == Opcode.INVOKESPECIAL
                            && inv.owner().asInternalName().equals(canvasPosInternal)
                            && inv.name().stringValue().equals("<init>")) {
                        cb.dup();
                        cb.dup();
                        cb.invokevirtual(m.cdCanvasPos, "x", MethodTypeDesc.of(CD_float));
                        cb.swap();
                        cb.invokevirtual(m.cdCanvasPos, "y", MethodTypeDesc.of(CD_float));
                        cb.invokestatic(CD_PAN, "recordHoverCanvas32", MethodTypeDesc.of(CD_void, CD_float, CD_float));
                    }
                }));
            } else if (m.camComputePoseMethod.equals(name) && m.camComputePoseDesc.equals(desc)) {
                classBuilder.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean emittedEntry = false;

                    @Override
                    public void accept(CodeBuilder cb, CodeElement ce) {
                        if (!emittedEntry) {
                            emittedEntry = true;
                            Label noFovReset = cb.newLabel();
                            cb.ldc("true");
                            cb.ldc("sao.qol.paintResetFov");
                            cb.invokestatic(ClassDesc.of("java.lang.System"), "getProperty",
                                    MethodTypeDesc.of(CD_String, CD_String));
                            cb.invokevirtual(CD_String, "equals", MethodTypeDesc.of(CD_boolean, CD_Object));
                            cb.ifeq(noFovReset);
                            cb.ldc("sao.qol.paintResetFov");
                            cb.invokestatic(ClassDesc.of("java.lang.System"), "clearProperty",
                                    MethodTypeDesc.of(CD_String, CD_String));
                            cb.pop();
                            cb.invokestatic(CD_PAN, "reset", MethodTypeDesc.of(CD_void));
                            cb.ldc(PaintingPan.DEFAULT_FOV);
                            cb.putstatic(m.cdCamera, m.camFovField, CD_float);
                            cb.labelBinding(noFovReset);
                        }
                        if (ce instanceof ConstantInstruction ci && ci.constantValue() instanceof Double d) {
                            if (d == 8.0d) {
                                cb.invokestatic(m.cdCamera, m.camGetFrameSizeMethod, MethodTypeDesc.of(m.cdFrameSize));
                                cb.invokevirtual(m.cdFrameSize, m.frameWidthMethod, MethodTypeDesc.of(CD_float));
                                cb.invokestatic(CD_PAN, "computeLocalX", MethodTypeDesc.of(CD_double, CD_float));
                                return;
                            }
                            if (d == 20.0d) {
                                cb.invokestatic(m.cdCamera, m.camGetFrameSizeMethod, MethodTypeDesc.of(m.cdFrameSize));
                                cb.invokevirtual(m.cdFrameSize, m.frameHeightMethod, MethodTypeDesc.of(CD_float));
                                cb.invokestatic(CD_PAN, "computeLocalY", MethodTypeDesc.of(CD_double, CD_float));
                                return;
                            }
                        }
                        cb.with(ce);
                    }
                })));
            } else if ((m.blacksmith != null || m.menuInspect != null) && FOV_EVENT_DESC.equals(desc)) {
                classBuilder.transformMethod(mm, MethodTransform.transformingCode((cb, ce) -> {
                    if (ce instanceof java.lang.classfile.instruction.ReturnInstruction ri && ri.opcode() == Opcode.RETURN) {
                        if (m.blacksmith != null) {
                            Label skipBsFov = cb.newLabel();
                            cb.invokestatic(m.cdCamera, m.camIsActiveMethod, MethodTypeDesc.of(CD_boolean));
                            cb.ifne(skipBsFov);
                            cb.invokestatic(m.blacksmith.cdCamera, m.blacksmith.camIsActiveMethod, MethodTypeDesc.of(CD_boolean));
                            cb.ifeq(skipBsFov);
                            cb.aload(0);
                            cb.aload(0);
                            cb.invokevirtual(CD_COMPUTE_FOV, "getFOV", MethodTypeDesc.of(CD_float));
                            cb.invokestatic(CD_BLACKSMITH, "computeFov", MethodTypeDesc.of(CD_float, CD_float));
                            cb.invokevirtual(CD_COMPUTE_FOV, "setFOV", MethodTypeDesc.of(CD_void, CD_float));
                            cb.labelBinding(skipBsFov);
                        }
                        if (m.menuInspect != null) {
                            Label skipMenuFov = cb.newLabel();
                            cb.invokestatic(CD_MENU_INSPECT, "isInspectOpen", MethodTypeDesc.of(CD_boolean));
                            cb.ifeq(skipMenuFov);
                            cb.aload(0);
                            cb.aload(0);
                            cb.invokevirtual(CD_COMPUTE_FOV, "getFOV", MethodTypeDesc.of(CD_float));
                            cb.invokestatic(CD_MENU_INSPECT, "computeFov", MethodTypeDesc.of(CD_float, CD_float));
                            cb.invokevirtual(CD_COMPUTE_FOV, "setFOV", MethodTypeDesc.of(CD_void, CD_float));
                            cb.labelBinding(skipMenuFov);
                        }
                    }
                    cb.with(ce);
                }));
            } else {
                classBuilder.with(mm);
            }
        });
    }

    public static byte[] transformScreen(byte[] classBytes, ClassFile cf, Mapper.Mappings m) {
        if (classBytesContainAscii(classBytes, "prepareGlowRects")) {
            return null;
        }
        if (classBytesContainAscii(classBytes, "painting/PaintingOverlay")) {
            return upgradeScreenWithGlowLoop(classBytes, cf);
        }
        ClassModel cm = cf.parse(classBytes);

        ClassTransform methodTransforms = (classBuilder, classElement) -> {
            if (!(classElement instanceof MethodModel mm)) {
                classBuilder.with(classElement);
                return;
            }
            String name = mm.methodName().stringValue();
            String desc = mm.methodTypeSymbol().descriptorString();

            if ("mouseScrolled".equals(name) && "(DDDD)Z".equals(desc)) {
                classBuilder.transformMethod(mm, (mb, me) -> {
                    if (me instanceof CodeModel) {
                        mb.withCode(cb -> {
                            Label retTrue = cb.newLabel();
                            emitIfPropDisabledJump(cb, "sao.qol.paintZoom", retTrue);

                            cb.dload(7);
                            cb.dconst_0();
                            cb.dcmpl();
                            cb.ifeq(retTrue);

                            cb.aload(0);
                            cb.getfield(m.cdScreen, m.textboxField1, m.cdTextbox);
                            cb.invokevirtual(m.cdTextbox, m.textboxIsFocusedMethod, MethodTypeDesc.of(CD_boolean));
                            cb.ifne(retTrue);

                            cb.aload(0);
                            cb.getfield(m.cdScreen, m.textboxField2, m.cdTextbox);
                            cb.invokevirtual(m.cdTextbox, m.textboxIsFocusedMethod, MethodTypeDesc.of(CD_boolean));
                            cb.ifne(retTrue);

                            cb.dload(7);
                            cb.dconst_0();
                            cb.dcmpl();
                            Label neg = cb.newLabel();
                            Label doZoom = cb.newLabel();
                            cb.ifle(neg);
                            cb.iconst_1();
                            cb.goto_(doZoom);
                            cb.labelBinding(neg);
                            cb.iconst_m1();
                            cb.labelBinding(doZoom);
                            cb.invokestatic(m.cdCamera, m.camZoomStepMethod, MethodTypeDesc.of(CD_void, CD_int));

                            cb.labelBinding(retTrue);
                            cb.iconst_1();
                            cb.ireturn();
                        });
                    } else {
                        mb.with(me);
                    }
                });
            } else if ("mouseClicked".equals(name)
                    && "(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z".equals(desc)) {
                classBuilder.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean injected = false;

                    @Override
                    public void accept(CodeBuilder cb, CodeElement ce) {
                        cb.with(ce);
                        if (!injected && ce instanceof StoreInstruction si
                                && si.opcode() == Opcode.DSTORE && si.slot() == 5) {
                            injected = true;
                            Label cont = cb.newLabel();
                            Label rightAllowed = cb.newLabel();
                            cb.ldc("false");
                            cb.ldc("sao.qol.paintPan");
                            cb.invokestatic(ClassDesc.of("java.lang.System"), "getProperty",
                                    MethodTypeDesc.of(CD_String, CD_String));
                            cb.invokevirtual(CD_String, "equals", MethodTypeDesc.of(CD_boolean, CD_Object));
                            cb.ifeq(rightAllowed);
                            emitIfPropDisabledJump(cb, "sao.qol.paintEyedropper", cont);
                            cb.labelBinding(rightAllowed);

                            cb.aload(1);
                            cb.invokevirtual(CD_MOUSE_EVENT, "button", MethodTypeDesc.of(CD_int));
                            cb.iconst_1();
                            cb.if_icmpne(cont);

                            cb.aload(0);
                            cb.aload(1);
                            cb.invokevirtual(CD_MOUSE_EVENT, "x", MethodTypeDesc.of(CD_double));
                            cb.aload(1);
                            cb.invokevirtual(CD_MOUSE_EVENT, "y", MethodTypeDesc.of(CD_double));
                            cb.invokevirtual(m.cdScreen, m.screenIsOverUiMethod, MethodTypeDesc.of(CD_boolean, CD_double, CD_double));
                            cb.ifne(cont);

                            cb.aload(1);
                            cb.invokevirtual(CD_MOUSE_EVENT, "x", MethodTypeDesc.of(CD_double));
                            cb.aload(1);
                            cb.invokevirtual(CD_MOUSE_EVENT, "y", MethodTypeDesc.of(CD_double));
                            cb.invokestatic(CD_PAN, "onRightPress", MethodTypeDesc.of(CD_void, CD_double, CD_double));
                            cb.iconst_1();
                            cb.ireturn();

                            cb.labelBinding(cont);
                        }
                    }
                })));
            } else if ("mouseDragged".equals(name)
                    && "(Lnet/minecraft/client/input/MouseButtonEvent;DD)Z".equals(desc)) {
                classBuilder.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean injected = false;

                    @Override
                    public void accept(CodeBuilder cb, CodeElement ce) {
                        if (!injected) {
                            injected = true;
                            int tlSlot = cb.allocateLocal(TypeKind.REFERENCE);
                            int brSlot = cb.allocateLocal(TypeKind.REFERENCE);
                            Label notRight = cb.newLabel();
                            Label skipPan = cb.newLabel();

                            cb.aload(1);
                            cb.invokevirtual(CD_MOUSE_EVENT, "button", MethodTypeDesc.of(CD_int));
                            cb.iconst_1();
                            cb.if_icmpne(notRight);

                            emitProject(cb, m, 0f, 0f, tlSlot);
                            emitProject(cb, m, 32f, 32f, brSlot);

                            cb.aload(tlSlot);
                            cb.ifnull(skipPan);
                            cb.aload(brSlot);
                            cb.ifnull(skipPan);

                            cb.aload(1);
                            cb.invokevirtual(CD_MOUSE_EVENT, "x", MethodTypeDesc.of(CD_double));
                            cb.aload(1);
                            cb.invokevirtual(CD_MOUSE_EVENT, "y", MethodTypeDesc.of(CD_double));
                            cb.aload(brSlot);
                            cb.invokevirtual(m.cdScreenProj, "x", MethodTypeDesc.of(CD_double));
                            cb.aload(tlSlot);
                            cb.invokevirtual(m.cdScreenProj, "x", MethodTypeDesc.of(CD_double));
                            cb.dsub();
                            cb.aload(brSlot);
                            cb.invokevirtual(m.cdScreenProj, "y", MethodTypeDesc.of(CD_double));
                            cb.aload(tlSlot);
                            cb.invokevirtual(m.cdScreenProj, "y", MethodTypeDesc.of(CD_double));
                            cb.dsub();
                            cb.invokestatic(CD_PAN, "onRightDrag",
                                    MethodTypeDesc.of(CD_void, CD_double, CD_double, CD_double, CD_double));

                            cb.labelBinding(skipPan);
                            cb.aload(0);
                            cb.aload(1);
                            cb.invokevirtual(CD_MOUSE_EVENT, "x", MethodTypeDesc.of(CD_double));
                            cb.aload(1);
                            cb.invokevirtual(CD_MOUSE_EVENT, "y", MethodTypeDesc.of(CD_double));
                            cb.invokevirtual(m.cdScreen, m.screenUpdateHoverMethod,
                                    MethodTypeDesc.of(CD_void, CD_double, CD_double));
                            cb.iconst_1();
                            cb.ireturn();

                            cb.labelBinding(notRight);
                        }
                        cb.with(ce);
                    }
                })));
            } else if ("mouseReleased".equals(name)
                    && "(Lnet/minecraft/client/input/MouseButtonEvent;)Z".equals(desc)) {
                classBuilder.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private boolean injected = false;

                    @Override
                    public void accept(CodeBuilder cb, CodeElement ce) {
                        if (!injected) {
                            injected = true;
                            int cellSlot = cb.allocateLocal(TypeKind.REFERENCE);
                            int docSlot = cb.allocateLocal(TypeKind.REFERENCE);
                            int compSlot = cb.allocateLocal(TypeKind.REFERENCE);
                            int idxSlot = cb.allocateLocal(TypeKind.INT);
                            int colSlot = cb.allocateLocal(TypeKind.INT);
                            Label notRight = cb.newLabel();

                            cb.aload(1);
                            cb.invokevirtual(CD_MOUSE_EVENT, "button", MethodTypeDesc.of(CD_int));
                            cb.iconst_1();
                            cb.if_icmpne(notRight);

                            cb.invokestatic(CD_PAN, "consumeQuickRightClick", MethodTypeDesc.of(CD_boolean));
                            cb.ifeq(notRight);

                            cb.aload(0);
                            cb.aload(1);
                            cb.invokevirtual(CD_MOUSE_EVENT, "x", MethodTypeDesc.of(CD_double));
                            cb.aload(1);
                            cb.invokevirtual(CD_MOUSE_EVENT, "y", MethodTypeDesc.of(CD_double));
                            cb.invokevirtual(m.cdScreen, m.screenCellAtMethod,
                                    MethodTypeDesc.of(CD_int.arrayType(), CD_double, CD_double));
                            cb.astore(cellSlot);
                            cb.aload(cellSlot);
                            cb.ifnull(notRight);

                            emitLoadLiveDoc(cb, m, docSlot);
                            cb.aload(docSlot);
                            cb.ifnull(notRight);

                            cb.aload(0);
                            cb.getfield(m.cdScreen, m.screenExportingField, CD_boolean);
                            cb.ifne(notRight);

                            if (m.docCompositeMethod != null) {
                                cb.aload(docSlot);
                                cb.invokevirtual(m.cdDoc, m.docCompositeMethod, MethodTypeDesc.of(CD_int.arrayType()));
                            } else {
                                cb.aload(0);
                                cb.getfield(m.cdScreen, m.screenCompositeField, CD_int.arrayType());
                            }
                            cb.astore(compSlot);
                            cb.aload(compSlot);
                            cb.ifnull(notRight);

                            cb.aload(cellSlot);
                            cb.iconst_1();
                            cb.iaload();
                            cb.aload(docSlot);
                            cb.invokevirtual(m.cdDoc, m.docWidthMethod, MethodTypeDesc.of(CD_int));
                            cb.imul();
                            cb.aload(cellSlot);
                            cb.iconst_0();
                            cb.iaload();
                            cb.iadd();
                            cb.istore(idxSlot);

                            cb.iload(idxSlot);
                            cb.iflt(notRight);
                            cb.iload(idxSlot);
                            cb.aload(compSlot);
                            cb.arraylength();
                            cb.if_icmpge(notRight);

                            cb.aload(compSlot);
                            cb.iload(idxSlot);
                            cb.iaload();
                            cb.istore(colSlot);
                            cb.iload(colSlot);
                            cb.ifle(notRight);

                            cb.aload(0);
                            cb.iload(colSlot);
                            cb.putfield(m.cdScreen, m.screenSelectedColorField, CD_int);

                            cb.labelBinding(notRight);
                        }
                        cb.with(ce);
                    }
                })));
            } else if (m.screenIsOverUiMethod.equals(name) && "(DD)Z".equals(desc)) {
                classBuilder.transformMethod(mm, MethodTransform.transformingCode((cb, ce) -> {
                    cb.with(ce);
                    if (ce instanceof StoreInstruction si && si.opcode() == Opcode.DSTORE && si.slot() == 7) {
                        cb.dload(5);
                        cb.dload(7);
                        cb.invokestatic(CD_HOOK, "isOverGridButton", MethodTypeDesc.of(CD_boolean, CD_double, CD_double));
                        Label cont = cb.newLabel();
                        cb.ifeq(cont);
                        cb.iconst_1();
                        cb.ireturn();
                        cb.labelBinding(cont);
                    }
                }));
            } else if ("extractRenderState".equals(name)
                    && "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V".equals(desc)) {
                classBuilder.transformMethod(mm, MethodTransform.transformingCode(CodeTransform.ofStateful(() -> new CodeTransform() {
                    private int popCount = 0;

                    @Override
                    public void accept(CodeBuilder cb, CodeElement ce) {
                        if (ce instanceof InvokeInstruction inv) {
                            String owner = inv.owner().asInternalName();
                            String mName = inv.name().stringValue();
                            if ("net/minecraft/client/gui/GuiGraphicsExtractor".equals(owner)
                                    && "pose".equals(mName)) {
                                cb.pop();
                                emitDrawOverlay(cb, m);
                                emitDrawGrid(cb, m);
                                cb.aload(1);
                                cb.with(ce);
                                return;
                            }
                            if ("org/joml/Matrix3x2fStack".equals(owner) && "popMatrix".equals(mName)) {
                                popCount++;
                                if (popCount == 2) {
                                    cb.pop();
                                    Label skipGridBtn = cb.newLabel();
                                    emitIfPropDisabledJump(cb, "sao.qol.paintGrid", skipGridBtn);
                                    cb.aload(0);
                                    cb.aload(1);
                                    cb.sipush(514);
                                    cb.bipush(30);
                                    cb.bipush(72);
                                    cb.bipush(20);
                                    cb.invokestatic(CD_HOOK, "gridLabel", MethodTypeDesc.of(CD_String));
                                    cb.iconst_1();
                                    cb.invokestatic(CD_HOOK, "gridToggleRunnable", MethodTypeDesc.of(CD_RUNNABLE));
                                    cb.dload(5);
                                    cb.dload(7);
                                    cb.invokestatic(CD_HOOK, "isGridEnabled", MethodTypeDesc.of(CD_boolean));
                                    cb.invokevirtual(
                                            m.cdScreen,
                                            m.screenDrawButtonMethod,
                                            MethodTypeDesc.of(
                                                    CD_void, CD_GUI, CD_int, CD_int, CD_int, CD_int,
                                                    CD_String, CD_boolean, CD_RUNNABLE, CD_double, CD_double, CD_boolean));
                                    cb.labelBinding(skipGridBtn);

                                    if (m.cdPaintTextHelper != null && m.paintDrawTextMethod != null) {
                                        Label skipHoverBanner = cb.newLabel();
                                        int bColSlot = cb.allocateLocal(TypeKind.INT);
                                        cb.invokestatic(CD_OVERLAY, "isActive", MethodTypeDesc.of(CD_boolean));
                                        cb.ifeq(skipHoverBanner);
                                        cb.invokestatic(CD_PAINT_CHECK, "hasHoverBanner", MethodTypeDesc.of(CD_boolean));
                                        cb.ifeq(skipHoverBanner);

                                        cb.invokestatic(CD_PAINT_CHECK, "getHoverBannerBorderArgb", MethodTypeDesc.of(CD_int));
                                        cb.istore(bColSlot);

                                        // Deep Navy background pill (x=142..502, y=315..331)
                                        cb.aload(1);
                                        cb.sipush(142);
                                        cb.sipush(315);
                                        cb.sipush(502);
                                        cb.sipush(331);
                                        cb.ldc(0xE6071522);
                                        cb.invokevirtual(CD_GUI, "fill", MethodTypeDesc.of(CD_void, CD_int, CD_int, CD_int, CD_int, CD_int));

                                        // Top border
                                        cb.aload(1);
                                        cb.sipush(142);
                                        cb.sipush(315);
                                        cb.sipush(502);
                                        cb.sipush(316);
                                        cb.iload(bColSlot);
                                        cb.invokevirtual(CD_GUI, "fill", MethodTypeDesc.of(CD_void, CD_int, CD_int, CD_int, CD_int, CD_int));

                                        // Bottom border
                                        cb.aload(1);
                                        cb.sipush(142);
                                        cb.sipush(330);
                                        cb.sipush(502);
                                        cb.sipush(331);
                                        cb.iload(bColSlot);
                                        cb.invokevirtual(CD_GUI, "fill", MethodTypeDesc.of(CD_void, CD_int, CD_int, CD_int, CD_int, CD_int));

                                        // Left accent bar
                                        cb.aload(1);
                                        cb.sipush(142);
                                        cb.sipush(315);
                                        cb.sipush(144);
                                        cb.sipush(331);
                                        cb.iload(bColSlot);
                                        cb.invokevirtual(CD_GUI, "fill", MethodTypeDesc.of(CD_void, CD_int, CD_int, CD_int, CD_int, CD_int));

                                        // Ice White ASCII status text
                                        cb.aload(1);
                                        cb.invokestatic(CD_PAINT_CHECK, "getHoverBannerText", MethodTypeDesc.of(CD_String));
                                        cb.invokestatic(CD_COMPONENT, "literal",
                                                MethodTypeDesc.of(CD_MUTABLE_COMP, CD_String), true);
                                        cb.sipush(148);
                                        cb.sipush(319);
                                        cb.ldc(0xFFE5F8FF);
                                        cb.invokestatic(m.cdPaintTextHelper, m.paintDrawTextMethod,
                                                MethodTypeDesc.of(CD_void, CD_GUI, CD_COMPONENT, CD_int, CD_int, CD_int));

                                        cb.labelBinding(skipHoverBanner);
                                    }
                                    cb.aload(9);
                                }
                            }
                        }
                        cb.with(ce);
                    }
                })));
            } else {
                classBuilder.with(mm);
            }
        };

        return cf.transformClass(cm, methodTransforms);
    }

    private static void emitDrawGrid(CodeBuilder code, Mapper.Mappings m) {
        int docSlot = code.allocateLocal(TypeKind.REFERENCE);
        int tlSlot = code.allocateLocal(TypeKind.REFERENCE);
        int brSlot = code.allocateLocal(TypeKind.REFERENCE);
        int x0Slot = code.allocateLocal(TypeKind.DOUBLE);
        int x1Slot = code.allocateLocal(TypeKind.DOUBLE);
        int y0Slot = code.allocateLocal(TypeKind.DOUBLE);
        int y1Slot = code.allocateLocal(TypeKind.DOUBLE);
        int wSlot = code.allocateLocal(TypeKind.INT);
        int hSlot = code.allocateLocal(TypeKind.INT);
        int cellPxSlot = code.allocateLocal(TypeKind.DOUBLE);
        int stepSlot = code.allocateLocal(TypeKind.INT);
        int cx0Slot = code.allocateLocal(TypeKind.INT);
        int cy0Slot = code.allocateLocal(TypeKind.INT);
        int cx1Slot = code.allocateLocal(TypeKind.INT);
        int cy1Slot = code.allocateLocal(TypeKind.INT);
        int iSlot = code.allocateLocal(TypeKind.INT);
        int posSlot = code.allocateLocal(TypeKind.INT);
        int colorSlot = code.allocateLocal(TypeKind.INT);
        int cellPySlot = code.allocateLocal(TypeKind.DOUBLE);

        Label ret = code.newLabel();
        code.invokestatic(CD_HOOK, "isGridEnabled", MethodTypeDesc.of(CD_boolean));
        code.ifeq(ret);

        emitLoadLiveDoc(code, m, docSlot);
        code.aload(docSlot);
        code.ifnull(ret);

        emitProject(code, m, 0f, 0f, tlSlot);
        code.aload(tlSlot);
        code.ifnull(ret);

        emitProject(code, m, 32f, 32f, brSlot);
        code.aload(brSlot);
        code.ifnull(ret);

        emitAxisBounds(code, m, tlSlot, brSlot, "x", x0Slot, x1Slot);
        emitAxisBounds(code, m, tlSlot, brSlot, "y", y0Slot, y1Slot);

        code.aload(docSlot);
        code.invokevirtual(m.cdDoc, m.docWidthMethod, MethodTypeDesc.of(CD_int));
        code.istore(wSlot);
        code.aload(docSlot);
        code.invokevirtual(m.cdDoc, m.docHeightMethod, MethodTypeDesc.of(CD_int));
        code.istore(hSlot);
        code.iload(wSlot);
        code.ifle(ret);
        code.iload(hSlot);
        code.ifle(ret);

        code.dload(x1Slot);
        code.dload(x0Slot);
        code.dsub();
        code.iload(wSlot);
        code.i2d();
        code.ddiv();
        code.dstore(cellPxSlot);

        code.dload(y1Slot);
        code.dload(y0Slot);
        code.dsub();
        code.iload(hSlot);
        code.i2d();
        code.ddiv();
        code.dstore(cellPySlot);

        Label step2 = code.newLabel();
        Label step4 = code.newLabel();
        Label step8 = code.newLabel();
        Label stepDone = code.newLabel();
        code.dload(cellPxSlot);
        code.ldc(3.0d);
        code.dcmpg();
        code.iflt(step2);
        code.iconst_1();
        code.istore(stepSlot);
        code.goto_(stepDone);

        code.labelBinding(step2);
        code.dload(cellPxSlot);
        code.ldc(1.5d);
        code.dcmpg();
        code.iflt(step4);
        code.iconst_2();
        code.istore(stepSlot);
        code.goto_(stepDone);

        code.labelBinding(step4);
        code.dload(cellPxSlot);
        code.ldc(0.75d);
        code.dcmpg();
        code.iflt(step8);
        code.iconst_4();
        code.istore(stepSlot);
        code.goto_(stepDone);

        code.labelBinding(step8);
        code.bipush(8);
        code.istore(stepSlot);

        code.labelBinding(stepDone);

        code.iconst_0();
        code.dload(x0Slot);
        code.invokestatic(CD_MATH, "floor", MethodTypeDesc.of(CD_double, CD_double));
        code.d2i();
        code.invokestatic(CD_MATH, "max", MethodTypeDesc.of(CD_int, CD_int, CD_int));
        code.istore(cx0Slot);

        code.iconst_0();
        code.dload(y0Slot);
        code.invokestatic(CD_MATH, "floor", MethodTypeDesc.of(CD_double, CD_double));
        code.d2i();
        code.invokestatic(CD_MATH, "max", MethodTypeDesc.of(CD_int, CD_int, CD_int));
        code.istore(cy0Slot);

        code.aload(0);
        code.getfield(m.cdScreen, "width", CD_int);
        code.dload(x1Slot);
        code.invokestatic(CD_MATH, "ceil", MethodTypeDesc.of(CD_double, CD_double));
        code.d2i();
        code.invokestatic(CD_MATH, "min", MethodTypeDesc.of(CD_int, CD_int, CD_int));
        code.istore(cx1Slot);

        code.aload(0);
        code.getfield(m.cdScreen, "height", CD_int);
        code.dload(y1Slot);
        code.invokestatic(CD_MATH, "ceil", MethodTypeDesc.of(CD_double, CD_double));
        code.d2i();
        code.invokestatic(CD_MATH, "min", MethodTypeDesc.of(CD_int, CD_int, CD_int));
        code.istore(cy1Slot);

        code.iconst_0();
        code.istore(iSlot);
        Label vLoop = code.newLabel();
        Label vEnd = code.newLabel();
        Label vNext = code.newLabel();
        code.labelBinding(vLoop);
        code.iload(iSlot);
        code.iload(wSlot);
        code.if_icmpgt(vEnd);

        code.dload(x0Slot);
        code.dload(cellPxSlot);
        code.iload(iSlot);
        code.i2d();
        code.dmul();
        code.dadd();
        code.invokestatic(CD_MATH, "round", MethodTypeDesc.of(CD_long, CD_double));
        code.l2i();
        code.istore(posSlot);

        code.iload(posSlot);
        code.iflt(vNext);
        code.iload(posSlot);
        code.aload(0);
        code.getfield(m.cdScreen, "width", CD_int);
        code.if_icmpge(vNext);

        emitGridLineColor(code, iSlot, colorSlot);

        code.aload(1);
        code.iload(posSlot);
        code.iload(cy0Slot);
        code.iload(posSlot);
        code.iconst_1();
        code.iadd();
        code.iload(cy1Slot);
        code.iload(colorSlot);
        code.invokevirtual(CD_GUI, "fill", MethodTypeDesc.of(CD_void, CD_int, CD_int, CD_int, CD_int, CD_int));

        code.labelBinding(vNext);
        code.iload(iSlot);
        code.iload(stepSlot);
        code.iadd();
        code.istore(iSlot);
        code.goto_(vLoop);
        code.labelBinding(vEnd);

        code.iconst_0();
        code.istore(iSlot);
        Label hLoop = code.newLabel();
        Label hEnd = code.newLabel();
        Label hNext = code.newLabel();
        code.labelBinding(hLoop);
        code.iload(iSlot);
        code.iload(hSlot);
        code.if_icmpgt(hEnd);

        code.dload(y0Slot);
        code.dload(cellPySlot);
        code.iload(iSlot);
        code.i2d();
        code.dmul();
        code.dadd();
        code.invokestatic(CD_MATH, "round", MethodTypeDesc.of(CD_long, CD_double));
        code.l2i();
        code.istore(posSlot);

        code.iload(posSlot);
        code.iflt(hNext);
        code.iload(posSlot);
        code.aload(0);
        code.getfield(m.cdScreen, "height", CD_int);
        code.if_icmpge(hNext);

        emitGridLineColor(code, iSlot, colorSlot);

        code.aload(1);
        code.iload(cx0Slot);
        code.iload(posSlot);
        code.iload(cx1Slot);
        code.iload(posSlot);
        code.iconst_1();
        code.iadd();
        code.iload(colorSlot);
        code.invokevirtual(CD_GUI, "fill", MethodTypeDesc.of(CD_void, CD_int, CD_int, CD_int, CD_int, CD_int));

        code.labelBinding(hNext);
        code.iload(iSlot);
        code.iload(stepSlot);
        code.iadd();
        code.istore(iSlot);
        code.goto_(hLoop);
        code.labelBinding(hEnd);

        code.labelBinding(ret);
    }

    private static void emitDrawOverlay(CodeBuilder code, Mapper.Mappings m) {
        int owSlot = code.allocateLocal(TypeKind.INT);
        int ohSlot = code.allocateLocal(TypeKind.INT);
        int verSlot = code.allocateLocal(TypeKind.INT);
        int pxSlot = code.allocateLocal(TypeKind.REFERENCE);
        int texSlot = code.allocateLocal(TypeKind.REFERENCE);
        int imgSlot = code.allocateLocal(TypeKind.REFERENCE);
        int idSlot = code.allocateLocal(TypeKind.REFERENCE);
        int ySlot = code.allocateLocal(TypeKind.INT);
        int xSlot = code.allocateLocal(TypeKind.INT);
        int rowOffSlot = code.allocateLocal(TypeKind.INT);
        int tlSlot = code.allocateLocal(TypeKind.REFERENCE);
        int brSlot = code.allocateLocal(TypeKind.REFERENCE);
        int x0Slot = code.allocateLocal(TypeKind.DOUBLE);
        int x1Slot = code.allocateLocal(TypeKind.DOUBLE);
        int y0Slot = code.allocateLocal(TypeKind.DOUBLE);
        int y1Slot = code.allocateLocal(TypeKind.DOUBLE);
        int ix0Slot = code.allocateLocal(TypeKind.INT);
        int iy0Slot = code.allocateLocal(TypeKind.INT);
        int drawWSlot = code.allocateLocal(TypeKind.INT);
        int drawHSlot = code.allocateLocal(TypeKind.INT);

        Label ret = code.newLabel();
        // Release cleared overlay texture on render thread if pending
        int relSlot = code.allocateLocal(TypeKind.REFERENCE);
        Label noRelease = code.newLabel();
        code.invokestatic(CD_OVERLAY, "consumePendingReleaseId", MethodTypeDesc.of(CD_Object));
        code.astore(relSlot);
        code.aload(relSlot);
        code.ifnull(noRelease);
        code.invokestatic(CD_MC, "getInstance", MethodTypeDesc.of(CD_MC));
        code.invokevirtual(CD_MC, "getTextureManager", MethodTypeDesc.of(CD_TEX_MGR));
        code.aload(relSlot);
        code.checkcast(CD_ID);
        code.invokevirtual(CD_TEX_MGR, "release", MethodTypeDesc.of(CD_void, CD_ID));
        code.labelBinding(noRelease);

        code.invokestatic(CD_OVERLAY, "isActive", MethodTypeDesc.of(CD_boolean));
        code.ifeq(ret);

        code.invokestatic(CD_OVERLAY, "getWidth", MethodTypeDesc.of(CD_int));
        code.istore(owSlot);
        code.invokestatic(CD_OVERLAY, "getHeight", MethodTypeDesc.of(CD_int));
        code.istore(ohSlot);
        code.iload(owSlot);
        code.ifle(ret);
        code.iload(ohSlot);
        code.ifle(ret);

        // Check if texture upload is needed (including live canvas Color Check comparison)
        int compSlot = code.allocateLocal(TypeKind.REFERENCE);
        int docSlot = code.allocateLocal(TypeKind.REFERENCE);
        int docColorsSlot = code.allocateLocal(TypeKind.REFERENCE);
        int dwSlot = code.allocateLocal(TypeKind.INT);
        int dhSlot = code.allocateLocal(TypeKind.INT);
        int palBufSlot = code.allocateLocal(TypeKind.REFERENCE);
        int palIdxSlot = code.allocateLocal(TypeKind.INT);
        int cellArrSlot = code.allocateLocal(TypeKind.REFERENCE);
        int hoverCxSlot = code.allocateLocal(TypeKind.INT);
        int hoverCySlot = code.allocateLocal(TypeKind.INT);
        Label hasDoc = code.newLabel();
        Label gotDocDims = code.newLabel();
        Label noHoverCell = code.newLabel();
        Label hoverDone = code.newLabel();

        emitLoadLiveDoc(code, m, docSlot);
        code.aload(docSlot);
        code.ifnonnull(hasDoc);
        code.aload(0);
        code.getfield(m.cdScreen, m.screenCompositeField, CD_int.arrayType());
        code.astore(compSlot);
        code.aconst_null();
        code.astore(docColorsSlot);
        code.iconst_0();
        code.istore(dwSlot);
        code.iconst_0();
        code.istore(dhSlot);
        code.goto_(gotDocDims);

        code.labelBinding(hasDoc);
        if (m.docCompositeMethod != null) {
            code.aload(docSlot);
            code.invokevirtual(m.cdDoc, m.docCompositeMethod, MethodTypeDesc.of(CD_int.arrayType()));
            code.astore(compSlot);
        } else {
            code.aload(0);
            code.getfield(m.cdScreen, m.screenCompositeField, CD_int.arrayType());
            code.astore(compSlot);
        }
        code.aload(docSlot);
        code.invokevirtual(m.cdDoc, m.docColorsMethod, MethodTypeDesc.of(CD_int.arrayType()));
        code.astore(docColorsSlot);
        code.aload(docSlot);
        code.invokevirtual(m.cdDoc, m.docWidthMethod, MethodTypeDesc.of(CD_int));
        code.istore(dwSlot);
        code.aload(docSlot);
        code.invokevirtual(m.cdDoc, m.docHeightMethod, MethodTypeDesc.of(CD_int));
        code.istore(dhSlot);

        if (m.docArgbMethod != null) {
            Label palLoop = code.newLabel();
            Label palEnd = code.newLabel();
            code.invokestatic(CD_PAINT_CHECK, "getPaletteArgbBuffer", MethodTypeDesc.of(CD_int.arrayType()));
            code.astore(palBufSlot);
            code.iconst_1();
            code.istore(palIdxSlot);
            code.labelBinding(palLoop);
            code.iload(palIdxSlot);
            code.bipush(76);
            code.if_icmpgt(palEnd);
            code.aload(palBufSlot);
            code.iload(palIdxSlot);
            code.aload(docSlot);
            code.iload(palIdxSlot);
            code.invokevirtual(m.cdDoc, m.docArgbMethod, MethodTypeDesc.of(CD_int, CD_int));
            code.iastore();
            code.iinc(palIdxSlot, 1);
            code.goto_(palLoop);
            code.labelBinding(palEnd);
        }

        code.labelBinding(gotDocDims);
        code.aload(compSlot);
        code.aload(docColorsSlot);
        code.iload(dwSlot);
        code.iload(dhSlot);
        code.invokestatic(CD_OVERLAY, "updateRenderPixels",
                MethodTypeDesc.of(CD_int, CD_int.arrayType(), CD_int.arrayType(), CD_int, CD_int));
        code.istore(verSlot);

        // Update live hover recipe / mistake inspector state
        code.aload(0);
        code.iload(2);
        code.i2d();
        code.iload(3);
        code.i2d();
        code.invokevirtual(m.cdScreen, m.screenCellAtMethod,
                MethodTypeDesc.of(CD_int.arrayType(), CD_double, CD_double));
        code.astore(cellArrSlot);
        code.aload(cellArrSlot);
        code.ifnull(noHoverCell);
        code.aload(cellArrSlot);
        code.iconst_0();
        code.iaload();
        code.istore(hoverCxSlot);
        code.aload(cellArrSlot);
        code.iconst_1();
        code.iaload();
        code.istore(hoverCySlot);
        code.goto_(hoverDone);
        code.labelBinding(noHoverCell);
        code.iconst_m1();
        code.istore(hoverCxSlot);
        code.iconst_m1();
        code.istore(hoverCySlot);
        code.labelBinding(hoverDone);
        code.iload(hoverCxSlot);
        code.iload(hoverCySlot);
        code.aload(0);
        code.getfield(m.cdScreen, m.screenSelectedColorField, CD_int);
        code.aload(compSlot);
        code.aload(docColorsSlot);
        code.iload(dwSlot);
        code.iload(dhSlot);
        code.invokestatic(CD_PAINT_CHECK, "updateHoverInspector",
                MethodTypeDesc.of(CD_void, CD_int, CD_int, CD_int, CD_int.arrayType(), CD_int.arrayType(), CD_int, CD_int));

        // Project (0f, 0f) and (32f, 32f) first so stream-proof mode skips texture upload & gui.blit entirely
        emitProject(code, m, 0f, 0f, tlSlot);
        code.aload(tlSlot);
        code.ifnull(ret);

        emitProject(code, m, 32f, 32f, brSlot);
        code.aload(brSlot);
        code.ifnull(ret);

        emitAxisBounds(code, m, tlSlot, brSlot, "x", x0Slot, x1Slot);
        emitAxisBounds(code, m, tlSlot, brSlot, "y", y0Slot, y1Slot);

        code.dload(x0Slot);
        code.invokestatic(CD_MATH, "round", MethodTypeDesc.of(CD_long, CD_double));
        code.l2i();
        code.istore(ix0Slot);

        code.dload(y0Slot);
        code.invokestatic(CD_MATH, "round", MethodTypeDesc.of(CD_long, CD_double));
        code.l2i();
        code.istore(iy0Slot);

        code.dload(x1Slot);
        code.invokestatic(CD_MATH, "round", MethodTypeDesc.of(CD_long, CD_double));
        code.l2i();
        code.iload(ix0Slot);
        code.isub();
        code.istore(drawWSlot);

        code.dload(y1Slot);
        code.invokestatic(CD_MATH, "round", MethodTypeDesc.of(CD_long, CD_double));
        code.l2i();
        code.iload(iy0Slot);
        code.isub();
        code.istore(drawHSlot);

        code.iload(drawWSlot);
        code.ifle(ret);
        code.iload(drawHSlot);
        code.ifle(ret);

        Label needUpload = code.newLabel();
        Label textureReady = code.newLabel();

        code.iload(verSlot);
        code.invokestatic(CD_OVERLAY, "getUploadedVersion", MethodTypeDesc.of(CD_int));
        code.if_icmpne(needUpload);
        code.invokestatic(CD_OVERLAY, "getTextureId", MethodTypeDesc.of(CD_Object));
        code.ifnonnull(textureReady);

        code.labelBinding(needUpload);
        code.invokestatic(CD_OVERLAY, "getRenderPixels", MethodTypeDesc.of(CD_int.arrayType()));
        code.astore(pxSlot);
        code.aload(pxSlot);
        code.ifnull(ret);

        // DynamicTexture tex = new DynamicTexture(PaintingOverlay.labelSupplier(), ow, oh, false);
        code.new_(CD_DYN_TEX);
        code.dup();
        code.invokestatic(CD_OVERLAY, "labelSupplier", MethodTypeDesc.of(CD_SUPPLIER));
        code.iload(owSlot);
        code.iload(ohSlot);
        code.iconst_0();
        code.invokespecial(CD_DYN_TEX, "<init>", MethodTypeDesc.of(CD_void, CD_SUPPLIER, CD_int, CD_int, CD_boolean));
        code.astore(texSlot);

        // NativeImage img = tex.getPixels();
        code.aload(texSlot);
        code.invokevirtual(CD_DYN_TEX, "getPixels", MethodTypeDesc.of(CD_NATIVE_IMAGE));
        code.astore(imgSlot);

        // Fill NativeImage pixels
        code.iconst_0();
        code.istore(ySlot);
        Label yLoop = code.newLabel();
        Label yEnd = code.newLabel();
        code.labelBinding(yLoop);
        code.iload(ySlot);
        code.iload(ohSlot);
        code.if_icmpge(yEnd);

        code.iload(ySlot);
        code.iload(owSlot);
        code.imul();
        code.istore(rowOffSlot);

        code.iconst_0();
        code.istore(xSlot);
        Label xLoop = code.newLabel();
        Label xEnd = code.newLabel();
        code.labelBinding(xLoop);
        code.iload(xSlot);
        code.iload(owSlot);
        code.if_icmpge(xEnd);

        code.aload(imgSlot);
        code.iload(xSlot);
        code.iload(ySlot);
        code.aload(pxSlot);
        code.iload(rowOffSlot);
        code.iload(xSlot);
        code.iadd();
        code.iaload();
        code.invokevirtual(CD_NATIVE_IMAGE, "setPixel", MethodTypeDesc.of(CD_void, CD_int, CD_int, CD_int));

        code.iinc(xSlot, 1);
        code.goto_(xLoop);
        code.labelBinding(xEnd);

        code.iinc(ySlot, 1);
        code.goto_(yLoop);
        code.labelBinding(yEnd);

        // tex.upload();
        code.aload(texSlot);
        code.invokevirtual(CD_DYN_TEX, "upload", MethodTypeDesc.of(CD_void));

        // id = Identifier.fromNamespaceAndPath("minecraft", "painting_overlay");
        code.ldc("minecraft");
        code.ldc("painting_overlay");
        code.invokestatic(CD_ID, "fromNamespaceAndPath", MethodTypeDesc.of(CD_ID, CD_String, CD_String));
        code.astore(idSlot);

        // Minecraft.getInstance().getTextureManager().register(id, tex);
        code.invokestatic(CD_MC, "getInstance", MethodTypeDesc.of(CD_MC));
        code.invokevirtual(CD_MC, "getTextureManager", MethodTypeDesc.of(CD_TEX_MGR));
        code.aload(idSlot);
        code.aload(texSlot);
        code.invokevirtual(CD_TEX_MGR, "register", MethodTypeDesc.of(CD_void, CD_ID, CD_ABS_TEX));

        // PaintingOverlay.markUploaded(ver, id);
        code.iload(verSlot);
        code.aload(idSlot);
        code.invokestatic(CD_OVERLAY, "markUploaded", MethodTypeDesc.of(CD_void, CD_int, CD_Object));

        code.labelBinding(textureReady);
        // gui.blit(RenderPipelines.GUI_TEXTURED, (Identifier) PaintingOverlay.getTextureId(),
        //          ix0, iy0, 0f, 0f, drawW, drawH, ow, oh, ow, oh, PaintingOverlay.getTintArgb());
        code.aload(1);
        code.getstatic(CD_PIPELINES, "GUI_TEXTURED", CD_PIPELINE);
        code.invokestatic(CD_OVERLAY, "getTextureId", MethodTypeDesc.of(CD_Object));
        code.checkcast(CD_ID);
        code.iload(ix0Slot);
        code.iload(iy0Slot);
        code.fconst_0();
        code.fconst_0();
        code.iload(drawWSlot);
        code.iload(drawHSlot);
        code.iload(owSlot);
        code.iload(ohSlot);
        code.iload(owSlot);
        code.iload(ohSlot);
        code.invokestatic(CD_OVERLAY, "getTintArgb", MethodTypeDesc.of(CD_int));
        code.invokevirtual(CD_GUI, "blit", MethodTypeDesc.of(
                CD_void, CD_PIPELINE, CD_ID, CD_int, CD_int, CD_float, CD_float,
                CD_int, CD_int, CD_int, CD_int, CD_int, CD_int, CD_int));

        // Draw pulsing SAO blue-cyan contour glow & last-squares radar beacons when Glow toggle is enabled
        emitGlowRectsLoop(code, ix0Slot, iy0Slot, drawWSlot, drawHSlot);

        code.labelBinding(ret);
    }

    private static void emitGlowRectsLoop(CodeBuilder code, int ix0Slot, int iy0Slot, int drawWSlot, int drawHSlot) {
        int glowCountSlot = code.allocateLocal(TypeKind.INT);
        int glowDataSlot = code.allocateLocal(TypeKind.REFERENCE);
        int glowIdxSlot = code.allocateLocal(TypeKind.INT);
        int glowOffSlot = code.allocateLocal(TypeKind.INT);
        Label glowLoop = code.newLabel();
        Label glowEnd = code.newLabel();

        code.iload(ix0Slot);
        code.iload(iy0Slot);
        code.iload(drawWSlot);
        code.iload(drawHSlot);
        code.invokestatic(CD_PAINT_CHECK, "prepareGlowRects",
                MethodTypeDesc.of(CD_int, CD_int, CD_int, CD_int, CD_int));
        code.istore(glowCountSlot);
        code.iload(glowCountSlot);
        code.ifle(glowEnd);

        code.invokestatic(CD_PAINT_CHECK, "getGlowRectData", MethodTypeDesc.of(CD_int.arrayType()));
        code.astore(glowDataSlot);
        code.iconst_0();
        code.istore(glowIdxSlot);

        code.labelBinding(glowLoop);
        code.iload(glowIdxSlot);
        code.iload(glowCountSlot);
        code.if_icmpge(glowEnd);

        code.iload(glowIdxSlot);
        code.iconst_5();
        code.imul();
        code.istore(glowOffSlot);

        code.aload(1);
        code.aload(glowDataSlot);
        code.iload(glowOffSlot);
        code.iaload();
        code.aload(glowDataSlot);
        code.iload(glowOffSlot);
        code.iconst_1();
        code.iadd();
        code.iaload();
        code.aload(glowDataSlot);
        code.iload(glowOffSlot);
        code.iconst_2();
        code.iadd();
        code.iaload();
        code.aload(glowDataSlot);
        code.iload(glowOffSlot);
        code.iconst_3();
        code.iadd();
        code.iaload();
        code.aload(glowDataSlot);
        code.iload(glowOffSlot);
        code.iconst_4();
        code.iadd();
        code.iaload();
        code.invokevirtual(CD_GUI, "fill", MethodTypeDesc.of(CD_void, CD_int, CD_int, CD_int, CD_int, CD_int));

        code.iinc(glowIdxSlot, 1);
        code.goto_(glowLoop);
        code.labelBinding(glowEnd);
    }

    private static byte[] upgradeScreenWithGlowLoop(byte[] classBytes, ClassFile cf) {
        final String blitDesc = "(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V";
        final boolean[] patched = { false };
        ClassModel cm = cf.parse(classBytes);
        byte[] out = cf.transformClass(cm, (classBuilder, classElement) -> {
            if (!(classElement instanceof MethodModel mm)
                    || !"extractRenderState".equals(mm.methodName().stringValue())
                    || !"(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"
                            .equals(mm.methodTypeSymbol().descriptorString())) {
                classBuilder.with(classElement);
                return;
            }
            classBuilder.transformMethod(mm, MethodTransform.transformingCode((cb, ce) -> {
                if (ce instanceof InvokeInstruction inv
                        && "net/minecraft/client/gui/GuiGraphicsExtractor".equals(inv.owner().asInternalName())
                        && "blit".equals(inv.name().stringValue())
                        && blitDesc.equals(inv.type().stringValue())) {
                    int tintSlot = cb.allocateLocal(TypeKind.INT);
                    int texHSlot = cb.allocateLocal(TypeKind.INT);
                    int texWSlot = cb.allocateLocal(TypeKind.INT);
                    int regHSlot = cb.allocateLocal(TypeKind.INT);
                    int regWSlot = cb.allocateLocal(TypeKind.INT);
                    int drawHSlot = cb.allocateLocal(TypeKind.INT);
                    int drawWSlot = cb.allocateLocal(TypeKind.INT);
                    int vSlot = cb.allocateLocal(TypeKind.FLOAT);
                    int uSlot = cb.allocateLocal(TypeKind.FLOAT);
                    int iy0Slot = cb.allocateLocal(TypeKind.INT);
                    int ix0Slot = cb.allocateLocal(TypeKind.INT);
                    int idSlot = cb.allocateLocal(TypeKind.REFERENCE);
                    int pipeSlot = cb.allocateLocal(TypeKind.REFERENCE);
                    int guiSlot = cb.allocateLocal(TypeKind.REFERENCE);

                    cb.istore(tintSlot);
                    cb.istore(texHSlot);
                    cb.istore(texWSlot);
                    cb.istore(regHSlot);
                    cb.istore(regWSlot);
                    cb.istore(drawHSlot);
                    cb.istore(drawWSlot);
                    cb.fstore(vSlot);
                    cb.fstore(uSlot);
                    cb.istore(iy0Slot);
                    cb.istore(ix0Slot);
                    cb.astore(idSlot);
                    cb.astore(pipeSlot);
                    cb.astore(guiSlot);

                    cb.aload(guiSlot);
                    cb.aload(pipeSlot);
                    cb.aload(idSlot);
                    cb.iload(ix0Slot);
                    cb.iload(iy0Slot);
                    cb.fload(uSlot);
                    cb.fload(vSlot);
                    cb.iload(drawWSlot);
                    cb.iload(drawHSlot);
                    cb.iload(regWSlot);
                    cb.iload(regHSlot);
                    cb.iload(texWSlot);
                    cb.iload(texHSlot);
                    cb.iload(tintSlot);
                    cb.with(ce);

                    emitGlowRectsLoop(cb, ix0Slot, iy0Slot, drawWSlot, drawHSlot);
                    patched[0] = true;
                    return;
                }
                cb.with(ce);
            }));
        });
        return patched[0] ? out : null;
    }

    private static void emitProject(CodeBuilder code, Mapper.Mappings m, float canvasX, float canvasY, int destSlot) {
        if (canvasX == 0f) {
            code.fconst_0();
        } else {
            code.ldc(canvasX);
        }
        if (canvasY == 0f) {
            code.fconst_0();
        } else {
            code.ldc(canvasY);
        }
        code.aload(0);
        code.getfield(m.cdScreen, "width", CD_int);
        code.aload(0);
        code.getfield(m.cdScreen, "height", CD_int);
        code.invokestatic(m.cdCamera, m.camProjectMethod,
                MethodTypeDesc.of(m.cdScreenProj, CD_float, CD_float, CD_int, CD_int));
        code.astore(destSlot);
    }

    private static void emitAxisBounds(
            CodeBuilder code,
            Mapper.Mappings m,
            int tlSlot,
            int brSlot,
            String axis,
            int minSlot,
            int maxSlot) {
        MethodTypeDesc component = MethodTypeDesc.of(CD_double);
        MethodTypeDesc minMax = MethodTypeDesc.of(CD_double, CD_double, CD_double);
        code.aload(tlSlot);
        code.invokevirtual(m.cdScreenProj, axis, component);
        code.aload(brSlot);
        code.invokevirtual(m.cdScreenProj, axis, component);
        code.invokestatic(CD_MATH, "min", minMax);
        code.dstore(minSlot);

        code.aload(tlSlot);
        code.invokevirtual(m.cdScreenProj, axis, component);
        code.aload(brSlot);
        code.invokevirtual(m.cdScreenProj, axis, component);
        code.invokestatic(CD_MATH, "max", minMax);
        code.dstore(maxSlot);
    }

    private static void emitLoadLiveDoc(CodeBuilder code, Mapper.Mappings m, int docSlot) {
        code.aload(0);
        if (m.screenGetDocMethod != null) {
            code.invokevirtual(m.cdScreen, m.screenGetDocMethod, MethodTypeDesc.of(m.cdDoc));
        } else {
            code.getfield(m.cdScreen, m.screenDocField, m.cdDoc);
        }
        code.astore(docSlot);
    }

    private static boolean classBytesContainAscii(byte[] haystack, String ascii) {
        if (haystack == null || ascii == null || ascii.isEmpty()) {
            return false;
        }
        byte[] needle = ascii.getBytes(StandardCharsets.ISO_8859_1);
        int limit = haystack.length - needle.length;
        outer:
        for (int i = 0; i <= limit; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (haystack[i + j] != needle[j]) {
                    continue outer;
                }
            }
            return true;
        }
        return false;
    }

    private static void emitGridLineColor(CodeBuilder code, int indexSlot, int colorSlot) {
        Label major = code.newLabel();
        Label done = code.newLabel();
        code.iload(indexSlot);
        code.bipush(8);
        code.irem();
        code.ifeq(major);
        code.ldc(0x2EE5F8FF);
        code.goto_(done);
        code.labelBinding(major);
        code.ldc(0x628CEBFF);
        code.labelBinding(done);
        code.istore(colorSlot);
    }
}
