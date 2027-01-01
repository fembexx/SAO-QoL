package mapper;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeElement;
import java.lang.classfile.MethodModel;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.ConstantInstruction;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeDynamicInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.NewObjectInstruction;
import java.lang.classfile.instruction.TypeCheckInstruction;
import java.lang.constant.ClassDesc;
import java.lang.instrument.Instrumentation;
import java.lang.module.ModuleReader;
import java.lang.module.ResolvedModule;
import java.net.URI;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Automatically resolves obfuscated SAO painting classes, fields, and methods
 * from invariant bytecode structures across mod versions (0.4.6, 0.4.7, and future updates).
 */
public final class Mapper {

    private static final String SAO_PKG_PREFIX = "com/cxrpss/saomod/";
    private static final String FOV_DESC = "(Lnet/neoforged/neoforge/client/event/ViewportEvent$ComputeFov;)V";
    private static final String DRAW_BTN_DESC =
            "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIILjava/lang/String;ZLjava/lang/Runnable;DDZ)V";

    private Mapper() {}

    public static final class Mappings {
        public final String cameraInternal;
        public final String screenInternal;
        public final String easelRendererInternal;
        public final String easelBlockInternal;

        public final ClassDesc cdCamera;
        public final ClassDesc cdCanvasPos;
        public final ClassDesc cdScreenProj;
        public final ClassDesc cdFrameSize;
        public final ClassDesc cdScreen;
        public final ClassDesc cdTextbox;
        public final ClassDesc cdDoc;
        public final ClassDesc cdEaselRenderer;
        public final ClassDesc cdEaselBlock;

        public final String camFovField;
        public final String camEnterMethod;
        public final String camExitMethod;
        public final String camIsActiveMethod;
        public final String camZoomStepMethod;
        public final String camUnprojectMethod;
        public final String camProjectMethod;
        public final String camComputePoseMethod;
        public final String camComputePoseDesc;
        public final String camUnprojectDesc;
        public final String camGetFrameSizeMethod;

        public final String frameWidthMethod;
        public final String frameHeightMethod;

        public final String textboxField1;
        public final String textboxField2;
        public final String textboxIsFocusedMethod;

        public final String screenDocField;
        public final String screenGetDocMethod;
        public final String screenExportingField;
        public final String screenCompositeField;
        public final String screenSelectedColorField;

        public final String screenIsOverUiMethod;
        public final String screenUpdateHoverMethod;
        public final String screenCellAtMethod;
        public final String screenDrawButtonMethod;

        public final String docWidthMethod;
        public final String docHeightMethod;
        public final String docColorsMethod;
        public final String docCompositeMethod;
        public final String docArgbMethod;
        public final ClassDesc cdPaintTextHelper;
        public final String paintDrawTextMethod;
        public final BlacksmithMappings blacksmith;
        public final MenuInspectMappings menuInspect;
        public final FishingMappings fishing;

        public Mappings(
                String cameraInternal,
                String screenInternal,
                String easelRendererInternal,
                String easelBlockInternal,
                ClassDesc cdCamera,
                ClassDesc cdCanvasPos,
                ClassDesc cdScreenProj,
                ClassDesc cdFrameSize,
                ClassDesc cdScreen,
                ClassDesc cdTextbox,
                ClassDesc cdDoc,
                ClassDesc cdEaselRenderer,
                ClassDesc cdEaselBlock,
                String camFovField,
                String camEnterMethod,
                String camExitMethod,
                String camIsActiveMethod,
                String camZoomStepMethod,
                String camUnprojectMethod,
                String camProjectMethod,
                String camComputePoseMethod,
                String camComputePoseDesc,
                String camUnprojectDesc,
                String camGetFrameSizeMethod,
                String frameWidthMethod,
                String frameHeightMethod,
                String textboxField1,
                String textboxField2,
                String textboxIsFocusedMethod,
                String screenDocField,
                String screenGetDocMethod,
                String screenExportingField,
                String screenCompositeField,
                String screenSelectedColorField,
                String screenIsOverUiMethod,
                String screenUpdateHoverMethod,
                String screenCellAtMethod,
                String screenDrawButtonMethod,
                String docWidthMethod,
                String docHeightMethod,
                String docColorsMethod,
                String docCompositeMethod,
                String docArgbMethod,
                ClassDesc cdPaintTextHelper,
                String paintDrawTextMethod,
                BlacksmithMappings blacksmith,
                MenuInspectMappings menuInspect,
                FishingMappings fishing) {
            this.cameraInternal = cameraInternal;
            this.screenInternal = screenInternal;
            this.easelRendererInternal = easelRendererInternal;
            this.easelBlockInternal = easelBlockInternal;
            this.cdCamera = cdCamera;
            this.cdCanvasPos = cdCanvasPos;
            this.cdScreenProj = cdScreenProj;
            this.cdFrameSize = cdFrameSize;
            this.cdScreen = cdScreen;
            this.cdTextbox = cdTextbox;
            this.cdDoc = cdDoc;
            this.cdEaselRenderer = cdEaselRenderer;
            this.cdEaselBlock = cdEaselBlock;
            this.camFovField = camFovField;
            this.camEnterMethod = camEnterMethod;
            this.camExitMethod = camExitMethod;
            this.camIsActiveMethod = camIsActiveMethod;
            this.camZoomStepMethod = camZoomStepMethod;
            this.camUnprojectMethod = camUnprojectMethod;
            this.camProjectMethod = camProjectMethod;
            this.camComputePoseMethod = camComputePoseMethod;
            this.camComputePoseDesc = camComputePoseDesc;
            this.camUnprojectDesc = camUnprojectDesc;
            this.camGetFrameSizeMethod = camGetFrameSizeMethod;
            this.frameWidthMethod = frameWidthMethod;
            this.frameHeightMethod = frameHeightMethod;
            this.textboxField1 = textboxField1;
            this.textboxField2 = textboxField2;
            this.textboxIsFocusedMethod = textboxIsFocusedMethod;
            this.screenDocField = screenDocField;
            this.screenGetDocMethod = screenGetDocMethod;
            this.screenExportingField = screenExportingField;
            this.screenCompositeField = screenCompositeField;
            this.screenSelectedColorField = screenSelectedColorField;
            this.screenIsOverUiMethod = screenIsOverUiMethod;
            this.screenUpdateHoverMethod = screenUpdateHoverMethod;
            this.screenCellAtMethod = screenCellAtMethod;
            this.screenDrawButtonMethod = screenDrawButtonMethod;
            this.docWidthMethod = docWidthMethod;
            this.docHeightMethod = docHeightMethod;
            this.docColorsMethod = docColorsMethod;
            this.docCompositeMethod = docCompositeMethod;
            this.docArgbMethod = docArgbMethod;
            this.cdPaintTextHelper = cdPaintTextHelper;
            this.paintDrawTextMethod = paintDrawTextMethod;
            this.blacksmith = blacksmith;
            this.menuInspect = menuInspect;
            this.fishing = fishing;
        }

        public String toSummaryString() {
            return "camera=" + cameraInternal
                    + " screen=" + screenInternal
                    + " easelRenderer=" + easelRendererInternal
                    + " easelBlock=" + easelBlockInternal
                    + " frameSize=" + cdFrameSize.displayName()
                    + " doc=" + cdDoc.displayName()
                    + " textbox=" + cdTextbox.displayName()
                    + " fovField=" + camFovField
                    + " cellAt=" + screenCellAtMethod
                    + " selectedColor=" + screenSelectedColorField
                    + (blacksmith != null
                            ? " bsCam=" + blacksmith.cameraInternal
                                    + " bsScreen=" + blacksmith.screenInternal
                                    + " bsBladeRenderer=" + blacksmith.bladeRendererInternal
                                    + " bsAnvilRenderer=" + blacksmith.anvilRendererInternal
                            : " bs=none")
                    + (menuInspect != null
                            ? " menuScreen=" + menuInspect.menuScreenInternal
                                    + " itemsPanel=" + menuInspect.itemsPanelInternal
                            : " menu=none")
                    + (fishing != null
                            ? " fishMgr=" + fishing.managerInternal
                                    + " fishHud=" + fishing.hudRenderMethod
                                    + " fishPkt=" + fishing.cdStatePacket.displayName()
                            : " fish=none");
        }
    }

    public static final class FishingMappings {
        public final String managerInternal;
        public final ClassDesc cdManager;
        public final String hudRenderMethod;
        public final String isFightingNoArgMethod;
        public final String getEntryByIdMethod;
        public final String cutHoldTicksField;
        public final String onEventPacketMethod;
        public final String eventPacketInternal;
        public final ClassDesc cdEventPacket;
        public final ClassDesc cdEventKindEnum;
        public final ClassDesc cdEntry;
        public final String entryPacketField;
        public final String entryNibblePulseMethod;
        public final ClassDesc cdStatePacket;
        public final ClassDesc cdPhaseEnum;
        public final ClassDesc cdModeEnum;
        public final ClassDesc cdRunEnum;
        public final ClassDesc cdTextHelper;
        public final String centeredTextMethod;

        public FishingMappings(
                String managerInternal,
                ClassDesc cdManager,
                String hudRenderMethod,
                String isFightingNoArgMethod,
                String getEntryByIdMethod,
                String cutHoldTicksField,
                String onEventPacketMethod,
                String eventPacketInternal,
                ClassDesc cdEventPacket,
                ClassDesc cdEventKindEnum,
                ClassDesc cdEntry,
                String entryPacketField,
                String entryNibblePulseMethod,
                ClassDesc cdStatePacket,
                ClassDesc cdPhaseEnum,
                ClassDesc cdModeEnum,
                ClassDesc cdRunEnum,
                ClassDesc cdTextHelper,
                String centeredTextMethod) {
            this.managerInternal = managerInternal;
            this.cdManager = cdManager;
            this.hudRenderMethod = hudRenderMethod;
            this.isFightingNoArgMethod = isFightingNoArgMethod;
            this.getEntryByIdMethod = getEntryByIdMethod;
            this.cutHoldTicksField = cutHoldTicksField;
            this.onEventPacketMethod = onEventPacketMethod;
            this.eventPacketInternal = eventPacketInternal;
            this.cdEventPacket = cdEventPacket;
            this.cdEventKindEnum = cdEventKindEnum;
            this.cdEntry = cdEntry;
            this.entryPacketField = entryPacketField;
            this.entryNibblePulseMethod = entryNibblePulseMethod;
            this.cdStatePacket = cdStatePacket;
            this.cdPhaseEnum = cdPhaseEnum;
            this.cdModeEnum = cdModeEnum;
            this.cdRunEnum = cdRunEnum;
            this.cdTextHelper = cdTextHelper;
            this.centeredTextMethod = centeredTextMethod;
        }
    }

    public static final class MenuInspectMappings {
        public final String menuScreenInternal;
        public final String itemsPanelInternal;
        public final ClassDesc cdMenuScreen;
        public final ClassDesc cdMenuPanelBase;
        public final ClassDesc cdItemsPanel;
        public final String menuLeftBoundsMethod;
        public final String itemsCardRenderMethod;
        public final String itemsCardClickMethod;
        public final String itemsSubModeField1;
        public final String itemsSubModeField2;
        public final String itemsListField;
        public final ClassDesc cdItemsList;
        public final String itemsListSelectedMethod;
        public final ClassDesc cdItemEntry;
        public final ClassDesc cdPanelParentOwner;
        public final String panelParentScreenField;
        public final ClassDesc cdLockedHelper;
        public final String lockedCheckMethod;
        public final ClassDesc cdVanityHelper;
        public final String vanityCheckMethod;
        public final ClassDesc cdCrystalHelper;
        public final String crystalCheckMethod;
        public final String itemsDiscardHeightMethod;
        public final ClassDesc cdCardHelper;
        public final String cardDrawItemCardMethod;
        public final String cardDrawButtonMethod;
        public final String cardHitTestMethod;
        public final ClassDesc cdSoundHelper;
        public final String soundClickMethod;
        public final String soundBackMethod;
        public final String soundCenteredTextMethod;

        public MenuInspectMappings(
                String menuScreenInternal,
                String itemsPanelInternal,
                ClassDesc cdMenuScreen,
                ClassDesc cdMenuPanelBase,
                ClassDesc cdItemsPanel,
                String menuLeftBoundsMethod,
                String itemsCardRenderMethod,
                String itemsCardClickMethod,
                String itemsSubModeField1,
                String itemsSubModeField2,
                String itemsListField,
                ClassDesc cdItemsList,
                String itemsListSelectedMethod,
                ClassDesc cdItemEntry,
                ClassDesc cdPanelParentOwner,
                String panelParentScreenField,
                ClassDesc cdLockedHelper,
                String lockedCheckMethod,
                ClassDesc cdVanityHelper,
                String vanityCheckMethod,
                ClassDesc cdCrystalHelper,
                String crystalCheckMethod,
                String itemsDiscardHeightMethod,
                ClassDesc cdCardHelper,
                String cardDrawItemCardMethod,
                String cardDrawButtonMethod,
                String cardHitTestMethod,
                ClassDesc cdSoundHelper,
                String soundClickMethod,
                String soundBackMethod,
                String soundCenteredTextMethod) {
            this.menuScreenInternal = menuScreenInternal;
            this.itemsPanelInternal = itemsPanelInternal;
            this.cdMenuScreen = cdMenuScreen;
            this.cdMenuPanelBase = cdMenuPanelBase;
            this.cdItemsPanel = cdItemsPanel;
            this.menuLeftBoundsMethod = menuLeftBoundsMethod;
            this.itemsCardRenderMethod = itemsCardRenderMethod;
            this.itemsCardClickMethod = itemsCardClickMethod;
            this.itemsSubModeField1 = itemsSubModeField1;
            this.itemsSubModeField2 = itemsSubModeField2;
            this.itemsListField = itemsListField;
            this.cdItemsList = cdItemsList;
            this.itemsListSelectedMethod = itemsListSelectedMethod;
            this.cdItemEntry = cdItemEntry;
            this.cdPanelParentOwner = cdPanelParentOwner;
            this.panelParentScreenField = panelParentScreenField;
            this.cdLockedHelper = cdLockedHelper;
            this.lockedCheckMethod = lockedCheckMethod;
            this.cdVanityHelper = cdVanityHelper;
            this.vanityCheckMethod = vanityCheckMethod;
            this.cdCrystalHelper = cdCrystalHelper;
            this.crystalCheckMethod = crystalCheckMethod;
            this.itemsDiscardHeightMethod = itemsDiscardHeightMethod;
            this.cdCardHelper = cdCardHelper;
            this.cardDrawItemCardMethod = cardDrawItemCardMethod;
            this.cardDrawButtonMethod = cardDrawButtonMethod;
            this.cardHitTestMethod = cardHitTestMethod;
            this.cdSoundHelper = cdSoundHelper;
            this.soundClickMethod = soundClickMethod;
            this.soundBackMethod = soundBackMethod;
            this.soundCenteredTextMethod = soundCenteredTextMethod;
        }
    }

    public static final class BlacksmithMappings {
        public final String cameraInternal;
        public final String screenInternal;
        public final ClassDesc cdCamera;
        public final ClassDesc cdScreen;
        public final ClassDesc cdPose;
        public final ClassDesc cdStage;
        public final String camEnterMethod;
        public final String camEnterDesc;
        public final String camExitMethod;
        public final String camIsActiveMethod;
        public final String camZoomMethod;
        public final String camTargetZoomField;
        public final String camTargetPanXField;
        public final String camPoseMethod;
        public final String camPoseDesc;
        public final String camBasePoseMethod;
        public final String camBasePoseDesc;
        public final String screenStageField;
        public final String screenNamingField;
        public final String screenHiltRenderMethod;
        public final String screenHiltRenderDesc;
        public final String bladeRendererInternal;
        public final ClassDesc cdBladeRenderer;
        public final String bladeExtentsMethod;
        public final String bladeExtentsDesc;
        public final String bladeSubmitMethod;
        public final String bladeSubmitDesc;
        public final ClassDesc cdBladeComponent;
        public final ClassDesc cdBladeMesh;
        public final ClassDesc cdBladeQuad;
        public final String bladeMeshMethod;
        public final String bladeMeshDesc;
        public final String bladeSubmitQuadsMethod;
        public final String bladeSubmitQuadsDesc;
        public final String anvilRendererInternal;
        public final ClassDesc cdAnvilRenderer;
        public final String anvilWeaponMethod;
        public final String anvilWeaponDesc;
        public final String anvilLocalMeshMethod;
        public final String anvilShimmerMethod;
        public final String anvilShimmerDesc;
        public final String camIsFlippedMethod;
        public final String camBladeTransformMethod;
        public final String camLocalToWorldMethod;
        public final String camProjectLocalMethod;
        public final ClassDesc cdBsScreenProj;
        public final String screenStageMethod;
        public final ClassDesc cdAnvilEntry;
        public final String entryPosField;
        public final String entryPlayerIdField;
        public final ClassDesc cdSession;
        public final String sessionBuildBladeMethod;
        public final String sessionTemplateMethod;
        public final ClassDesc cdTemplate;
        public final ClassDesc cdSection;
        public final ClassDesc cdGridBuilder;
        public final String gridBuildMethod;
        public final ClassDesc cdBladeGrid;
        public final ClassDesc cdForgeClientState;
        public final String forgeRowsField;
        public final String forgeColsField;
        public final String forgeC0Field;
        public final String forgeCellsField;
        public final String forgeShadesField;
        public final String forgeInlaysField;
        public final String customGeomRenderMethod;
        public final String camActivePosMethod;
        public final String screenBuildGridMethod;
        public final String forgeSessionField;
        public final String camTotalLenMethod;
        public final String camMaxThickMethod;
        public final String anvilHearthProgMethod;
        public final String bladeDataCompOwner;
        public final String bladeDataCompField;
        public final String templateRegistryInternal;
        public final String weaponItemsOwner;
        public final String weaponItemsMapField;

        public BlacksmithMappings(
                String cameraInternal,
                String screenInternal,
                ClassDesc cdCamera,
                ClassDesc cdScreen,
                ClassDesc cdPose,
                ClassDesc cdStage,
                String camEnterMethod,
                String camEnterDesc,
                String camExitMethod,
                String camIsActiveMethod,
                String camZoomMethod,
                String camTargetZoomField,
                String camTargetPanXField,
                String camPoseMethod,
                String camPoseDesc,
                String camBasePoseMethod,
                String camBasePoseDesc,
                String screenStageField,
                String screenNamingField,
                String screenHiltRenderMethod,
                String screenHiltRenderDesc,
                String bladeRendererInternal,
                ClassDesc cdBladeRenderer,
                String bladeExtentsMethod,
                String bladeExtentsDesc,
                String bladeSubmitMethod,
                String bladeSubmitDesc,
                ClassDesc cdBladeComponent,
                ClassDesc cdBladeMesh,
                ClassDesc cdBladeQuad,
                String bladeMeshMethod,
                String bladeMeshDesc,
                String bladeSubmitQuadsMethod,
                String bladeSubmitQuadsDesc,
                String anvilRendererInternal,
                ClassDesc cdAnvilRenderer,
                String anvilWeaponMethod,
                String anvilWeaponDesc,
                String anvilLocalMeshMethod,
                String anvilShimmerMethod,
                String anvilShimmerDesc,
                String camIsFlippedMethod,
                String camBladeTransformMethod,
                String camLocalToWorldMethod,
                String camProjectLocalMethod,
                ClassDesc cdBsScreenProj,
                String screenStageMethod,
                ClassDesc cdAnvilEntry,
                String entryPosField,
                String entryPlayerIdField,
                ClassDesc cdSession,
                String sessionBuildBladeMethod,
                String sessionTemplateMethod,
                ClassDesc cdTemplate,
                ClassDesc cdSection,
                ClassDesc cdGridBuilder,
                String gridBuildMethod,
                ClassDesc cdBladeGrid,
                ClassDesc cdForgeClientState,
                String forgeRowsField,
                String forgeColsField,
                String forgeC0Field,
                String forgeCellsField,
                String forgeShadesField,
                String forgeInlaysField,
                String customGeomRenderMethod,
                String camActivePosMethod,
                String screenBuildGridMethod,
                String forgeSessionField,
                String camTotalLenMethod,
                String camMaxThickMethod,
                String anvilHearthProgMethod,
                String bladeDataCompOwner,
                String bladeDataCompField,
                String templateRegistryInternal,
                String weaponItemsOwner,
                String weaponItemsMapField) {
            this.cameraInternal = cameraInternal;
            this.screenInternal = screenInternal;
            this.cdCamera = cdCamera;
            this.cdScreen = cdScreen;
            this.cdPose = cdPose;
            this.cdStage = cdStage;
            this.camEnterMethod = camEnterMethod;
            this.camEnterDesc = camEnterDesc;
            this.camExitMethod = camExitMethod;
            this.camIsActiveMethod = camIsActiveMethod;
            this.camZoomMethod = camZoomMethod;
            this.camTargetZoomField = camTargetZoomField;
            this.camTargetPanXField = camTargetPanXField;
            this.camPoseMethod = camPoseMethod;
            this.camPoseDesc = camPoseDesc;
            this.camBasePoseMethod = camBasePoseMethod;
            this.camBasePoseDesc = camBasePoseDesc;
            this.screenStageField = screenStageField;
            this.screenNamingField = screenNamingField;
            this.screenHiltRenderMethod = screenHiltRenderMethod;
            this.screenHiltRenderDesc = screenHiltRenderDesc;
            this.bladeRendererInternal = bladeRendererInternal;
            this.cdBladeRenderer = cdBladeRenderer;
            this.bladeExtentsMethod = bladeExtentsMethod;
            this.bladeExtentsDesc = bladeExtentsDesc;
            this.bladeSubmitMethod = bladeSubmitMethod;
            this.bladeSubmitDesc = bladeSubmitDesc;
            this.cdBladeComponent = cdBladeComponent;
            this.cdBladeMesh = cdBladeMesh;
            this.cdBladeQuad = cdBladeQuad;
            this.bladeMeshMethod = bladeMeshMethod;
            this.bladeMeshDesc = bladeMeshDesc;
            this.bladeSubmitQuadsMethod = bladeSubmitQuadsMethod;
            this.bladeSubmitQuadsDesc = bladeSubmitQuadsDesc;
            this.anvilRendererInternal = anvilRendererInternal;
            this.cdAnvilRenderer = cdAnvilRenderer;
            this.anvilWeaponMethod = anvilWeaponMethod;
            this.anvilWeaponDesc = anvilWeaponDesc;
            this.anvilLocalMeshMethod = anvilLocalMeshMethod;
            this.anvilShimmerMethod = anvilShimmerMethod;
            this.anvilShimmerDesc = anvilShimmerDesc;
            this.camIsFlippedMethod = camIsFlippedMethod;
            this.camBladeTransformMethod = camBladeTransformMethod;
            this.camLocalToWorldMethod = camLocalToWorldMethod;
            this.camProjectLocalMethod = camProjectLocalMethod;
            this.cdBsScreenProj = cdBsScreenProj;
            this.screenStageMethod = screenStageMethod;
            this.cdAnvilEntry = cdAnvilEntry;
            this.entryPosField = entryPosField;
            this.entryPlayerIdField = entryPlayerIdField;
            this.cdSession = cdSession;
            this.sessionBuildBladeMethod = sessionBuildBladeMethod;
            this.sessionTemplateMethod = sessionTemplateMethod;
            this.cdTemplate = cdTemplate;
            this.cdSection = cdSection;
            this.cdGridBuilder = cdGridBuilder;
            this.gridBuildMethod = gridBuildMethod;
            this.cdBladeGrid = cdBladeGrid;
            this.cdForgeClientState = cdForgeClientState;
            this.forgeRowsField = forgeRowsField;
            this.forgeColsField = forgeColsField;
            this.forgeC0Field = forgeC0Field;
            this.forgeCellsField = forgeCellsField;
            this.forgeShadesField = forgeShadesField;
            this.forgeInlaysField = forgeInlaysField;
            this.customGeomRenderMethod = customGeomRenderMethod;
            this.camActivePosMethod = camActivePosMethod;
            this.screenBuildGridMethod = screenBuildGridMethod;
            this.forgeSessionField = forgeSessionField;
            this.camTotalLenMethod = camTotalLenMethod;
            this.camMaxThickMethod = camMaxThickMethod;
            this.anvilHearthProgMethod = anvilHearthProgMethod;
            this.bladeDataCompOwner = bladeDataCompOwner;
            this.bladeDataCompField = bladeDataCompField;
            this.templateRegistryInternal = templateRegistryInternal;
            this.weaponItemsOwner = weaponItemsOwner;
            this.weaponItemsMapField = weaponItemsMapField;
        }
    }

    public static Mappings resolveFromInstrumentation(Instrumentation inst) throws Exception {
        Class<?> saoAnchor = null;
        for (Class<?> cls : inst.getAllLoadedClasses()) {
            String n = cls.getName();
            if ("com.cxrpss.saomod.SaoMod".equals(n) || "com.cxrpss.saomod.SaoModClient".equals(n)) {
                saoAnchor = cls;
                break;
            }
            if (saoAnchor == null && n.startsWith("com.cxrpss.saomod.")) {
                saoAnchor = cls;
            }
        }
        if (saoAnchor == null) {
            throw new IllegalStateException("Sword Art Offline mod classes are not loaded in target JVM");
        }

        // Strategy 1: Java 9+ ModuleLayer / ModuleReader (handles NeoForge union:// jars directly)
        Module mod = saoAnchor.getModule();
        if (mod != null && mod.isNamed() && mod.getLayer() != null) {
            Optional<ResolvedModule> resolved = mod.getLayer().configuration().findModule(mod.getName());
            if (resolved.isPresent()) {
                try (ModuleReader reader = resolved.get().reference().open()) {
                    List<String> candidates = reader.list()
                            .filter(res -> res.startsWith(SAO_PKG_PREFIX) && res.endsWith(".class"))
                            .toList();
                    if (!candidates.isEmpty()) {
                        return resolveFromResources(candidates, res -> readFromModule(reader, res));
                    }
                }
            }
        }

        // Strategy 2: CodeSource ZipFile on disk (supports file:, jar:, and NeoForge union: URLs)
        if (saoAnchor.getProtectionDomain() != null && saoAnchor.getProtectionDomain().getCodeSource() != null) {
            URL loc = saoAnchor.getProtectionDomain().getCodeSource().getLocation();
            File f = extractJarFileFromUrl(loc);
            if (f != null && f.isFile()) {
                try (ZipFile zf = new ZipFile(f)) {
                    return resolveFromZip(zf);
                }
            }
        }

        // Strategy 3: ClassLoader resource fallback for loaded classes
        ClassLoader cl = saoAnchor.getClassLoader();
        List<String> loadedResources = new ArrayList<>();
        for (Class<?> cls : inst.getAllLoadedClasses()) {
            if (cls.getName().startsWith("com.cxrpss.saomod.")) {
                loadedResources.add(cls.getName().replace('.', '/') + ".class");
            }
        }
        return resolveFromResources(loadedResources, res -> readFromLoader(cl, res));
    }

    public static Mappings resolveFromZip(ZipFile zf) throws Exception {
        List<String> entries = new ArrayList<>();
        Enumeration<? extends ZipEntry> en = zf.entries();
        while (en.hasMoreElements()) {
            ZipEntry ze = en.nextElement();
            String name = ze.getName();
            if (name.startsWith(SAO_PKG_PREFIX) && name.endsWith(".class")) {
                entries.add(name);
            }
        }
        return resolveFromResources(entries, name -> readFromZip(zf, name));
    }

    private static Mappings resolveFromResources(
            List<String> classResources,
            Function<String, byte[]> reader) throws Exception {
        ClassFile cf = ClassFile.of();
        ClassModel camModel = null;

        for (String res : classResources) {
            byte[] bytes = reader.apply(res);
            if (bytes == null) {
                continue;
            }
            ClassModel cm = cf.parse(bytes);
            if (isCameraController(cm)) {
                camModel = cm;
                break;
            }
        }
        if (camModel == null) {
            throw new IllegalStateException("Could not locate SAO painting camera controller class");
        }

        return resolveFromCameraModel(cf, camModel, classResources, reader);
    }

    private static boolean isCameraController(ClassModel cm) {
        boolean hasFov = false;
        boolean hasProj = false;
        for (MethodModel mm : cm.methods()) {
            String desc = mm.methodTypeSymbol().descriptorString();
            if (FOV_DESC.equals(desc)) {
                hasFov = true;
            }
            if (mm.code().isPresent()) {
                for (CodeElement ce : mm.code().get()) {
                    if (ce instanceof InvokeInstruction inv
                            && "projectPointToScreen".equals(inv.name().stringValue())) {
                        hasProj = true;
                    }
                }
            }
        }
        return hasFov && hasProj;
    }

    private static Mappings resolveFromCameraModel(
            ClassFile cf,
            ClassModel camModel,
            List<String> classResources,
            Function<String, byte[]> reader) throws Exception {
        String cameraInternal = camModel.thisClass().asInternalName();
        ClassDesc cdCamera = ClassDesc.ofInternalName(cameraInternal);

        String camEnterMethod = null;
        String camFovField = null;
        String camExitMethod = null;
        String camIsActiveMethod = null;
        String camZoomStepMethod = null;
        String camComputePoseMethod = null;
        String camComputePoseDesc = null;
        String camUnprojectMethod = null;
        String camUnprojectDesc = null;
        ClassDesc cdCanvasPos = null;
        String camProjectMethod = null;
        ClassDesc cdScreenProj = null;

        String camGetFrameSizeMethod = null;
        ClassDesc cdFrameSize = null;
        String frameWidthMethod = null;
        String frameHeightMethod = null;
        String screenInternal = null;

        String innerPrefix = "L" + cameraInternal + "$";

        for (MethodModel mm : camModel.methods()) {
            String mName = mm.methodName().stringValue();
            String desc = mm.methodTypeSymbol().descriptorString();

            if ("(Lnet/minecraft/core/BlockPos;)V".equals(desc)) {
                camEnterMethod = mName;
                if (mm.code().isPresent()) {
                    boolean saw32 = false;
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof ConstantInstruction ci && ci.constantValue() instanceof Float f && f == 32.0f) {
                            saw32 = true;
                        } else if (saw32 && ce instanceof FieldInstruction fi
                                && fi.opcode() == Opcode.PUTSTATIC
                                && fi.owner().asInternalName().equals(cameraInternal)
                                && "F".equals(fi.typeSymbol().descriptorString())) {
                            camFovField = fi.name().stringValue();
                            saw32 = false;
                        }
                    }
                }
            } else if ("()V".equals(desc) && !"<clinit>".equals(mName) && mm.code().isPresent()) {
                for (CodeElement ce : mm.code().get()) {
                    if (ce instanceof InvokeInstruction inv
                            && "net/minecraft/client/Options".equals(inv.owner().asInternalName())
                            && "setCameraType".equals(inv.name().stringValue())) {
                        camExitMethod = mName;
                        break;
                    }
                }
            } else if ("()Z".equals(desc)
                    && (mm.flags().flagsMask() & ClassFile.ACC_PUBLIC) != 0
                    && (mm.flags().flagsMask() & ClassFile.ACC_STATIC) != 0
                    && !mName.startsWith("lambda$")) {
                camIsActiveMethod = mName;
            } else if ("(I)V".equals(desc)
                    && (mm.flags().flagsMask() & ClassFile.ACC_PUBLIC) != 0
                    && (mm.flags().flagsMask() & ClassFile.ACC_STATIC) != 0
                    && !mName.startsWith("lambda$")) {
                camZoomStepMethod = mName;
            } else if (desc.startsWith("(F)" + innerPrefix)) {
                camComputePoseMethod = mName;
                camComputePoseDesc = desc;
            } else if (desc.startsWith("(DDII)" + innerPrefix)) {
                camUnprojectMethod = mName;
                camUnprojectDesc = desc;
                cdCanvasPos = mm.methodTypeSymbol().returnType();
            } else if (desc.startsWith("(FFII)" + innerPrefix)) {
                camProjectMethod = mName;
                cdScreenProj = mm.methodTypeSymbol().returnType();
            } else if ("(FF)Lnet/minecraft/world/phys/Vec3;".equals(desc) && mm.code().isPresent()) {
                boolean saw8 = false;
                boolean saw20 = false;
                for (CodeElement ce : mm.code().get()) {
                    if (ce instanceof InvokeInstruction inv
                            && inv.opcode() == Opcode.INVOKESTATIC
                            && inv.owner().asInternalName().equals(cameraInternal)
                            && inv.typeSymbol().parameterCount() == 0) {
                        camGetFrameSizeMethod = inv.name().stringValue();
                        cdFrameSize = inv.typeSymbol().returnType();
                    } else if (ce instanceof ConstantInstruction ci && ci.constantValue() instanceof Double d) {
                        if (d == 8.0d) {
                            saw8 = true;
                            saw20 = false;
                        } else if (d == 20.0d) {
                            saw20 = true;
                            saw8 = false;
                        }
                    } else if (cdFrameSize != null && ce instanceof InvokeInstruction inv
                            && inv.opcode() == Opcode.INVOKEVIRTUAL
                            && inv.owner().asSymbol().equals(cdFrameSize)
                            && "()F".equals(inv.typeSymbol().descriptorString())) {
                        if (saw8 && frameWidthMethod == null) {
                            frameWidthMethod = inv.name().stringValue();
                            saw8 = false;
                        } else if (saw20 && frameHeightMethod == null) {
                            frameHeightMethod = inv.name().stringValue();
                            saw20 = false;
                        }
                    }
                }
            }
        }

        if (camGetFrameSizeMethod != null && cdFrameSize != null) {
            for (MethodModel mm : camModel.methods()) {
                if (camGetFrameSizeMethod.equals(mm.methodName().stringValue())
                        && mm.methodTypeSymbol().parameterCount() == 0
                        && cdFrameSize.equals(mm.methodTypeSymbol().returnType())
                        && mm.code().isPresent()) {
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof TypeCheckInstruction tci && tci.opcode() == Opcode.INSTANCEOF) {
                            String internal = tci.type().asInternalName();
                            if (internal.startsWith(SAO_PKG_PREFIX)) {
                                screenInternal = internal;
                                break;
                            }
                        }
                    }
                }
            }
        }

        requireNonNull(camEnterMethod, "camEnterMethod");
        requireNonNull(camFovField, "camFovField");
        requireNonNull(camExitMethod, "camExitMethod");
        requireNonNull(camIsActiveMethod, "camIsActiveMethod");
        requireNonNull(camZoomStepMethod, "camZoomStepMethod");
        requireNonNull(camComputePoseMethod, "camComputePoseMethod");
        requireNonNull(camUnprojectMethod, "camUnprojectMethod");
        requireNonNull(camProjectMethod, "camProjectMethod");
        requireNonNull(camGetFrameSizeMethod, "camGetFrameSizeMethod");
        requireNonNull(cdFrameSize, "cdFrameSize");
        requireNonNull(frameWidthMethod, "frameWidthMethod");
        requireNonNull(frameHeightMethod, "frameHeightMethod");
        requireNonNull(screenInternal, "screenInternal");

        byte[] scrBytes = reader.apply(screenInternal + ".class");
        if (scrBytes == null) {
            throw new IllegalStateException("Could not load bytecode for screen class: " + screenInternal);
        }
        ClassModel scrModel = cf.parse(scrBytes);
        ClassDesc cdScreen = ClassDesc.ofInternalName(screenInternal);

        String screenIsOverUiMethod = null;
        String screenUpdateHoverMethod = null;
        String screenCellAtMethod = null;
        String screenDrawButtonMethod = null;

        ClassDesc cdTextbox = null;
        String textboxField1 = null;
        String textboxField2 = null;
        String textboxIsFocusedMethod = null;

        for (MethodModel mm : scrModel.methods()) {
            String mName = mm.methodName().stringValue();
            String desc = mm.methodTypeSymbol().descriptorString();
            if ("(DD)Z".equals(desc) && !mName.startsWith("lambda$")) {
                screenIsOverUiMethod = mName;
            } else if ("(DD)V".equals(desc) && !mName.startsWith("lambda$")) {
                if (!"mouseMoved".equals(mName) || screenUpdateHoverMethod == null) {
                    screenUpdateHoverMethod = mName;
                }
            } else if ("(DD)[I".equals(desc) && !mName.startsWith("lambda$")) {
                screenCellAtMethod = mName;
            } else if (DRAW_BTN_DESC.equals(desc)) {
                screenDrawButtonMethod = mName;
            } else if ("mouseScrolled".equals(mName) && "(DDDD)Z".equals(desc) && mm.code().isPresent()) {
                String lastTbField = null;
                ClassDesc lastTbType = null;
                for (CodeElement ce : mm.code().get()) {
                    if (ce instanceof FieldInstruction fi
                            && fi.opcode() == Opcode.GETFIELD
                            && fi.owner().asInternalName().equals(screenInternal)
                            && fi.typeSymbol().descriptorString().startsWith("L" + SAO_PKG_PREFIX)) {
                        lastTbField = fi.name().stringValue();
                        lastTbType = fi.typeSymbol();
                    } else if (lastTbField != null && ce instanceof InvokeInstruction inv
                            && inv.opcode() == Opcode.INVOKEVIRTUAL
                            && inv.owner().asSymbol().equals(lastTbType)
                            && "()Z".equals(inv.typeSymbol().descriptorString())) {
                        if (textboxField1 == null) {
                            textboxField1 = lastTbField;
                            cdTextbox = lastTbType;
                            textboxIsFocusedMethod = inv.name().stringValue();
                        } else if (textboxField2 == null && !lastTbField.equals(textboxField1)) {
                            textboxField2 = lastTbField;
                        }
                        lastTbField = null;
                    }
                }
            }
        }

        requireNonNull(screenIsOverUiMethod, "screenIsOverUiMethod");
        requireNonNull(screenUpdateHoverMethod, "screenUpdateHoverMethod");
        requireNonNull(screenCellAtMethod, "screenCellAtMethod");
        requireNonNull(screenDrawButtonMethod, "screenDrawButtonMethod");
        requireNonNull(cdTextbox, "cdTextbox");
        requireNonNull(textboxField1, "textboxField1");
        requireNonNull(textboxField2, "textboxField2");
        requireNonNull(textboxIsFocusedMethod, "textboxIsFocusedMethod");

        ClassDesc cdDoc = null;
        String screenDocField = null;
        String screenExportingField = null;
        String screenCompositeField = null;
        String screenSelectedColorField = null;

        for (MethodModel mm : scrModel.methods()) {
            if ("mouseClicked".equals(mm.methodName().stringValue())
                    && "(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z".equals(mm.methodTypeSymbol().descriptorString())
                    && mm.code().isPresent()) {
                boolean afterCellAt = false;
                for (CodeElement ce : mm.code().get()) {
                    if (!afterCellAt) {
                        if (ce instanceof InvokeInstruction inv
                                && inv.opcode() == Opcode.INVOKEVIRTUAL
                                && inv.owner().asInternalName().equals(screenInternal)
                                && inv.name().stringValue().equals(screenCellAtMethod)
                                && "(DD)[I".equals(inv.typeSymbol().descriptorString())) {
                            afterCellAt = true;
                        }
                        continue;
                    }
                    if (ce instanceof FieldInstruction fi && fi.owner().asInternalName().equals(screenInternal)) {
                        String fd = fi.typeSymbol().descriptorString();
                        if (fi.opcode() == Opcode.GETFIELD) {
                            if (screenDocField == null && fd.startsWith("L" + SAO_PKG_PREFIX)) {
                                screenDocField = fi.name().stringValue();
                                cdDoc = fi.typeSymbol();
                            } else if (screenExportingField == null && "Z".equals(fd)) {
                                screenExportingField = fi.name().stringValue();
                            } else if (screenCompositeField == null && "[I".equals(fd)) {
                                screenCompositeField = fi.name().stringValue();
                            }
                        } else if (fi.opcode() == Opcode.PUTFIELD && screenSelectedColorField == null && "I".equals(fd)) {
                            screenSelectedColorField = fi.name().stringValue();
                        }
                    }
                }
            }
        }

        requireNonNull(cdDoc, "cdDoc");
        requireNonNull(screenDocField, "screenDocField");
        requireNonNull(screenExportingField, "screenExportingField");
        requireNonNull(screenCompositeField, "screenCompositeField");
        requireNonNull(screenSelectedColorField, "screenSelectedColorField");

        String docDesc = cdDoc.descriptorString();
        String docInternal = docDesc.substring(1, docDesc.length() - 1);
        String[] docMethods = resolveDocMethods(cf, scrModel, screenCellAtMethod, cdDoc, reader.apply(docInternal + ".class"));
        String docWidthMethod = docMethods[0];
        String docHeightMethod = docMethods[1];
        String docColorsMethod = docMethods[2];
        String docCompositeMethod = docMethods[3];
        String docArgbMethod = docMethods[4];

        // Resolve live client-predicted doc getter: public non-static () -> cdDoc
        String screenGetDocMethod = null;
        String getDocDesc = "()" + docDesc;
        for (MethodModel mm : scrModel.methods()) {
            int flags = mm.flags().flagsMask();
            if ((flags & ClassFile.ACC_PUBLIC) != 0
                    && (flags & ClassFile.ACC_STATIC) == 0
                    && getDocDesc.equals(mm.methodTypeSymbol().descriptorString())) {
                screenGetDocMethod = mm.methodName().stringValue();
                break;
            }
        }

        // Resolve painting screen plain text helper: static (GuiGraphicsExtractor, Component, int, int, int)void
        ClassDesc cdPaintTextHelper = null;
        String paintDrawTextMethod = null;
        String textDrawDesc = "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/network/chat/Component;III)V";
        for (MethodModel mm : scrModel.methods()) {
            if ("extractRenderState".equals(mm.methodName().stringValue())
                    && "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V".equals(mm.methodTypeSymbol().descriptorString())
                    && mm.code().isPresent()) {
                for (CodeElement ce : mm.code().get()) {
                    if (ce instanceof InvokeInstruction inv
                            && inv.opcode() == Opcode.INVOKESTATIC
                            && inv.owner().asInternalName().startsWith(SAO_PKG_PREFIX)
                            && textDrawDesc.equals(inv.typeSymbol().descriptorString())) {
                        cdPaintTextHelper = inv.owner().asSymbol();
                        paintDrawTextMethod = inv.name().stringValue();
                        break;
                    }
                }
            }
            if (paintDrawTextMethod != null) {
                break;
            }
        }

        String easelRendererInternal = findEaselRenderer(cf, classResources, reader, docDesc);
        ClassDesc cdEaselRenderer = easelRendererInternal != null ? ClassDesc.ofInternalName(easelRendererInternal) : null;
        String easelBlockInternal = findEaselBlock(cf, classResources, reader, easelRendererInternal);
        ClassDesc cdEaselBlock = easelBlockInternal != null ? ClassDesc.ofInternalName(easelBlockInternal) : null;
        BlacksmithMappings blacksmith = resolveBlacksmithMappings(cf, classResources, reader);
        MenuInspectMappings menuInspect = resolveMenuInspectMappings(cf, classResources, reader);
        FishingMappings fishing = resolveFishingMappings(cf, classResources, reader);

        return new Mappings(
                cameraInternal,
                screenInternal,
                easelRendererInternal,
                easelBlockInternal,
                cdCamera,
                cdCanvasPos,
                cdScreenProj,
                cdFrameSize,
                cdScreen,
                cdTextbox,
                cdDoc,
                cdEaselRenderer,
                cdEaselBlock,
                camFovField,
                camEnterMethod,
                camExitMethod,
                camIsActiveMethod,
                camZoomStepMethod,
                camUnprojectMethod,
                camProjectMethod,
                camComputePoseMethod,
                camComputePoseDesc,
                camUnprojectDesc,
                camGetFrameSizeMethod,
                frameWidthMethod,
                frameHeightMethod,
                textboxField1,
                textboxField2,
                textboxIsFocusedMethod,
                screenDocField,
                screenGetDocMethod,
                screenExportingField,
                screenCompositeField,
                screenSelectedColorField,
                screenIsOverUiMethod,
                screenUpdateHoverMethod,
                screenCellAtMethod,
                screenDrawButtonMethod,
                docWidthMethod,
                docHeightMethod,
                docColorsMethod,
                docCompositeMethod,
                docArgbMethod,
                cdPaintTextHelper,
                paintDrawTextMethod,
                blacksmith,
                menuInspect,
                fishing);
    }

    private static MenuInspectMappings resolveMenuInspectMappings(
            ClassFile cf,
            List<String> classResources,
            Function<String, byte[]> reader) {
        if (classResources == null) {
            return null;
        }
        try {
            ClassModel menuScrModel = null;
            for (String res : classResources) {
                if (res.contains("$")) {
                    continue;
                }
                byte[] bytes = reader.apply(res);
                if (bytes == null) {
                    continue;
                }
                ClassModel cm = cf.parse(bytes);
                if (cm.superclass().isEmpty()
                        || !"net/minecraft/client/gui/screens/Screen".equals(cm.superclass().get().asInternalName())) {
                    continue;
                }
                boolean rendersMenuEntity = false;
                for (MethodModel mm : cm.methods()) {
                    if (mm.code().isEmpty()) {
                        continue;
                    }
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof InvokeInstruction inv
                                && "net/minecraft/client/gui/screens/inventory/InventoryScreen"
                                        .equals(inv.owner().asInternalName())
                                && "extractEntityInInventoryFollowsMouse".equals(inv.name().stringValue())) {
                            rendersMenuEntity = true;
                            break;
                        }
                    }
                    if (rendersMenuEntity) {
                        break;
                    }
                }
                if (rendersMenuEntity) {
                    menuScrModel = cm;
                    break;
                }
            }
            if (menuScrModel == null) {
                return null;
            }

            String menuScreenInternal = menuScrModel.thisClass().asInternalName();
            ClassDesc cdMenuScreen = ClassDesc.ofInternalName(menuScreenInternal);
            ClassDesc cdMenuPanelBase = null;
            String menuPanelBaseInternal = null;
            String menuLeftBoundsMethod = null;
            ClassDesc cdSoundHelper = null;
            String soundBackMethod = null;

            for (MethodModel mm : menuScrModel.methods()) {
                String mName = mm.methodName().stringValue();
                String desc = mm.methodTypeSymbol().descriptorString();
                int flags = mm.flags().flagsMask();
                boolean isPublic = (flags & ClassFile.ACC_PUBLIC) != 0;
                boolean isStatic = (flags & ClassFile.ACC_STATIC) != 0;

                if (isPublic && !isStatic && "()[I".equals(desc)) {
                    menuLeftBoundsMethod = mName;
                } else if (isPublic && !isStatic
                        && mm.methodTypeSymbol().parameterCount() == 0
                        && desc.startsWith("()L" + SAO_PKG_PREFIX)) {
                    cdMenuPanelBase = mm.methodTypeSymbol().returnType();
                    String d = cdMenuPanelBase.descriptorString();
                    menuPanelBaseInternal = d.substring(1, d.length() - 1);
                } else if ("onClose".equals(mName) && "()V".equals(desc) && mm.code().isPresent()) {
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof InvokeInstruction inv
                                && inv.opcode() == Opcode.INVOKESTATIC
                                && "()V".equals(inv.typeSymbol().descriptorString())
                                && inv.owner().asInternalName().startsWith(SAO_PKG_PREFIX)) {
                            cdSoundHelper = ClassDesc.ofInternalName(inv.owner().asInternalName());
                            soundBackMethod = inv.name().stringValue();
                        }
                    }
                }
            }

            if (menuPanelBaseInternal == null || menuLeftBoundsMethod == null) {
                return null;
            }

            ClassModel itemsPanelModel = null;
            for (String res : classResources) {
                if (res.contains("$")) {
                    continue;
                }
                byte[] bytes = reader.apply(res);
                if (bytes == null) {
                    continue;
                }
                ClassModel cm = cf.parse(bytes);
                if (cm.superclass().isEmpty()
                        || !menuPanelBaseInternal.equals(cm.superclass().get().asInternalName())) {
                    continue;
                }
                boolean hasCardRender = false;
                boolean callsIsBound = false;
                for (MethodModel mm : cm.methods()) {
                    String desc = mm.methodTypeSymbol().descriptorString();
                    if ("(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIIIF)V".equals(desc)
                            && (mm.flags().flagsMask() & ClassFile.ACC_PUBLIC) != 0
                            && mm.code().isPresent()) {
                        hasCardRender = true;
                        for (CodeElement ce : mm.code().get()) {
                            if (ce instanceof InvokeInstruction inv
                                    && "isBound".equals(inv.name().stringValue())
                                    && "(Lnet/minecraft/world/item/ItemStack;)Z"
                                            .equals(inv.typeSymbol().descriptorString())) {
                                callsIsBound = true;
                                break;
                            }
                        }
                    }
                }
                if (hasCardRender && callsIsBound) {
                    itemsPanelModel = cm;
                    break;
                }
            }
            if (itemsPanelModel == null) {
                return null;
            }

            String itemsPanelInternal = itemsPanelModel.thisClass().asInternalName();
            ClassDesc cdItemsPanel = ClassDesc.ofInternalName(itemsPanelInternal);
            String itemsCardRenderMethod = null;
            String itemsCardClickMethod = null;
            String itemsSubModeField1 = null;
            String itemsSubModeField2 = null;
            String itemsListField = null;
            ClassDesc cdItemsList = null;
            String itemsListSelectedMethod = null;
            ClassDesc cdItemEntry = null;
            ClassDesc cdLockedHelper = null;
            String lockedCheckMethod = null;
            ClassDesc cdVanityHelper = null;
            String vanityCheckMethod = null;
            ClassDesc cdCrystalHelper = null;
            String crystalCheckMethod = null;
            String itemsDiscardHeightMethod = null;
            ClassDesc cdCardHelper = null;
            String cardDrawItemCardMethod = null;
            String cardDrawButtonMethod = null;
            String cardHitTestMethod = null;
            ClassDesc cdPanelParentOwner = null;
            String panelParentScreenField = null;
            String soundClickMethod = null;
            String soundCenteredTextMethod = null;

            for (MethodModel mm : itemsPanelModel.methods()) {
                String mName = mm.methodName().stringValue();
                String desc = mm.methodTypeSymbol().descriptorString();
                int flags = mm.flags().flagsMask();
                boolean isPublic = (flags & ClassFile.ACC_PUBLIC) != 0;

                if (isPublic && "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIIIF)V".equals(desc)
                        && mm.code().isPresent()) {
                    itemsCardRenderMethod = mName;
                    int staticStackCheckIdx = 0;
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof FieldInstruction fi
                                && fi.opcode() == Opcode.GETFIELD
                                && itemsPanelInternal.equals(fi.owner().asInternalName())) {
                            String fd = fi.typeSymbol().descriptorString();
                            if ("Z".equals(fd)) {
                                if (itemsSubModeField1 == null) {
                                    itemsSubModeField1 = fi.name().stringValue();
                                } else if (itemsSubModeField2 == null && cdItemEntry != null
                                        && !fi.name().stringValue().equals(itemsSubModeField1)) {
                                    itemsSubModeField2 = fi.name().stringValue();
                                }
                            } else if (itemsListField == null && fd.startsWith("L" + SAO_PKG_PREFIX)) {
                                itemsListField = fi.name().stringValue();
                                cdItemsList = fi.typeSymbol();
                            }
                        } else if (itemsListField != null && itemsListSelectedMethod == null
                                && ce instanceof InvokeInstruction inv
                                && inv.opcode() == Opcode.INVOKEVIRTUAL
                                && inv.owner().asSymbol().equals(cdItemsList)
                                && "()Ljava/lang/Object;".equals(inv.typeSymbol().descriptorString())) {
                            itemsListSelectedMethod = inv.name().stringValue();
                        } else if (itemsListSelectedMethod != null && cdItemEntry == null
                                && ce instanceof TypeCheckInstruction tci
                                && tci.opcode() == Opcode.CHECKCAST
                                && tci.type().asInternalName().startsWith(itemsPanelInternal + "$")) {
                            cdItemEntry = ClassDesc.ofInternalName(tci.type().asInternalName());
                        } else if (ce instanceof InvokeInstruction inv && inv.opcode() == Opcode.INVOKESTATIC) {
                            String owner = inv.owner().asInternalName();
                            String iName = inv.name().stringValue();
                            String iDesc = inv.typeSymbol().descriptorString();
                            if ("(Lnet/minecraft/world/item/ItemStack;)Z".equals(iDesc)
                                    && owner.startsWith(SAO_PKG_PREFIX)
                                    && !owner.equals(itemsPanelInternal)) {
                                if (staticStackCheckIdx == 0) {
                                    cdLockedHelper = ClassDesc.ofInternalName(owner);
                                    lockedCheckMethod = iName;
                                } else if (staticStackCheckIdx == 1) {
                                    cdVanityHelper = ClassDesc.ofInternalName(owner);
                                    vanityCheckMethod = iName;
                                } else if (staticStackCheckIdx == 2) {
                                    cdCrystalHelper = ClassDesc.ofInternalName(owner);
                                    crystalCheckMethod = iName;
                                }
                                staticStackCheckIdx++;
                            } else if ("(Lnet/minecraft/world/item/ItemStack;)I".equals(iDesc)
                                    && itemsPanelInternal.equals(owner)
                                    && itemsDiscardHeightMethod == null) {
                                itemsDiscardHeightMethod = iName;
                            } else if ("(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/item/ItemStack;IIIIFI)I"
                                    .equals(iDesc)) {
                                cdCardHelper = ClassDesc.ofInternalName(owner);
                                cardDrawItemCardMethod = iName;
                            } else if ("(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/network/chat/Component;IIIIIIZF)Z"
                                    .equals(iDesc)) {
                                if (cdCardHelper == null) {
                                    cdCardHelper = ClassDesc.ofInternalName(owner);
                                }
                                cardDrawButtonMethod = iName;
                            }
                        }
                    }
                } else if (isPublic && "(DDI)Z".equals(desc) && mm.code().isPresent()) {
                    itemsCardClickMethod = mName;
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof FieldInstruction fi
                                && fi.opcode() == Opcode.GETFIELD
                                && fi.typeSymbol().equals(cdMenuScreen)) {
                            cdPanelParentOwner = ClassDesc.ofInternalName(fi.owner().asInternalName());
                            panelParentScreenField = fi.name().stringValue();
                        } else if (ce instanceof InvokeInstruction inv && inv.opcode() == Opcode.INVOKESTATIC) {
                            String iDesc = inv.typeSymbol().descriptorString();
                            if ("(IIIIDD)Z".equals(iDesc) && cardHitTestMethod == null) {
                                cardHitTestMethod = inv.name().stringValue();
                            } else if ("()V".equals(iDesc)
                                    && cdSoundHelper != null
                                    && inv.owner().asSymbol().equals(cdSoundHelper)) {
                                // In itemsCardClickMethod, cinhoiusrfvlxuxh()V is the button click chime
                                soundClickMethod = inv.name().stringValue();
                            }
                        }
                    }
                } else if ("(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/item/ItemStack;Ljava/lang/String;IIIIIZF)V"
                        .equals(desc) && mm.code().isPresent()) {
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof InvokeInstruction inv
                                && inv.opcode() == Opcode.INVOKESTATIC
                                && "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/network/chat/Component;III)V"
                                        .equals(inv.typeSymbol().descriptorString())) {
                            if (cdSoundHelper == null) {
                                cdSoundHelper = ClassDesc.ofInternalName(inv.owner().asInternalName());
                            }
                            soundCenteredTextMethod = inv.name().stringValue();
                        }
                    }
                }
            }

            if (itemsCardRenderMethod == null
                    || itemsCardClickMethod == null
                    || itemsListField == null
                    || itemsListSelectedMethod == null
                    || cdItemEntry == null
                    || panelParentScreenField == null
                    || cdCardHelper == null
                    || cardDrawItemCardMethod == null
                    || cardDrawButtonMethod == null
                    || cardHitTestMethod == null
                    || itemsDiscardHeightMethod == null) {
                return null;
            }

            return new MenuInspectMappings(
                    menuScreenInternal,
                    itemsPanelInternal,
                    cdMenuScreen,
                    cdMenuPanelBase,
                    cdItemsPanel,
                    menuLeftBoundsMethod,
                    itemsCardRenderMethod,
                    itemsCardClickMethod,
                    itemsSubModeField1,
                    itemsSubModeField2,
                    itemsListField,
                    cdItemsList,
                    itemsListSelectedMethod,
                    cdItemEntry,
                    cdPanelParentOwner,
                    panelParentScreenField,
                    cdLockedHelper,
                    lockedCheckMethod,
                    cdVanityHelper,
                    vanityCheckMethod,
                    cdCrystalHelper,
                    crystalCheckMethod,
                    itemsDiscardHeightMethod,
                    cdCardHelper,
                    cardDrawItemCardMethod,
                    cardDrawButtonMethod,
                    cardHitTestMethod,
                    cdSoundHelper,
                    soundClickMethod,
                    soundBackMethod,
                    soundCenteredTextMethod);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static FishingMappings resolveFishingMappings(
            ClassFile cf,
            List<String> classResources,
            Function<String, byte[]> reader) {
        if (classResources == null) {
            return null;
        }
        try {
            ClassModel mgrModel = null;
            for (String res : classResources) {
                if (res.contains("$")) {
                    continue;
                }
                byte[] bytes = reader.apply(res);
                if (bytes == null) {
                    continue;
                }
                ClassModel cm = cf.parse(bytes);
                boolean hasMovement = false;
                boolean hasGuiLayers = false;
                boolean hasFishingHook = false;
                for (MethodModel mm : cm.methods()) {
                    String mName = mm.methodName().stringValue();
                    String desc = mm.methodTypeSymbol().descriptorString();
                    if ("onMovementInput".equals(mName)
                            && "(Lnet/neoforged/neoforge/client/event/MovementInputUpdateEvent;)V".equals(desc)) {
                        hasMovement = true;
                    } else if ("registerGuiLayers".equals(mName)
                            && "(Lnet/neoforged/neoforge/client/event/RegisterGuiLayersEvent;)V".equals(desc)) {
                        hasGuiLayers = true;
                    } else if (desc.contains("net/minecraft/world/entity/projectile/FishingHook")) {
                        hasFishingHook = true;
                    }
                    if (!hasFishingHook && mm.code().isPresent()) {
                        for (CodeElement ce : mm.code().get()) {
                            if (ce instanceof FieldInstruction fi
                                    && "net/minecraft/world/entity/projectile/FishingHook"
                                            .equals(fi.typeSymbol().descriptorString().replaceFirst("^L|;$", ""))) {
                                hasFishingHook = true;
                                break;
                            }
                        }
                    }
                }
                if (hasMovement && hasGuiLayers && hasFishingHook) {
                    mgrModel = cm;
                    break;
                }
            }
            if (mgrModel == null) {
                return null;
            }

            String managerInternal = mgrModel.thisClass().asInternalName();
            ClassDesc cdManager = ClassDesc.ofInternalName(managerInternal);
            String entryPrefix = "L" + managerInternal + "$";

            String hudRenderMethod = null;
            String isFightingNoArgMethod = null;
            String getEntryByIdMethod = null;
            String cutHoldTicksField = null;
            String onEventPacketMethod = null;
            String eventPacketInternal = null;
            ClassDesc cdEventPacket = null;
            ClassDesc cdEventKindEnum = null;
            ClassDesc cdEntry = null;
            ClassDesc cdTextHelper = null;
            String centeredTextMethod = null;

            for (MethodModel mm : mgrModel.methods()) {
                String mName = mm.methodName().stringValue();
                String desc = mm.methodTypeSymbol().descriptorString();
                int flags = mm.flags().flagsMask();
                boolean isStatic = (flags & ClassFile.ACC_STATIC) != 0;
                boolean isPublic = (flags & ClassFile.ACC_PUBLIC) != 0;

                if (isStatic
                        && "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"
                                .equals(desc)) {
                    hudRenderMethod = mName;
                    if (mm.code().isPresent()) {
                        String lastStaticIntField = null;
                        for (CodeElement ce : mm.code().get()) {
                            if (ce instanceof InvokeInstruction inv
                                    && inv.opcode() == Opcode.INVOKESTATIC) {
                                String iOwner = inv.owner().asInternalName();
                                String iDesc = inv.typeSymbol().descriptorString();
                                if (isFightingNoArgMethod == null
                                        && managerInternal.equals(iOwner)
                                        && "()Z".equals(iDesc)) {
                                    isFightingNoArgMethod = inv.name().stringValue();
                                } else if (centeredTextMethod == null
                                        && "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/network/chat/Component;III)V"
                                                .equals(iDesc)) {
                                    cdTextHelper = ClassDesc.ofInternalName(iOwner);
                                    centeredTextMethod = inv.name().stringValue();
                                }
                            } else if (ce instanceof FieldInstruction fi
                                    && fi.opcode() == Opcode.GETSTATIC
                                    && managerInternal.equals(fi.owner().asInternalName())
                                    && "I".equals(fi.typeSymbol().descriptorString())) {
                                lastStaticIntField = fi.name().stringValue();
                            } else if (cutHoldTicksField == null
                                    && lastStaticIntField != null
                                    && ce instanceof ConstantInstruction ci
                                    && ci.constantValue() instanceof Float f
                                    && Math.abs(f - 16.0f) < 0.001f) {
                                cutHoldTicksField = lastStaticIntField;
                            }
                        }
                    }
                } else if (isPublic && isStatic
                        && desc.startsWith("(I)" + entryPrefix)
                        && desc.endsWith(";")) {
                    getEntryByIdMethod = mName;
                    cdEntry = mm.methodTypeSymbol().returnType();
                } else if (isStatic && !isPublic
                        && mm.methodTypeSymbol().parameterCount() == 1
                        && desc.startsWith("(L" + SAO_PKG_PREFIX)
                        && desc.endsWith(";)V")
                        && mm.code().isPresent()) {
                    String paramDesc = mm.methodTypeSymbol().parameterType(0).descriptorString();
                    String paramInternal = paramDesc.substring(1, paramDesc.length() - 1);
                    boolean sawAngler = false;
                    boolean sawKind = false;
                    ClassDesc foundKind = null;
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof InvokeInstruction inv
                                && paramInternal.equals(inv.owner().asInternalName())) {
                            String invName = inv.name().stringValue();
                            if ("angler".equals(invName) && "()I".equals(inv.typeSymbol().descriptorString())) {
                                sawAngler = true;
                            } else if ("kind".equals(invName)
                                    && inv.typeSymbol().parameterCount() == 0) {
                                sawKind = true;
                                foundKind = inv.typeSymbol().returnType();
                            }
                        }
                    }
                    if (sawAngler && sawKind && foundKind != null) {
                        onEventPacketMethod = mName;
                        eventPacketInternal = paramInternal;
                        cdEventPacket = mm.methodTypeSymbol().parameterType(0);
                        cdEventKindEnum = foundKind;
                    }
                }
            }

            if (hudRenderMethod == null
                    || isFightingNoArgMethod == null
                    || getEntryByIdMethod == null
                    || cdEntry == null
                    || cdTextHelper == null
                    || centeredTextMethod == null) {
                return null;
            }

            String entryInternal = cdEntry.descriptorString();
            entryInternal = entryInternal.substring(1, entryInternal.length() - 1);
            byte[] entryBytes = reader.apply(entryInternal + ".class");
            if (entryBytes == null) {
                return null;
            }
            ClassModel entryModel = cf.parse(entryBytes);

            String entryPacketField = null;
            ClassDesc cdStatePacket = null;
            String entryNibblePulseMethod = null;

            for (var fm : entryModel.fields()) {
                String fd = fm.fieldTypeSymbol().descriptorString();
                if ((fm.flags().flagsMask() & ClassFile.ACC_STATIC) == 0
                        && fd.startsWith("L" + SAO_PKG_PREFIX)
                        && fd.endsWith(";")) {
                    String candInternal = fd.substring(1, fd.length() - 1);
                    byte[] candBytes = reader.apply(candInternal + ".class");
                    if (candBytes == null) {
                        continue;
                    }
                    ClassModel candModel = cf.parse(candBytes);
                    boolean hasTension = false;
                    boolean hasStrain = false;
                    boolean hasStamina = false;
                    for (MethodModel cm : candModel.methods()) {
                        String mn = cm.methodName().stringValue();
                        String md = cm.methodTypeSymbol().descriptorString();
                        if ("tension".equals(mn) && "()F".equals(md)) hasTension = true;
                        else if ("strain".equals(mn) && "()F".equals(md)) hasStrain = true;
                        else if ("stamina".equals(mn) && "()F".equals(md)) hasStamina = true;
                    }
                    if (hasTension && hasStrain && hasStamina) {
                        entryPacketField = fm.fieldName().stringValue();
                        cdStatePacket = fm.fieldTypeSymbol();
                        break;
                    }
                }
            }
            if (entryPacketField == null || cdStatePacket == null) {
                return null;
            }

            for (MethodModel em : entryModel.methods()) {
                if ((em.flags().flagsMask() & ClassFile.ACC_STATIC) == 0
                        && "(F)F".equals(em.methodTypeSymbol().descriptorString())
                        && em.code().isPresent()) {
                    for (CodeElement ce : em.code().get()) {
                        if (ce instanceof ConstantInstruction ci
                                && ci.constantValue() instanceof Float f
                                && Math.abs(f - (float) Math.PI) < 0.01f) {
                            entryNibblePulseMethod = em.methodName().stringValue();
                            break;
                        }
                    }
                    if (entryNibblePulseMethod != null) {
                        break;
                    }
                }
            }

            String pktDesc = cdStatePacket.descriptorString();
            String pktInternal = pktDesc.substring(1, pktDesc.length() - 1);
            byte[] pktBytes = reader.apply(pktInternal + ".class");
            if (pktBytes == null) {
                return null;
            }
            ClassModel pktModel = cf.parse(pktBytes);
            ClassDesc cdPhaseEnum = null;
            ClassDesc cdModeEnum = null;
            ClassDesc cdRunEnum = null;
            for (MethodModel pm : pktModel.methods()) {
                String mn = pm.methodName().stringValue();
                if (pm.methodTypeSymbol().parameterCount() != 0) {
                    continue;
                }
                if ("phase".equals(mn)) cdPhaseEnum = pm.methodTypeSymbol().returnType();
                else if ("mode".equals(mn)) cdModeEnum = pm.methodTypeSymbol().returnType();
                else if ("run".equals(mn)) cdRunEnum = pm.methodTypeSymbol().returnType();
            }
            if (cdPhaseEnum == null || cdModeEnum == null || cdRunEnum == null) {
                return null;
            }

            // Double-check event packet record has hook()I, angler()I, rank()I
            if (eventPacketInternal != null) {
                byte[] evBytes = reader.apply(eventPacketInternal + ".class");
                if (evBytes != null) {
                    ClassModel evModel = cf.parse(evBytes);
                    boolean hasHook = false;
                    boolean hasAngler = false;
                    boolean hasRank = false;
                    for (MethodModel em : evModel.methods()) {
                        String mn = em.methodName().stringValue();
                        String md = em.methodTypeSymbol().descriptorString();
                        if ("hook".equals(mn) && "()I".equals(md)) hasHook = true;
                        else if ("angler".equals(mn) && "()I".equals(md)) hasAngler = true;
                        else if ("rank".equals(mn) && "()I".equals(md)) hasRank = true;
                    }
                    if (!hasHook || !hasAngler || !hasRank) {
                        onEventPacketMethod = null;
                        eventPacketInternal = null;
                        cdEventPacket = null;
                        cdEventKindEnum = null;
                    }
                }
            }

            return new FishingMappings(
                    managerInternal,
                    cdManager,
                    hudRenderMethod,
                    isFightingNoArgMethod,
                    getEntryByIdMethod,
                    cutHoldTicksField,
                    onEventPacketMethod,
                    eventPacketInternal,
                    cdEventPacket,
                    cdEventKindEnum,
                    cdEntry,
                    entryPacketField,
                    entryNibblePulseMethod,
                    cdStatePacket,
                    cdPhaseEnum,
                    cdModeEnum,
                    cdRunEnum,
                    cdTextHelper,
                    centeredTextMethod);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static BlacksmithMappings resolveBlacksmithMappings(
            ClassFile cf,
            List<String> classResources,
            Function<String, byte[]> reader) {
        if (classResources == null) {
            return null;
        }
        try {
            ClassModel bsCamModel = null;
            for (String res : classResources) {
                byte[] bytes = reader.apply(res);
                if (bytes == null) {
                    continue;
                }
                ClassModel cm = cf.parse(bytes);
                boolean hasZoom = false;
                boolean hasUnproject = false;
                for (MethodModel mm : cm.methods()) {
                    String desc = mm.methodTypeSymbol().descriptorString();
                    if ("(ZLjava/lang/Float;)V".equals(desc)) {
                        hasZoom = true;
                    } else if ("(DDIIFFF)[F".equals(desc)) {
                        hasUnproject = true;
                    }
                }
                if (hasZoom && hasUnproject) {
                    bsCamModel = cm;
                    break;
                }
            }
            if (bsCamModel == null) {
                return null;
            }

            String bsCameraInternal = bsCamModel.thisClass().asInternalName();
            ClassDesc cdBsCamera = ClassDesc.ofInternalName(bsCameraInternal);
            String innerPrefix = "L" + bsCameraInternal + "$";

            String camEnterMethod = null;
            String camEnterDesc = null;
            String camExitMethod = null;
            String camIsActiveMethod = null;
            String camZoomMethod = null;
            String camTargetZoomField = null;
            String camTargetPanXField = null;
            String camPoseMethod = null;
            String camPoseDesc = null;
            ClassDesc cdBsPose = null;
            String camIsFlippedMethod = null;
            String camActivePosMethod = null;
            String camBladeTransformMethod = null;
            String camLocalToWorldMethod = null;
            String camProjectLocalMethod = null;
            ClassDesc cdBsScreenProj = null;

            for (MethodModel mm : bsCamModel.methods()) {
                String mName = mm.methodName().stringValue();
                String desc = mm.methodTypeSymbol().descriptorString();
                int flags = mm.flags().flagsMask();
                boolean isStatic = (flags & ClassFile.ACC_STATIC) != 0;
                boolean isPublic = (flags & ClassFile.ACC_PUBLIC) != 0;
                if (!isStatic) {
                    continue;
                }

                if (isPublic && desc.startsWith("(Lnet/minecraft/core/BlockPos;L" + SAO_PKG_PREFIX) && desc.endsWith(";)V")) {
                    camEnterMethod = mName;
                    camEnterDesc = desc;
                } else if (isPublic && "()Lnet/minecraft/core/BlockPos;".equals(desc) && camActivePosMethod == null) {
                    camActivePosMethod = mName;
                } else if (isPublic && "(Lnet/minecraft/core/BlockPos;)Z".equals(desc) && camIsFlippedMethod == null) {
                    camIsFlippedMethod = mName;
                } else if (isPublic && "(FFFFFFZ)[F".equals(desc) && camBladeTransformMethod == null && mm.code().isPresent()) {
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof ConstantInstruction ci
                                && ci.constantValue() instanceof Float f
                                && Math.abs(f - 0.7f) < 0.01f) {
                            camBladeTransformMethod = mName;
                            break;
                        }
                    }
                } else if (isPublic && "(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;DDD)Lnet/minecraft/world/phys/Vec3;".equals(desc)
                        && camLocalToWorldMethod == null) {
                    camLocalToWorldMethod = mName;
                } else if (isPublic && desc.startsWith("(FFFII)" + innerPrefix) && camProjectLocalMethod == null) {
                    camProjectLocalMethod = mName;
                    cdBsScreenProj = mm.methodTypeSymbol().returnType();
                } else if (isPublic && "()V".equals(desc) && mm.code().isPresent()) {
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof InvokeInstruction inv
                                && "net/minecraft/client/Options".equals(inv.owner().asInternalName())
                                && "setCameraType".equals(inv.name().stringValue())) {
                            camExitMethod = mName;
                            break;
                        }
                    }
                } else if (isPublic && "()Z".equals(desc) && mm.code().isPresent()) {
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof FieldInstruction fi
                                && fi.opcode() == Opcode.GETSTATIC
                                && fi.owner().asInternalName().equals(bsCameraInternal)
                                && "Lnet/minecraft/core/BlockPos;".equals(fi.typeSymbol().descriptorString())) {
                            camIsActiveMethod = mName;
                            break;
                        }
                    }
                } else if (isPublic && "(ZLjava/lang/Float;)V".equals(desc) && mm.code().isPresent()) {
                    camZoomMethod = mName;
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof FieldInstruction fi
                                && fi.owner().asInternalName().equals(bsCameraInternal)
                                && "F".equals(fi.typeSymbol().descriptorString())) {
                            if (fi.opcode() == Opcode.GETSTATIC && camTargetZoomField == null) {
                                camTargetZoomField = fi.name().stringValue();
                            } else if (fi.opcode() == Opcode.PUTSTATIC
                                    && camTargetZoomField != null
                                    && !fi.name().stringValue().equals(camTargetZoomField)) {
                                camTargetPanXField = fi.name().stringValue();
                            }
                        }
                    }
                } else if (isPublic && desc.startsWith("(F)" + innerPrefix)) {
                    camPoseMethod = mName;
                    camPoseDesc = desc;
                    cdBsPose = mm.methodTypeSymbol().returnType();
                }
            }

            if (cdBsPose == null || camZoomMethod == null || camIsActiveMethod == null) {
                return null;
            }

            String camBasePoseMethod = null;
            String camBasePoseDesc = "()" + cdBsPose.descriptorString();
            for (MethodModel mm : bsCamModel.methods()) {
                if ((mm.flags().flagsMask() & ClassFile.ACC_STATIC) != 0
                        && camBasePoseDesc.equals(mm.methodTypeSymbol().descriptorString())) {
                    camBasePoseMethod = mm.methodName().stringValue();
                    break;
                }
            }

            ClassModel bsScrModel = null;
            for (String res : classResources) {
                byte[] bytes = reader.apply(res);
                if (bytes == null) {
                    continue;
                }
                ClassModel cm = cf.parse(bytes);
                if (cm.superclass().isEmpty()
                        || !"net/minecraft/client/gui/screens/Screen".equals(cm.superclass().get().asInternalName())) {
                    continue;
                }
                boolean callsBsZoom = false;
                for (MethodModel mm : cm.methods()) {
                    if (mm.code().isEmpty()) {
                        continue;
                    }
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof InvokeInstruction inv
                                && inv.opcode() == Opcode.INVOKESTATIC
                                && inv.owner().asInternalName().equals(bsCameraInternal)
                                && "(ZLjava/lang/Float;)V".equals(inv.typeSymbol().descriptorString())) {
                            callsBsZoom = true;
                            break;
                        }
                    }
                    if (callsBsZoom) {
                        break;
                    }
                }
                if (callsBsZoom) {
                    bsScrModel = cm;
                    break;
                }
            }
            if (bsScrModel == null) {
                return null;
            }

            String bsScreenInternal = bsScrModel.thisClass().asInternalName();
            ClassDesc cdBsScreen = ClassDesc.ofInternalName(bsScreenInternal);
            String scrInnerPrefix = "L" + bsScreenInternal + "$";
            String screenStageField = null;
            ClassDesc cdBsStage = null;
            String screenNamingField = null;
            String screenHiltRenderMethod = null;
            String screenHiltRenderDesc = null;
            String screenStageMethod = null;

            for (MethodModel mm : bsScrModel.methods()) {
                String mName = mm.methodName().stringValue();
                String desc = mm.methodTypeSymbol().descriptorString();
                if ("mouseClicked".equals(mName)
                        && "(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z".equals(desc)
                        && mm.code().isPresent()) {
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof FieldInstruction fi
                                && fi.opcode() == Opcode.GETFIELD
                                && fi.owner().asInternalName().equals(bsScreenInternal)) {
                            String fd = fi.typeSymbol().descriptorString();
                            if (screenStageField == null && fd.startsWith(scrInnerPrefix)) {
                                screenStageField = fi.name().stringValue();
                                cdBsStage = fi.typeSymbol();
                                break;
                            }
                        }
                    }
                } else if ("charTyped".equals(mName)
                        && "(Lnet/minecraft/client/input/CharacterEvent;)Z".equals(desc)
                        && mm.code().isPresent()) {
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof FieldInstruction fi
                                && fi.opcode() == Opcode.GETFIELD
                                && fi.owner().asInternalName().equals(bsScreenInternal)
                                && "Z".equals(fi.typeSymbol().descriptorString())) {
                            screenNamingField = fi.name().stringValue();
                            break;
                        }
                    }
                } else if (desc.startsWith("(Lnet/minecraft/client/gui/GuiGraphicsExtractor;L" + SAO_PKG_PREFIX)
                        && desc.endsWith(";FF)V")
                        && mm.code().isPresent()) {
                    boolean callsItem = false;
                    boolean hasScale34 = false;
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof InvokeInstruction inv
                                && "net/minecraft/client/gui/GuiGraphicsExtractor".equals(inv.owner().asInternalName())
                                && "item".equals(inv.name().stringValue())) {
                            callsItem = true;
                        } else if (ce instanceof ConstantInstruction ci
                                && ci.constantValue() instanceof Float f
                                && Math.abs(f - 3.4f) < 0.01f) {
                            hasScale34 = true;
                        }
                    }
                    if (callsItem && hasScale34) {
                        screenHiltRenderMethod = mName;
                        screenHiltRenderDesc = desc;
                    }
                }
            }
            if (cdBsStage != null) {
                String stageGetterDesc = "()" + cdBsStage.descriptorString();
                for (MethodModel mm : bsScrModel.methods()) {
                    int flags = mm.flags().flagsMask();
                    if ((flags & ClassFile.ACC_STATIC) == 0
                            && stageGetterDesc.equals(mm.methodTypeSymbol().descriptorString())) {
                        screenStageMethod = mm.methodName().stringValue();
                        break;
                    }
                }
            }

            // Locate SpecialModelRenderer for forged blades (lfbihcephicehyqk)
            String bladeRendererInternal = null;
            ClassDesc cdBladeRenderer = null;
            String bladeExtentsMethod = null;
            String bladeExtentsDesc = null;
            String bladeSubmitMethod = null;
            String bladeSubmitDesc = null;
            ClassDesc cdBladeComponent = null;
            ClassDesc cdBladeMesh = null;
            String bladeMeshMethod = null;
            String bladeMeshDesc = null;
            String bladeSubmitQuadsMethod = null;
            String bladeSubmitQuadsDesc = null;
            String bladeDataCompOwner = null;
            String bladeDataCompField = null;

            for (String res : classResources) {
                if (res.contains("$")) {
                    continue;
                }
                byte[] bytes = reader.apply(res);
                if (bytes == null) {
                    continue;
                }
                ClassModel cm = cf.parse(bytes);
                boolean isSpecialRenderer = false;
                for (var iface : cm.interfaces()) {
                    if ("net/minecraft/client/renderer/special/SpecialModelRenderer".equals(iface.asInternalName())) {
                        isSpecialRenderer = true;
                        break;
                    }
                }
                if (!isSpecialRenderer) {
                    continue;
                }
                String extM = null;
                String extD = null;
                String subM = null;
                String subD = null;
                ClassDesc compCd = null;
                ClassDesc meshCd = null;
                String meshM = null;
                String meshD = null;
                String subQuadsM = null;
                String subQuadsD = null;
                for (MethodModel mm : cm.methods()) {
                    String mName = mm.methodName().stringValue();
                    String desc = mm.methodTypeSymbol().descriptorString();
                    int flags = mm.flags().flagsMask();
                    if ((flags & ClassFile.ACC_PUBLIC) != 0
                            && (flags & ClassFile.ACC_STATIC) != 0
                            && desc.startsWith("(L" + SAO_PKG_PREFIX)
                            && desc.endsWith(";)[Lorg/joml/Vector3fc;")) {
                        extM = mName;
                        extD = desc;
                        compCd = mm.methodTypeSymbol().parameterType(0);
                    } else if ((flags & ClassFile.ACC_PUBLIC) != 0
                            && (flags & ClassFile.ACC_STATIC) != 0
                            && mm.methodTypeSymbol().parameterCount() == 1
                            && desc.startsWith("(L" + SAO_PKG_PREFIX)
                            && mm.methodTypeSymbol().returnType().descriptorString().startsWith("L" + SAO_PKG_PREFIX)) {
                        meshM = mName;
                        meshD = desc;
                        meshCd = mm.methodTypeSymbol().returnType();
                    } else if ((flags & ClassFile.ACC_PUBLIC) != 0
                            && (flags & ClassFile.ACC_STATIC) != 0
                            && desc.startsWith("(Lnet/minecraft/client/renderer/SubmitNodeCollector;Lcom/mojang/blaze3d/vertex/PoseStack;Ljava/util/List;L" + SAO_PKG_PREFIX)
                            && desc.endsWith(";III)V")) {
                        subQuadsM = mName;
                        subQuadsD = desc;
                    } else if ((flags & ClassFile.ACC_PUBLIC) != 0
                            && (flags & ClassFile.ACC_STATIC) == 0
                            && desc.startsWith("(L" + SAO_PKG_PREFIX)
                            && desc.endsWith(";Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IIZI)V")) {
                        subM = mName;
                        subD = desc;
                    }
                }
                if (extM != null && subM != null) {
                    bladeRendererInternal = cm.thisClass().asInternalName();
                    cdBladeRenderer = ClassDesc.ofInternalName(bladeRendererInternal);
                    bladeExtentsMethod = extM;
                    bladeExtentsDesc = extD;
                    bladeSubmitMethod = subM;
                    bladeSubmitDesc = subD;
                    cdBladeComponent = compCd;
                    cdBladeMesh = meshCd;
                    bladeMeshMethod = meshM;
                    bladeMeshDesc = meshD;
                    bladeSubmitQuadsMethod = subQuadsM;
                    bladeSubmitQuadsDesc = subQuadsD;
                    if (compCd != null) {
                        String stackToCompDesc = "(Lnet/minecraft/world/item/ItemStack;)" + compCd.descriptorString();
                        for (MethodModel rmm : cm.methods()) {
                            if (stackToCompDesc.equals(rmm.methodTypeSymbol().descriptorString())
                                    && rmm.code().isPresent()) {
                                for (CodeElement rce : rmm.code().get()) {
                                    if (rce instanceof FieldInstruction rfi
                                            && rfi.opcode() == Opcode.GETSTATIC
                                            && "Ljava/util/function/Supplier;".equals(rfi.typeSymbol().descriptorString())) {
                                        bladeDataCompOwner = rfi.owner().asInternalName();
                                        bladeDataCompField = rfi.name().stringValue();
                                        break;
                                    }
                                }
                            }
                        }
                    }
                    break;
                }
            }

            // Locate 3D anvil weapon custom geometry renderer (qdqjqrxssjaiebna)
            String anvilRendererInternal = null;
            ClassDesc cdAnvilRenderer = null;
            String anvilWeaponMethod = null;
            String anvilWeaponDesc = null;
            String anvilLocalMeshMethod = null;
            String anvilShimmerMethod = null;
            String anvilShimmerDesc = null;
            ClassDesc cdBladeQuad = null;
            ClassModel anvilModel = null;

            if (bladeRendererInternal != null && bladeSubmitQuadsMethod != null && bladeSubmitQuadsDesc != null) {
                for (String res : classResources) {
                    if (res.contains("$")) {
                        continue;
                    }
                    byte[] bytes = reader.apply(res);
                    if (bytes == null) {
                        continue;
                    }
                    ClassModel cm = cf.parse(bytes);
                    boolean hasSubmitEvent = false;
                    for (MethodModel mm : cm.methods()) {
                        if ("(Lnet/neoforged/neoforge/client/event/SubmitCustomGeometryEvent;)V"
                                .equals(mm.methodTypeSymbol().descriptorString())) {
                            hasSubmitEvent = true;
                            break;
                        }
                    }
                    if (!hasSubmitEvent) {
                        continue;
                    }
                    String clsInternal = cm.thisClass().asInternalName();
                    String foundWeaponM = null;
                    String foundWeaponD = null;
                    String foundLocalMeshM = null;
                    String foundShimmerM = null;
                    String foundShimmerD = null;
                    ClassDesc foundQuadCd = null;

                    for (MethodModel mm : cm.methods()) {
                        String mName = mm.methodName().stringValue();
                        String desc = mm.methodTypeSymbol().descriptorString();
                        if (desc.startsWith("(Lnet/neoforged/neoforge/client/event/SubmitCustomGeometryEvent;")
                                && desc.endsWith(";JFFFLnet/minecraft/world/phys/Vec3;F)V")) {
                            foundShimmerM = mName;
                            foundShimmerD = desc;
                        }
                        if (mm.code().isEmpty()) {
                            continue;
                        }
                        boolean callsBladeSubmitQuads = false;
                        String localMeshCandidate = null;
                        ClassDesc quadCandidate = null;
                        for (CodeElement ce : mm.code().get()) {
                            if (ce instanceof InvokeInstruction inv) {
                                String owner = inv.owner().asInternalName();
                                String iName = inv.name().stringValue();
                                String iDesc = inv.typeSymbol().descriptorString();
                                if (inv.opcode() == Opcode.INVOKESTATIC
                                        && bladeRendererInternal.equals(owner)
                                        && bladeSubmitQuadsMethod.equals(iName)
                                        && bladeSubmitQuadsDesc.equals(iDesc)) {
                                    callsBladeSubmitQuads = true;
                                } else if (inv.opcode() == Opcode.INVOKESTATIC
                                        && clsInternal.equals(owner)
                                        && bladeMeshDesc != null
                                        && bladeMeshDesc.equals(iDesc)) {
                                    localMeshCandidate = iName;
                                } else if (inv.opcode() == Opcode.INVOKEVIRTUAL
                                        && "xyz".equals(iName)
                                        && "()[F".equals(iDesc)
                                        && owner.startsWith(SAO_PKG_PREFIX)) {
                                    quadCandidate = ClassDesc.ofInternalName(owner);
                                }
                            }
                        }
                        if (callsBladeSubmitQuads) {
                            foundWeaponM = mName;
                            foundWeaponD = desc;
                            foundLocalMeshM = localMeshCandidate;
                            foundQuadCd = quadCandidate;
                        }
                    }

                    if (foundWeaponM != null && foundQuadCd != null) {
                        anvilRendererInternal = clsInternal;
                        cdAnvilRenderer = ClassDesc.ofInternalName(clsInternal);
                        anvilWeaponMethod = foundWeaponM;
                        anvilWeaponDesc = foundWeaponD;
                        anvilLocalMeshMethod = foundLocalMeshM;
                        anvilShimmerMethod = foundShimmerM;
                        anvilShimmerDesc = foundShimmerD;
                        cdBladeQuad = foundQuadCd;
                        anvilModel = cm;
                        break;
                    }
                }
            }

            // Resolve 3D Blade Overlay symbols from anvilModel & cdForgeClientState
            ClassDesc cdAnvilEntry = null;
            String entryPosField = null;
            String entryPlayerIdField = null;
            ClassDesc cdSession = null;
            String sessionBuildBladeMethod = null;
            String sessionTemplateMethod = null;
            ClassDesc cdTemplate = null;
            ClassDesc cdSection = null;
            ClassDesc cdGridBuilder = null;
            String gridBuildMethod = null;
            ClassDesc cdBladeGrid = null;
            ClassDesc cdForgeClientState = null;
            String forgeRowsField = null;
            String forgeColsField = null;
            String forgeC0Field = null;
            String forgeCellsField = null;
            String forgeShadesField = null;
            String forgeInlaysField = null;
            String customGeomRenderMethod = "render";

            if (anvilModel != null && anvilWeaponDesc != null) {
                var weaponMtd = java.lang.constant.MethodTypeDesc.ofDescriptor(anvilWeaponDesc);
                if (weaponMtd.parameterCount() >= 4) {
                    cdAnvilEntry = weaponMtd.parameterType(1);
                    cdSession = weaponMtd.parameterType(3);
                }
                String forgeSyncMethod = null;
                String forgeMarksMethod = null;

                for (MethodModel mm : anvilModel.methods()) {
                    String mName = mm.methodName().stringValue();
                    String desc = mm.methodTypeSymbol().descriptorString();
                    if (mm.code().isEmpty()) {
                        continue;
                    }

                    // Extract customGeomRenderMethod & cdSection from all methods in anvilModel
                    boolean sawTemplateGuide = false;
                    String lastEntryIntField = null;
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof InvokeDynamicInstruction idi) {
                            if ("Lnet/minecraft/client/renderer/SubmitNodeCollector$CustomGeometryRenderer;"
                                    .equals(idi.typeSymbol().returnType().descriptorString())) {
                                customGeomRenderMethod = idi.name().stringValue();
                            }
                        } else if (ce instanceof FieldInstruction fi && fi.opcode() == Opcode.GETFIELD) {
                            if (cdAnvilEntry != null && fi.owner().asSymbol().equals(cdAnvilEntry)) {
                                String fd = fi.typeSymbol().descriptorString();
                                if ("Lnet/minecraft/core/BlockPos;".equals(fd) && entryPosField == null) {
                                    entryPosField = fi.name().stringValue();
                                } else if ("I".equals(fd)) {
                                    lastEntryIntField = fi.name().stringValue();
                                }
                            }
                        } else if (ce instanceof InvokeInstruction inv) {
                            if ("getId".equals(inv.name().stringValue())
                                    && "()I".equals(inv.typeSymbol().descriptorString())
                                    && lastEntryIntField != null
                                    && entryPlayerIdField == null) {
                                entryPlayerIdField = lastEntryIntField;
                            }
                            if ("guide".equals(inv.name().stringValue())
                                    && "()Ljava/util/List;".equals(inv.typeSymbol().descriptorString())
                                    && inv.owner().asInternalName().startsWith(SAO_PKG_PREFIX)) {
                                sawTemplateGuide = true;
                            }
                        } else if (sawTemplateGuide && cdSection == null
                                && ce instanceof TypeCheckInstruction tci
                                && tci.opcode() == Opcode.CHECKCAST
                                && tci.type().asInternalName().startsWith(SAO_PKG_PREFIX)) {
                            cdSection = ClassDesc.ofInternalName(tci.type().asInternalName());
                        }
                    }

                    if (mName.equals(anvilWeaponMethod) && desc.equals(anvilWeaponDesc) && cdSession != null) {
                        for (CodeElement ce : mm.code().get()) {
                            if (ce instanceof InvokeInstruction inv
                                    && inv.opcode() == Opcode.INVOKEVIRTUAL
                                    && inv.owner().asSymbol().equals(cdSession)) {
                                if (inv.typeSymbol().parameterCount() == 1
                                        && "J".equals(inv.typeSymbol().parameterType(0).descriptorString())
                                        && inv.typeSymbol().returnType().equals(cdBladeComponent)) {
                                    sessionBuildBladeMethod = inv.name().stringValue();
                                } else if (inv.typeSymbol().parameterCount() == 0
                                        && inv.typeSymbol().returnType().descriptorString().startsWith("L" + SAO_PKG_PREFIX)) {
                                    sessionTemplateMethod = inv.name().stringValue();
                                    cdTemplate = inv.typeSymbol().returnType();
                                }
                            }
                        }
                    } else if (anvilLocalMeshMethod != null
                            && mName.equals(anvilLocalMeshMethod)
                            && bladeMeshDesc != null
                            && bladeMeshDesc.equals(desc)) {
                        for (CodeElement ce : mm.code().get()) {
                            if (ce instanceof InvokeInstruction inv
                                    && inv.opcode() == Opcode.INVOKESTATIC
                                    && inv.owner().asInternalName().startsWith(SAO_PKG_PREFIX)) {
                                var it = inv.typeSymbol();
                                if (cdGridBuilder == null
                                        && it.parameterCount() == 1
                                        && it.parameterType(0).equals(cdBladeComponent)
                                        && it.returnType().descriptorString().startsWith("L" + SAO_PKG_PREFIX)) {
                                    cdGridBuilder = ClassDesc.ofInternalName(inv.owner().asInternalName());
                                    gridBuildMethod = inv.name().stringValue();
                                    cdBladeGrid = it.returnType();
                                } else if (cdBladeGrid != null
                                        && cdForgeClientState == null
                                        && it.parameterCount() == 1
                                        && it.parameterType(0).equals(cdBladeGrid)
                                        && "V".equals(it.returnType().descriptorString())) {
                                    cdForgeClientState = ClassDesc.ofInternalName(inv.owner().asInternalName());
                                    forgeSyncMethod = inv.name().stringValue();
                                } else if (cdForgeClientState != null
                                        && forgeMarksMethod == null
                                        && inv.owner().asSymbol().equals(cdForgeClientState)
                                        && it.parameterCount() == 0
                                        && it.returnType().descriptorString().startsWith("L" + SAO_PKG_PREFIX)) {
                                    forgeMarksMethod = inv.name().stringValue();
                                }
                            }
                        }
                    }
                }

                if (cdForgeClientState != null) {
                    String fcsDesc = cdForgeClientState.descriptorString();
                    String fcsInternal = fcsDesc.substring(1, fcsDesc.length() - 1);
                    byte[] fcsBytes = reader.apply(fcsInternal + ".class");
                    if (fcsBytes != null) {
                        ClassModel fcsModel = cf.parse(fcsBytes);
                        String syncDesc = cdBladeGrid != null ? "(" + cdBladeGrid.descriptorString() + ")V" : null;
                        for (MethodModel mm : fcsModel.methods()) {
                            if (mm.code().isEmpty()) {
                                continue;
                            }
                            String mName = mm.methodName().stringValue();
                            String desc = mm.methodTypeSymbol().descriptorString();
                            if (forgeMarksMethod != null && forgeMarksMethod.equals(mName)
                                    && mm.methodTypeSymbol().parameterCount() == 0
                                    && desc.startsWith("()L" + SAO_PKG_PREFIX)) {
                                for (CodeElement ce : mm.code().get()) {
                                    if (ce instanceof FieldInstruction fi
                                            && fi.opcode() == Opcode.GETSTATIC
                                            && fcsInternal.equals(fi.owner().asInternalName())) {
                                        String fd = fi.typeSymbol().descriptorString();
                                        String fn = fi.name().stringValue();
                                        if ("I".equals(fd)) {
                                            if (forgeRowsField == null) {
                                                forgeRowsField = fn;
                                            } else if (forgeColsField == null && !fn.equals(forgeRowsField)) {
                                                forgeColsField = fn;
                                            }
                                        } else if ("[B".equals(fd)) {
                                            if (forgeCellsField == null) {
                                                forgeCellsField = fn;
                                            } else if (forgeShadesField == null && !fn.equals(forgeCellsField)) {
                                                forgeShadesField = fn;
                                            } else if (forgeInlaysField == null
                                                    && !fn.equals(forgeCellsField)
                                                    && !fn.equals(forgeShadesField)) {
                                                forgeInlaysField = fn;
                                            }
                                        }
                                    }
                                }
                            } else if (forgeSyncMethod != null && forgeSyncMethod.equals(mName)
                                    && syncDesc != null && syncDesc.equals(desc)) {
                                for (CodeElement ce : mm.code().get()) {
                                    if (ce instanceof FieldInstruction fi
                                            && fi.opcode() == Opcode.GETSTATIC
                                            && fcsInternal.equals(fi.owner().asInternalName())
                                            && "F".equals(fi.typeSymbol().descriptorString())) {
                                        forgeC0Field = fi.name().stringValue();
                                        break;
                                    }
                                }
                            }
                        }
                    }
                }
            }

            String screenBuildGridMethod = null;
            String forgeSessionField = null;
            String camTotalLenMethod = null;
            String camMaxThickMethod = null;
            String anvilHearthProgMethod = null;

            if (cdSession != null && cdBladeGrid != null && cdForgeClientState != null) {
                String buildGridDesc = "(" + cdSession.descriptorString() + ")" + cdBladeGrid.descriptorString();
                String sessionFloatDesc = "(" + cdSession.descriptorString() + ")F";
                String unprojCellDesc = "(" + cdSession.descriptorString() + cdBladeGrid.descriptorString() + "DD)[I";

                for (MethodModel mm : bsScrModel.methods()) {
                    String mName = mm.methodName().stringValue();
                    String desc = mm.methodTypeSymbol().descriptorString();
                    int flags = mm.flags().flagsMask();
                    boolean isStatic = (flags & ClassFile.ACC_STATIC) != 0;

                    if (!isStatic && buildGridDesc.equals(desc)) {
                        screenBuildGridMethod = mName;
                    } else if ("extractRenderState".equals(mName)
                            && "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V".equals(desc)
                            && mm.code().isPresent()) {
                        for (CodeElement ce : mm.code().get()) {
                            if (ce instanceof FieldInstruction fi
                                    && fi.opcode() == Opcode.GETSTATIC
                                    && fi.owner().asSymbol().equals(cdForgeClientState)
                                    && fi.typeSymbol().equals(cdSession)) {
                                forgeSessionField = fi.name().stringValue();
                                break;
                            }
                        }
                    } else if (!isStatic && unprojCellDesc.equals(desc) && mm.code().isPresent()) {
                        for (CodeElement ce : mm.code().get()) {
                            if (ce instanceof InvokeInstruction inv && inv.opcode() == Opcode.INVOKESTATIC) {
                                String owner = inv.owner().asInternalName();
                                String iDesc = inv.typeSymbol().descriptorString();
                                if (bsCameraInternal.equals(owner) && sessionFloatDesc.equals(iDesc)) {
                                    if (camTotalLenMethod == null) {
                                        camTotalLenMethod = inv.name().stringValue();
                                    } else if (camMaxThickMethod == null) {
                                        camMaxThickMethod = inv.name().stringValue();
                                    }
                                } else if (anvilRendererInternal != null
                                        && anvilRendererInternal.equals(owner)
                                        && "()F".equals(iDesc)
                                        && anvilHearthProgMethod == null) {
                                    anvilHearthProgMethod = inv.name().stringValue();
                                }
                            }
                        }
                    }
                }
            }

            if (camEnterMethod == null || camExitMethod == null || camBasePoseMethod == null || screenStageField == null) {
                return null;
            }

            String templateRegistryInternal = null;
            String weaponItemsOwner = null;
            String weaponItemsMapField = null;
            String tmplFieldDesc = (cdTemplate != null) ? cdTemplate.descriptorString() : null;
            for (String res : classResources) {
                if (res.contains("$") || (templateRegistryInternal != null && weaponItemsOwner != null)) {
                    continue;
                }
                byte[] bytes = reader.apply(res);
                if (bytes == null) {
                    continue;
                }
                ClassModel cm = cf.parse(bytes);
                int tmplCount = 0;
                int defItemCount = 0;
                String staticMapField = null;
                for (var fm : cm.fields()) {
                    int fFlags = fm.flags().flagsMask();
                    if ((fFlags & ClassFile.ACC_PUBLIC) == 0
                            || (fFlags & ClassFile.ACC_STATIC) == 0
                            || (fFlags & ClassFile.ACC_FINAL) == 0) {
                        continue;
                    }
                    String fd = fm.fieldTypeSymbol().descriptorString();
                    if (tmplFieldDesc != null && tmplFieldDesc.equals(fd)) {
                        tmplCount++;
                    } else if ("Lnet/neoforged/neoforge/registries/DeferredItem;".equals(fd)) {
                        defItemCount++;
                    } else if ("Ljava/util/Map;".equals(fd) && staticMapField == null) {
                        staticMapField = fm.fieldName().stringValue();
                    }
                }
                if (templateRegistryInternal == null && tmplCount >= 5) {
                    templateRegistryInternal = cm.thisClass().asInternalName();
                }
                if (weaponItemsOwner == null && defItemCount >= 5 && staticMapField != null) {
                    boolean hasWeaponRegHelper = false;
                    for (MethodModel mm : cm.methods()) {
                        if ("(Ljava/lang/String;FFIF)Lnet/neoforged/neoforge/registries/DeferredItem;"
                                .equals(mm.methodTypeSymbol().descriptorString())) {
                            hasWeaponRegHelper = true;
                            break;
                        }
                    }
                    if (hasWeaponRegHelper) {
                        weaponItemsOwner = cm.thisClass().asInternalName();
                        weaponItemsMapField = staticMapField;
                    }
                }
            }

            return new BlacksmithMappings(
                    bsCameraInternal,
                    bsScreenInternal,
                    cdBsCamera,
                    cdBsScreen,
                    cdBsPose,
                    cdBsStage,
                    camEnterMethod,
                    camEnterDesc,
                    camExitMethod,
                    camIsActiveMethod,
                    camZoomMethod,
                    camTargetZoomField,
                    camTargetPanXField,
                    camPoseMethod,
                    camPoseDesc,
                    camBasePoseMethod,
                    camBasePoseDesc,
                    screenStageField,
                    screenNamingField,
                    screenHiltRenderMethod,
                    screenHiltRenderDesc,
                    bladeRendererInternal,
                    cdBladeRenderer,
                    bladeExtentsMethod,
                    bladeExtentsDesc,
                    bladeSubmitMethod,
                    bladeSubmitDesc,
                    cdBladeComponent,
                    cdBladeMesh,
                    cdBladeQuad,
                    bladeMeshMethod,
                    bladeMeshDesc,
                    bladeSubmitQuadsMethod,
                    bladeSubmitQuadsDesc,
                    anvilRendererInternal,
                    cdAnvilRenderer,
                    anvilWeaponMethod,
                    anvilWeaponDesc,
                    anvilLocalMeshMethod,
                    anvilShimmerMethod,
                    anvilShimmerDesc,
                    camIsFlippedMethod,
                    camBladeTransformMethod,
                    camLocalToWorldMethod,
                    camProjectLocalMethod,
                    cdBsScreenProj,
                    screenStageMethod,
                    cdAnvilEntry,
                    entryPosField,
                    entryPlayerIdField,
                    cdSession,
                    sessionBuildBladeMethod,
                    sessionTemplateMethod,
                    cdTemplate,
                    cdSection,
                    cdGridBuilder,
                    gridBuildMethod,
                    cdBladeGrid,
                    cdForgeClientState,
                    forgeRowsField,
                    forgeColsField,
                    forgeC0Field,
                    forgeCellsField,
                    forgeShadesField,
                    forgeInlaysField,
                    customGeomRenderMethod,
                    camActivePosMethod,
                    screenBuildGridMethod,
                    forgeSessionField,
                    camTotalLenMethod,
                    camMaxThickMethod,
                    anvilHearthProgMethod,
                    bladeDataCompOwner,
                    bladeDataCompField,
                    templateRegistryInternal,
                    weaponItemsOwner,
                    weaponItemsMapField);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String findEaselRenderer(
            ClassFile cf,
            List<String> classResources,
            Function<String, byte[]> reader,
            String docDesc) {
        if (classResources == null || docDesc == null) {
            return null;
        }
        for (String res : classResources) {
            if (res.contains("$")) {
                continue;
            }
            byte[] bytes = reader.apply(res);
            if (bytes == null) {
                continue;
            }
            ClassModel cm = cf.parse(bytes);
            if (isEaselRenderer(cm, docDesc)) {
                return cm.thisClass().asInternalName();
            }
        }
        return null;
    }

    private static String findEaselBlock(
            ClassFile cf,
            List<String> classResources,
            Function<String, byte[]> reader,
            String easelRendererInternal) {
        if (classResources == null || easelRendererInternal == null) {
            return null;
        }
        byte[] berBytes = reader.apply(easelRendererInternal + ".class");
        if (berBytes == null) {
            return null;
        }
        ClassModel berModel = cf.parse(berBytes);
        String easelBeInternal = null;
        for (MethodModel mm : berModel.methods()) {
            String desc = mm.methodTypeSymbol().descriptorString();
            if (desc.startsWith("(L") && desc.endsWith(";)Lnet/minecraft/world/phys/AABB;")) {
                easelBeInternal = desc.substring(2, desc.indexOf(';'));
                break;
            }
        }
        if (easelBeInternal == null) {
            return null;
        }
        String newBeDesc = "(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/level/block/entity/BlockEntity;";
        for (String res : classResources) {
            if (res.contains("$")) {
                continue;
            }
            byte[] bytes = reader.apply(res);
            if (bytes == null) {
                continue;
            }
            ClassModel cm = cf.parse(bytes);
            for (MethodModel mm : cm.methods()) {
                if ("newBlockEntity".equals(mm.methodName().stringValue())
                        && newBeDesc.equals(mm.methodTypeSymbol().descriptorString())
                        && mm.code().isPresent()) {
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof NewObjectInstruction noi
                                && easelBeInternal.equals(noi.className().asInternalName())) {
                            return cm.thisClass().asInternalName();
                        }
                    }
                }
            }
        }
        return null;
    }

    private static boolean isEaselRenderer(ClassModel cm, String docDesc) {
        boolean implementsBer = cm.interfaces().stream()
                .anyMatch(i -> "net/minecraft/client/renderer/blockentity/BlockEntityRenderer".equals(i.asInternalName()));
        if (!implementsBer) {
            return false;
        }
        boolean hasStandaloneKeyField = cm.fields().stream()
                .anyMatch(f -> "Lnet/neoforged/neoforge/client/model/standalone/StandaloneModelKey;"
                        .equals(f.fieldTypeSymbol().descriptorString()));
        if (!hasStandaloneKeyField) {
            return false;
        }
        boolean hasSubmitBlockModel = false;
        boolean referencesDoc = false;
        for (MethodModel mm : cm.methods()) {
            if (mm.methodTypeSymbol().descriptorString().contains(docDesc)) {
                referencesDoc = true;
            }
            if (mm.code().isPresent()) {
                for (CodeElement ce : mm.code().get()) {
                    if (ce instanceof InvokeInstruction inv
                            && "net/minecraft/client/renderer/SubmitNodeCollector".equals(inv.owner().asInternalName())
                            && "submitBlockModel".equals(inv.name().stringValue())) {
                        hasSubmitBlockModel = true;
                    } else if (ce instanceof FieldInstruction fi
                            && fi.typeSymbol().descriptorString().equals(docDesc)) {
                        referencesDoc = true;
                    }
                }
            }
        }
        return hasSubmitBlockModel && referencesDoc;
    }

    private static String[] resolveDocMethods(
            ClassFile cf,
            ClassModel scrModel,
            String screenCellAtMethod,
            ClassDesc cdDoc,
            byte[] docBytes) {
        String wMethod = null;
        String hMethod = null;
        String colorsMethod = null;

        // 1. Extract width() and height() from screenCellAtMethod(double, double) -> [I
        for (MethodModel mm : scrModel.methods()) {
            if (screenCellAtMethod.equals(mm.methodName().stringValue())
                    && "(DD)[I".equals(mm.methodTypeSymbol().descriptorString())
                    && mm.code().isPresent()) {
                for (CodeElement ce : mm.code().get()) {
                    if (ce instanceof InvokeInstruction inv
                            && inv.opcode() == Opcode.INVOKEVIRTUAL
                            && inv.owner().asSymbol().equals(cdDoc)
                            && "()I".equals(inv.typeSymbol().descriptorString())) {
                        if (wMethod == null) {
                            wMethod = inv.name().stringValue();
                        } else if (hMethod == null && !inv.name().stringValue().equals(wMethod)) {
                            hMethod = inv.name().stringValue();
                        }
                    }
                }
            }
        }

        // 2. Inspect Doc class for colors()[I, composite()[I, and argb(I)I
        String compositeMethod = null;
        String argbMethod = null;
        if (docBytes != null) {
            ClassModel docModel = cf.parse(docBytes);
            for (MethodModel mm : docModel.methods()) {
                String mName = mm.methodName().stringValue();
                String desc = mm.methodTypeSymbol().descriptorString();
                if ((mm.flags().flagsMask() & ClassFile.ACC_STATIC) != 0) {
                    continue;
                }
                if ("width".equals(mName) && "()I".equals(desc) && wMethod == null) {
                    wMethod = "width";
                } else if ("height".equals(mName) && "()I".equals(desc) && hMethod == null) {
                    hMethod = "height";
                } else if ("colors".equals(mName) && "()[I".equals(desc)) {
                    colorsMethod = "colors";
                } else if ("composite".equals(mName) && "()[I".equals(desc)) {
                    compositeMethod = "composite";
                } else if ("argb".equals(mName) && "(I)I".equals(desc)) {
                    argbMethod = "argb";
                } else if ("()[I".equals(desc) && mm.code().isPresent()) {
                    boolean hasPaper = false;
                    boolean hasBoolVal = false;
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof ConstantInstruction ci
                                && ci.constantValue() instanceof Integer iv
                                && iv == -989230) {
                            hasPaper = true;
                        } else if (ce instanceof InvokeInstruction inv
                                && "java/lang/Boolean".equals(inv.owner().asInternalName())
                                && "booleanValue".equals(inv.name().stringValue())) {
                            hasBoolVal = true;
                        }
                    }
                    if (hasPaper && colorsMethod == null) {
                        colorsMethod = mName;
                    } else if (!hasPaper && hasBoolVal && compositeMethod == null) {
                        compositeMethod = mName;
                    }
                } else if ("(I)I".equals(desc) && argbMethod == null && mm.code().isPresent()) {
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof ConstantInstruction ci
                                && ci.constantValue() instanceof Integer iv
                                && iv == 16) {
                            argbMethod = mName;
                            break;
                        }
                    }
                }
            }
        }

        if (wMethod == null) wMethod = "width";
        if (hMethod == null) hMethod = "height";
        if (colorsMethod == null) colorsMethod = "colors";
        return new String[] { wMethod, hMethod, colorsMethod, compositeMethod, argbMethod };
    }

    private static File extractJarFileFromUrl(URL loc) {
        if (loc == null) {
            return null;
        }
        try {
            if ("file".equalsIgnoreCase(loc.getProtocol())) {
                return new File(loc.toURI());
            }
            String raw = URLDecoder.decode(loc.toString(), StandardCharsets.UTF_8);
            while (raw.startsWith("union:") || raw.startsWith("jar:") || raw.startsWith("file:")) {
                if (raw.startsWith("union:")) raw = raw.substring(6);
                else if (raw.startsWith("jar:")) raw = raw.substring(4);
                else if (raw.startsWith("file:")) raw = raw.substring(5);
            }
            int bang = raw.indexOf('!');
            if (bang >= 0) {
                raw = raw.substring(0, bang);
            }
            int hash = raw.lastIndexOf('#');
            if (hash > 0 && !raw.substring(hash).contains("/") && !raw.substring(hash).contains("\\")) {
                raw = raw.substring(0, hash);
            }
            while (raw.startsWith("/") && raw.length() > 2 && raw.charAt(2) == ':') {
                raw = raw.substring(1);
            }
            File f = new File(raw);
            return f.isFile() ? f : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static void requireNonNull(Object val, String label) {
        if (val == null) {
            throw new IllegalStateException("Auto-mapper failed to resolve symbol: " + label);
        }
    }

    private static byte[] readFromModule(ModuleReader reader, String resourcePath) {
        try {
            Optional<InputStream> opt = reader.open(resourcePath);
            if (opt.isEmpty()) {
                return null;
            }
            try (InputStream is = opt.get()) {
                return is.readAllBytes();
            }
        } catch (IOException e) {
            return null;
        }
    }

    private static byte[] readFromZip(ZipFile zf, String resourcePath) {
        try {
            ZipEntry ze = zf.getEntry(resourcePath);
            if (ze == null) {
                return null;
            }
            try (InputStream is = zf.getInputStream(ze)) {
                return is.readAllBytes();
            }
        } catch (IOException e) {
            return null;
        }
    }

    private static byte[] readFromLoader(ClassLoader cl, String resourcePath) {
        if (cl == null) {
            return null;
        }
        try (InputStream is = cl.getResourceAsStream(resourcePath)) {
            return is != null ? is.readAllBytes() : null;
        } catch (IOException e) {
            return null;
        }
    }
}
