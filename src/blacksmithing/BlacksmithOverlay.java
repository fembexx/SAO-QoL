package blacksmithing;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bootstrap-loaded Blacksmithing Blade Designer overlay state, JSON blueprint parser,
 * live anvil cell / Tool Check comparator, and progress writer.
 * MUST ONLY depend on java.base classes so both Main (UI) and NeoForge's ModuleClassLoader
 * can access it safely.
 */
public final class BlacksmithOverlay {

    public static final Path OVERLAY_FILE = Path.of(System.getProperty("java.io.tmpdir"), "Blacksmith-overlay.json");
    public static final Path OVERLAY_TMP_FILE = Path.of(System.getProperty("java.io.tmpdir"), "Blacksmith-overlay.json.tmp");
    public static final Path CONFIG_FILE = Path.of(System.getProperty("java.io.tmpdir"), "Blacksmith-overlay-cfg.txt");
    public static final Path CONFIG_TMP_FILE = Path.of(System.getProperty("java.io.tmpdir"), "Blacksmith-overlay-cfg.txt.tmp");
    public static final Path PROGRESS_FILE = Path.of(System.getProperty("java.io.tmpdir"), "Blacksmith-progress.txt");
    public static final Path PROGRESS_TMP_FILE = Path.of(System.getProperty("java.io.tmpdir"), "Blacksmith-progress.txt.tmp");

    private static final Supplier<String> LABEL = () -> "Blacksmith_overlay";

    // Tool kinds stored per cell
    public static final byte KIND_NONE = 0;
    public static final byte KIND_CUT = 1;
    public static final byte KIND_FULLER = 2;
    public static final byte KIND_WIRE = 3;
    public static final byte KIND_GLOW = 4;
    public static final byte KIND_ETCH = 5;
    public static final byte KIND_POLISH = 6;
    public static final byte KIND_HONE = 7;
    public static final byte KIND_TEMPER = 8;
    public static final byte KIND_SHADE = 9;
    public static final byte KIND_WELD_ONLY = 10;

    // Exact SAO 0.5.43 viklnimyfksgwnje temper RGB integers (levels 1..7)
    private static final int[] TEMPER_RGB = {
        0xE8D28A, 0xE6C470, 0xC08848, 0x8C5A3C, 0x7E4E9A, 0x4A5EB8, 0x8FB2DE
    };

    // Exact SAO 0.5.43 whstilzhgigkudau enum ordinals (0..34)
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

    private static final Map<String, Integer> INLAY_ID_TO_ORD = new HashMap<>();
    private static final Map<String, String> INLAY_DISPLAY_NAMES = new HashMap<>();
    private static final Map<String, Integer> INLAY_DEFAULT_RGB = new HashMap<>();
    private static final Map<String, int[]> METAL_PALETTE = new HashMap<>();
    private static final Map<String, String> METAL_NAMES = new HashMap<>();

    static {
        for (int i = 0; i < INLAY_ENUM_IDS.length; i++) {
            INLAY_ID_TO_ORD.put(INLAY_ENUM_IDS[i], i);
        }
        regMetal("IRON", "Iron", 0xE8EDF2, 0xA4ADB8, 0x464E5A);
        regMetal("COPPER", "Copper", 0xF2B48C, 0xC2744A, 0x7A4426);
        regMetal("GOLD", "Gold", 0xFFE89A, 0xE0B040, 0x96701C);
        regMetal("EMBERITE", "Emberite", 0xFFC2A0, 0xC8604A, 0x6E2A22);
        regMetal("PYROSTEEL", "Pyrosteel", 0xE8E2DA, 0x9A8C84, 0x4A3E3A);
        regMetal("HEARTFLAME", "Heartflame", 0xFFE2A8, 0xF08A3A, 0x8A3A16);
        regMetal("FALLEN_ELVEN_STEEL", "Fallen Elven Steel", 0xC8D8CC, 0x7C907E, 0x34403A);
        regMetal("UMBRITE", "Umbrite", 0x8E9299, 0x2B2D31, 0x101113);
        regMetal("LUNARITE", "Lunarite", 0xE4F4FF, 0xFFFDF8, 0xE8EAEE);
        regMetal("VERDANITE", "Verdanite", 0xC4F7DC, 0x2E8A62, 0x0E3A2A);
        regMetal("CINNABRITE", "Cinnabrite", 0xFFC8B0, 0xA8232E, 0x4A0A14);
        regMetal("CAELIUM", "Caelium", 0xFFFFFF, 0x7CC4F4, 0x2E78C0);
        regMetal("ORICHALCUM", "Orichalcum", 0xFFF2CF, 0xF4C27A, 0xC08440);
        regMetal("ASTRALITE", "Astralite", 0xE6D8FF, 0x4B3A8C, 0x1A1238);
        regMetal("WRAITHSILVER", "Wraithsilver", 0xC4F6EC, 0xB4BEC4, 0x56626A);
        regMetal("COBALTIN", "Cobaltin", 0x5CE8FF, 0x1E2E48, 0x0B1220);

        regInlay("GOLD_WIRE", "Gold Ingot", 0xE0B040);
        regInlay("COPPER_WIRE", "Copper Ingot", 0xC2744A);
        regInlay("STEEL_WIRE", "Iron Ingot", 0xA4ADB8);
        regInlay("ELVEN_WIRE", "Fallen Elven Steel", 0x7C907E);
        regInlay("EMBERITE_WIRE", "Emberite Ingot", 0xC8604A);
        regInlay("PYROSTEEL_WIRE", "Pyrosteel Ingot", 0x9A8C84);
        regInlay("HEARTFLAME_WIRE", "Heartflame Ingot", 0xF08A3A);
        regInlay("UMBRITE_WIRE", "Umbrite Ingot", 0x2B2D31);
        regInlay("LUNARITE_WIRE", "Lunarite Ingot", 0xFFFDF8);
        regInlay("VERDANITE_WIRE", "Verdanite Ingot", 0x2E8A62);
        regInlay("CINNABRITE_WIRE", "Cinnabrite Ingot", 0xA8232E);
        regInlay("CAELIUM_WIRE", "Caelium Ingot", 0x7CC4F4);
        regInlay("ORICHALCUM_WIRE", "Orichalcum Ingot", 0xF4C27A);
        regInlay("ASTRALITE_WIRE", "Astralite Ingot", 0x4B3A8C);
        regInlay("WRAITHSILVER_WIRE", "Wraithsilver Ingot", 0xB4BEC4);
        regInlay("COBALTIN_WIRE", "Cobaltin Ingot", 0x1E2E48);

        regInlay("GLOWMOSS", "Glowmoss", 0x7CFF8A);
        regInlay("EMBER", "Ember", 0xFF8A3D);
        regInlay("FROST", "Frost", 0x9EE8FF);
        regInlay("AMETHYST", "Amethyst", 0xC690FF);
        regInlay("SPIRELIGHT", "Spirelight", 0xFFE6A0);
        regInlay("LUMEN", "Lumen", 0x5CF2DC);
        regInlay("STORMLIGHT", "Stormlight", 0xB0DCFF);
        regInlay("PRISMATIC", "Prismatic", 0xFFFFFF);
        regInlay("SUNSIGIL", "Sunsigil", 0xFFC24A);
        regInlay("RIMELIGHT", "Rimelight", 0xE2F8FF);
        regInlay("MAGMA", "Magma", 0xFF4E1A);
        regInlay("PEARL", "Pearl", 0xFFD6EE);
        regInlay("OATHFLAME", "Oathflame", 0xFFF0B8);
        regInlay("HELLCINDER", "Hellcinder", 0xFF2A40);
        regInlay("VENOMGLOW", "Venomglow", 0xB2FF30);
        regInlay("RAINSTONE", "Rainstone", 0x7FD0FF);
        regInlay("WHITECOIL", "Whitecoil", 0xE8303F);
        regInlay("ECTOPLASM", "Ectoplasm", 0x9DFFC4);
    }

    private static void regMetal(String id, String name, int hi, int mid, int sh) {
        METAL_PALETTE.put(id, new int[] { hi, mid, sh });
        METAL_NAMES.put(id, name);
    }

    private static void regInlay(String id, String name, int rgb) {
        INLAY_DISPLAY_NAMES.put(id, name);
        INLAY_DEFAULT_RGB.put(id, rgb);
    }

    public static final class UiStepInfo {
        public final String key;
        public final int order;
        public final String label;
        public final int rgb;
        public final int count;
        public final boolean defaultSelected;

        public UiStepInfo(String key, int order, String label, int rgb, int count, boolean defaultSelected) {
            this.key = key;
            this.order = order;
            this.label = label;
            this.rgb = rgb & 0x00FFFFFF;
            this.count = count;
            this.defaultSelected = defaultSelected;
        }
    }

    public static final class UiBlueprintSummary {
        public final String name;
        public final String templateId;
        public final String templateDisplay;
        public final int rows;
        public final int cols;
        public final String recipeLine;
        public final List<UiStepInfo> steps;

        public UiBlueprintSummary(
                String name,
                String templateId,
                String templateDisplay,
                int rows,
                int cols,
                String recipeLine,
                List<UiStepInfo> steps) {
            this.name = name;
            this.templateId = templateId;
            this.templateDisplay = templateDisplay;
            this.rows = rows;
            this.cols = cols;
            this.recipeLine = recipeLine;
            this.steps = steps;
        }
    }

    private static final class BlueprintGrid {
        final String templateId;
        final String templateDisplay;
        final String name;
        final String recipeLine;
        final int rows;
        final int cols;
        final int coreMidRgb;
        final int[] corePal;
        final boolean[] baseFilled;      // rows * cols
        final boolean[] targetWelded;    // rows * cols (!baseFilled && welded)
        final byte[] markKind;           // rows * cols (surface/inlay KIND_*: CUT, FULLER, WIRE, GLOW, ETCH, POLISH, HONE)
        final short[] markInlayOrd;      // rows * cols (whstilzhgigkudau ordinal)
        final byte[] markWireStyle;      // rows * cols (0..3)
        final byte[] targetTemper;       // rows * cols (0 or 1..7, independent channel)
        final byte[] targetShade;        // rows * cols (-15..+15, independent channel stacked on material!)
        final int[] markVisualRgb;       // rows * cols (0x00RRGGBB for surface/inlay mark)
        final int[] temperVisualRgb;     // rows * cols (0x00RRGGBB for temper step)
        final int[] shadeVisualRgb;      // rows * cols (0x00RRGGBB for shade step)
        final int[] combinedVisualRgb;   // rows * cols (0x00RRGGBB full stacked color)
        final int[] baseVisualRgb;       // rows * cols (0x00RRGGBB for base blade shape)
        final String[] markStepKey;      // rows * cols (step key for surface/inlay markKind, null if none)
        final String[] temperStepKey;    // rows * cols ("TEMPER:1".."TEMPER:7", null if 0)
        final String[] shadeStepKey;     // rows * cols ("SHADE:-15".."SHADE:15", null if 0)
        final List<UiStepInfo> steps;

        BlueprintGrid(
                String templateId,
                String templateDisplay,
                String name,
                String recipeLine,
                int rows,
                int cols,
                int coreMidRgb,
                int[] corePal,
                boolean[] baseFilled,
                boolean[] targetWelded,
                byte[] markKind,
                short[] markInlayOrd,
                byte[] markWireStyle,
                byte[] targetTemper,
                byte[] targetShade,
                int[] markVisualRgb,
                int[] temperVisualRgb,
                int[] shadeVisualRgb,
                int[] combinedVisualRgb,
                int[] baseVisualRgb,
                String[] markStepKey,
                String[] temperStepKey,
                String[] shadeStepKey,
                List<UiStepInfo> steps) {
            this.templateId = templateId;
            this.templateDisplay = templateDisplay;
            this.name = name;
            this.recipeLine = recipeLine;
            this.rows = rows;
            this.cols = cols;
            this.coreMidRgb = coreMidRgb;
            this.corePal = corePal;
            this.baseFilled = baseFilled;
            this.targetWelded = targetWelded;
            this.markKind = markKind;
            this.markInlayOrd = markInlayOrd;
            this.markWireStyle = markWireStyle;
            this.targetTemper = targetTemper;
            this.targetShade = targetShade;
            this.markVisualRgb = markVisualRgb;
            this.temperVisualRgb = temperVisualRgb;
            this.shadeVisualRgb = shadeVisualRgb;
            this.combinedVisualRgb = combinedVisualRgb;
            this.baseVisualRgb = baseVisualRgb;
            this.markStepKey = markStepKey;
            this.temperStepKey = temperStepKey;
            this.shadeStepKey = shadeStepKey;
            this.steps = steps;
        }
    }

    private static volatile boolean watcherStarted = false;
    private static volatile long lastJsonMtime = -1L;
    private static volatile long lastCfgMtime = -1L;

    private static volatile boolean enabled = false;
    private static volatile boolean toolCheck = false;
    private static volatile boolean filterNone = false;
    private static volatile String lastFilterSpec = "all";
    private static volatile Set<String> activeStepFilter = null; // null => "all", empty => "none"
    private static volatile int tintArgb = (Math.round(45 * 255.0f / 100.0f) << 24) | 0x00FFFFFF;

    private static volatile BlueprintGrid currentGrid = null;
    private static volatile int[] filteredBasePixels = null;
    private static volatile int[] activeRenderPixels = null;
    private static volatile int blueprintVersion = 0;
    private static volatile int renderVersion = 0;

    private static int lastAnvilHash = 0;
    private static int lastCheckedBlueprintVer = -1;
    private static boolean lastToolCheckMode = false;
    private static int lastProgressHash = 0;
    private static int lastProgressBlueprintVer = -1;

    private static volatile String pendingProgressText = null;
    private static volatile boolean progressWriterRunning = false;

    private static volatile int uploadedVersion = -1;
    private static volatile Object textureId = null;
    private static volatile Object pendingReleaseId = null;

    private BlacksmithOverlay() {}

    public static void ensureWatcher() {
        if (watcherStarted) {
            return;
        }
        synchronized (BlacksmithOverlay.class) {
            if (watcherStarted) {
                return;
            }
            watcherStarted = true;
            pollOnce();
            Thread t = new Thread(() -> {
                while (true) {
                    try {
                        Thread.sleep(250L);
                        pollOnce();
                    } catch (InterruptedException e) {
                        return;
                    } catch (Throwable ignored) {
                    }
                }
            }, "SAO-QoL-BlacksmithOverlayWatcher");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            t.start();
        }
    }

    public static boolean hasBlueprint() {
        if ("false".equals(System.getProperty("sao.qol.active"))) {
            return false;
        }
        ensureWatcher();
        BlueprintGrid g = currentGrid;
        return g != null && g.rows > 0 && g.cols > 0;
    }

    public static boolean isActive() {
        if ("false".equals(System.getProperty("sao.qol.active"))) {
            return false;
        }
        ensureWatcher();
        BlueprintGrid g = currentGrid;
        return enabled && !filterNone && g != null && g.rows > 0 && g.cols > 0 && activeRenderPixels != null;
    }

    public static int getWidth() {
        BlueprintGrid g = currentGrid;
        return g != null ? g.rows : 0;
    }

    public static int getHeight() {
        BlueprintGrid g = currentGrid;
        return g != null ? g.cols : 0;
    }

    public static int getTintArgb() {
        return tintArgb;
    }

    public static Supplier<String> labelSupplier() {
        return LABEL;
    }

    public static int getUploadedVersion() {
        return uploadedVersion;
    }

    public static Object getTextureId() {
        return textureId;
    }

    public static Object consumePendingReleaseId() {
        Object id = pendingReleaseId;
        if (id != null) {
            pendingReleaseId = null;
        }
        return id;
    }

    public static void markUploaded(int version, Object id) {
        textureId = id;
        uploadedVersion = version;
    }

    public static int[] getRenderPixels() {
        return activeRenderPixels;
    }

    public static void clearCache() {
        if (textureId != null) {
            pendingReleaseId = textureId;
        }
        enabled = false;
        currentGrid = null;
        filteredBasePixels = null;
        activeRenderPixels = null;
        lastJsonMtime = -1L;
        lastCfgMtime = -1L;
        uploadedVersion = -1;
        textureId = null;
        lastAnvilHash = 0;
        lastCheckedBlueprintVer = -1;
        lastToolCheckMode = false;
        lastProgressHash = 0;
        lastProgressBlueprintVer = -1;
        try {
            Files.deleteIfExists(PROGRESS_TMP_FILE);
            Files.deleteIfExists(PROGRESS_FILE);
        } catch (Exception ignored) {
        }
    }

    /**
     * Called on the Swing UI thread/worker when pasting a Blade Designer JSON.
     */
    public static UiBlueprintSummary extractUiBlueprint(String json) {
        BlueprintGrid g = parseBlueprint(json);
        if (g == null) {
            return null;
        }
        return new UiBlueprintSummary(
                g.name,
                g.templateId,
                g.templateDisplay,
                g.rows,
                g.cols,
                g.recipeLine,
                g.steps);
    }

    public static void onExitAnvil() {
        // No external window to hide
    }

    public static float finishBaseC0(float minGuideZ) {
        return (float) Math.floor(minGuideZ / 0.25f) * 0.25f - 3.0f;
    }

    public static int updateFromAnvilSafe(
            int stageOrdinal,
            float baseC0,
            int liveRows,
            int liveCols,
            float liveC0,
            boolean[][] liveFilled2D,
            int forgeRows,
            int forgeCols,
            float forgeC0,
            byte[] forgeCells,
            byte[] forgeShades,
            byte[] forgeInlays) {
        boolean[] flat = null;
        if (liveFilled2D != null && liveRows > 0 && liveCols > 0) {
            flat = new boolean[liveRows * liveCols];
            int rMax = Math.min(liveRows, liveFilled2D.length);
            for (int r = 0; r < rMax; r++) {
                boolean[] row = liveFilled2D[r];
                if (row != null) {
                    System.arraycopy(row, 0, flat, r * liveCols, Math.min(liveCols, row.length));
                }
            }
        }
        boolean forgeSynced = forgeCells != null
                && forgeRows == liveRows
                && forgeCols == liveCols
                && forgeCells.length == liveRows * liveCols
                && Math.abs(forgeC0 - liveC0) < 1.0e-3f;
        return updateFromAnvil(
                stageOrdinal,
                baseC0,
                liveRows,
                liveCols,
                liveC0,
                flat,
                forgeSynced ? forgeCells : null,
                forgeSynced ? forgeShades : null,
                forgeSynced ? forgeInlays : null);
    }

    /**
     * Called each frame on the render thread from SaoQolBladeOverlayRenderer when an anvil session is active.
     */
    public static int updateFromAnvil(
            int stageOrdinal,
            float baseC0,
            int liveRows,
            int liveCols,
            float liveC0,
            boolean[] liveFilledFlat,
            byte[] liveCells,
            byte[] liveShades,
            byte[] liveInlays) {
        BlueprintGrid g = currentGrid;
        int[] basePx = filteredBasePixels;
        if (g == null || basePx == null) {
            return renderVersion;
        }

        // Only active in WORK (Shaping = 1) or FINISH (Finishing = 2) stages
        if (stageOrdinal != 1 && stageOrdinal != 2) {
            return renderVersion;
        }

        int colShift = Math.round((baseC0 - liveC0) / 0.25f);

        int h = 1;
        h = 31 * h + stageOrdinal;
        h = 31 * h + liveRows;
        h = 31 * h + liveCols;
        h = 31 * h + colShift;
        if (liveFilledFlat != null) {
            int step = Math.max(1, liveFilledFlat.length / 256);
            for (int i = 0; i < liveFilledFlat.length; i += step) {
                h = 31 * h + (liveFilledFlat[i] ? 1 : 0);
            }
        }
        if (liveCells != null) {
            for (int i = 0; i < liveCells.length; i++) {
                h = 31 * h + liveCells[i];
            }
        }
        if (liveShades != null) {
            for (int i = 0; i < liveShades.length; i++) {
                h = 31 * h + liveShades[i];
            }
        }
        if (liveInlays != null) {
            for (int i = 0; i < liveInlays.length; i++) {
                h = 31 * h + liveInlays[i];
            }
        }

        int bpVer = blueprintVersion;
        if (h != lastProgressHash || bpVer != lastProgressBlueprintVer) {
            lastProgressHash = h;
            lastProgressBlueprintVer = bpVer;
            computeAndScheduleProgress(
                    g, colShift, liveRows, liveCols, liveFilledFlat, liveCells, liveShades, liveInlays);
        }

        boolean tc = toolCheck;
        if (!tc) {
            if (lastToolCheckMode || activeRenderPixels != basePx || bpVer != lastCheckedBlueprintVer) {
                activeRenderPixels = basePx;
                lastToolCheckMode = false;
                lastCheckedBlueprintVer = bpVer;
                renderVersion++;
            }
            return renderVersion;
        }

        if (lastToolCheckMode && h == lastAnvilHash && bpVer == lastCheckedBlueprintVer
                && activeRenderPixels != null && activeRenderPixels.length == basePx.length) {
            return renderVersion;
        }

        int totalCells = g.rows * g.cols;
        int[] out = (activeRenderPixels != null && activeRenderPixels != basePx && activeRenderPixels.length == totalCells)
                ? activeRenderPixels
                : new int[totalCells];

        Set<String> filter = activeStepFilter; // null = all
        boolean weldSelected = isStepSelected(filter, "WELD");
        boolean shapeSelected = isStepSelected(filter, "SHAPE");

        for (int r = 0; r < g.rows; r++) {
            for (int c = 0; c < g.cols; c++) {
                int bpIdx = c * g.rows + r; // Texture layout: x = r (0..rows-1), y = c (0..cols-1)
                int gridIdx = r * g.cols + c;

                int liveCol = c + colShift;
                boolean inBounds = (r < liveRows && liveCol >= 0 && liveCol < liveCols);
                int liveIdx = inBounds ? (r * liveCols + liveCol) : -1;

                boolean inLiveBase = inBounds && liveFilledFlat != null && liveIdx < liveFilledFlat.length && liveFilledFlat[liveIdx];
                int cellB = (inBounds && liveCells != null && liveIdx < liveCells.length) ? (liveCells[liveIdx] & 0xFF) : 0;
                int shadeB = (inBounds && liveShades != null && liveIdx < liveShades.length) ? liveShades[liveIdx] : 0;
                int inlayB = (inBounds && liveInlays != null && liveIdx < liveInlays.length) ? (liveInlays[liveIdx] & 0xFF) : 0;

                int pixelStatus = 0; // 0 = clear/done/unselected, 1 = close (yellow), 2 = missing/wrong (red)

                if (g.targetWelded[gridIdx] && weldSelected) {
                    boolean weldedOk = inLiveBase || ((cellB & 0x80) != 0);
                    if (!weldedOk) {
                        pixelStatus = 2;
                    }
                }

                String mKey = g.markStepKey[gridIdx];
                if (pixelStatus < 2 && mKey != null && isStepSelected(filter, mKey)) {
                    int st = checkMarkStatus(
                            g.markKind[gridIdx],
                            g.markInlayOrd[gridIdx],
                            g.markWireStyle[gridIdx],
                            (byte) 0,
                            inLiveBase,
                            cellB,
                            shadeB,
                            inlayB);
                    if (st > pixelStatus) {
                        pixelStatus = st;
                    }
                }

                String tKey = g.temperStepKey[gridIdx];
                if (pixelStatus < 2 && tKey != null && isStepSelected(filter, tKey)) {
                    int st = checkMarkStatus(
                            KIND_TEMPER,
                            (short) 0,
                            (byte) 0,
                            g.targetTemper[gridIdx],
                            inLiveBase,
                            cellB,
                            shadeB,
                            inlayB);
                    if (st > pixelStatus) {
                        pixelStatus = st;
                    }
                }

                String sKey = g.shadeStepKey[gridIdx];
                if (pixelStatus < 2 && sKey != null && isStepSelected(filter, sKey)) {
                    int st = checkMarkStatus(
                            KIND_SHADE,
                            (short) 0,
                            (byte) 0,
                            g.targetShade[gridIdx],
                            inLiveBase,
                            cellB,
                            shadeB,
                            inlayB);
                    if (st > pixelStatus) {
                        pixelStatus = st;
                    }
                }

                if (pixelStatus < 2 && shapeSelected && g.baseFilled[gridIdx] && g.markKind[gridIdx] != KIND_CUT) {
                    boolean shapeOk = inLiveBase && ((cellB & 0x0F) != 7);
                    if (!shapeOk) {
                        pixelStatus = 2;
                    }
                }

                if (pixelStatus == 2) {
                    out[bpIdx] = 0xFFEF4444;
                } else if (pixelStatus == 1) {
                    out[bpIdx] = 0xFFFACC15;
                } else {
                    out[bpIdx] = 0;
                }
            }
        }

        activeRenderPixels = out;
        lastAnvilHash = h;
        lastCheckedBlueprintVer = bpVer;
        lastToolCheckMode = true;
        renderVersion++;
        return renderVersion;
    }

    /**
     * Evaluates a single finishing mark on a cell:
     * 0 = exact match (done), 1 = close/partial (yellow), 2 = missing/wrong (red).
     */
    private static int checkMarkStatus(
            byte kind,
            short targetInlayOrd,
            byte targetWireStyle,
            byte targetParam,
            boolean inLiveBase,
            int cellB,
            int shadeB,
            int inlayB) {
        int liveMark = cellB & 0x0F;
        int liveTemper = (cellB >>> 4) & 0x07;
        boolean liveWelded = (cellB & 0x80) != 0;
        boolean hasSurface = (inLiveBase && liveMark != 7) || liveWelded;
        int liveInlay = inlayB & 0x3F;
        int liveStyle = (inlayB >>> 6) & 0x03;

        switch (kind) {
            case KIND_CUT:
                return (!inLiveBase || liveMark == 7) ? 0 : 2;
            case KIND_FULLER:
                return (hasSurface && liveMark == 1) ? 0 : 2;
            case KIND_ETCH:
                return (hasSurface && liveMark == 5) ? 0 : 2;
            case KIND_POLISH:
                return (hasSurface && liveMark == 6) ? 0 : 2;
            case KIND_HONE:
                return (hasSurface && (liveMark == 14 || liveMark == 15)) ? 0 : 2;
            case KIND_WIRE: {
                if (!hasSurface) return 2;
                if (liveInlay == targetInlayOrd) {
                    return (liveStyle == targetWireStyle) ? 0 : 1;
                }
                // Check legacy mark ordinals for plain Gold/Steel/Copper
                if (targetWireStyle == 0) {
                    if (targetInlayOrd == 1 && liveMark == 2) return 0;
                    if (targetInlayOrd == 2 && liveMark == 4) return 0;
                    if (targetInlayOrd == 3 && liveMark == 3) return 0;
                }
                return liveInlay != 0 ? 1 : 2;
            }
            case KIND_GLOW: {
                if (!hasSurface) return 2;
                if (liveInlay == targetInlayOrd) return 0;
                if (targetInlayOrd == 15 && liveMark == 9) return 0;
                if (targetInlayOrd == 16 && liveMark == 10) return 0;
                if (targetInlayOrd == 17 && liveMark == 11) return 0;
                if (targetInlayOrd == 18 && liveMark == 12) return 0;
                if (targetInlayOrd == 19 && liveMark == 13) return 0;
                return (liveInlay >= 15 && liveInlay <= 33) ? 1 : 2;
            }
            case KIND_TEMPER: {
                if (!hasSurface) return 2;
                int tt = targetParam & 0xFF;
                if (liveTemper == tt) return 0;
                if (liveTemper > 0 && Math.abs(liveTemper - tt) <= 1) return 1;
                return 2;
            }
            case KIND_SHADE: {
                if (!hasSurface) return 2;
                int ts = targetParam; // signed -15..+15
                if (shadeB == ts || (Integer.signum(shadeB) == Integer.signum(ts) && Math.abs(shadeB - ts) <= 1)) {
                    return 0;
                }
                if (shadeB != 0 && Integer.signum(shadeB) == Integer.signum(ts) && Math.abs(shadeB - ts) <= 3) {
                    return 1;
                }
                return 2;
            }
            default:
                return 0;
        }
    }

    private static void computeAndScheduleProgress(
            BlueprintGrid g,
            int colShift,
            int liveRows,
            int liveCols,
            boolean[] liveFilledFlat,
            byte[] liveCells,
            byte[] liveShades,
            byte[] liveInlays) {
        Map<String, Integer> leftByKey = new LinkedHashMap<>();
        for (UiStepInfo st : g.steps) {
            leftByKey.put(st.key, 0);
        }

        boolean hasFinishingSteps = g.steps.size() > 1
                || (g.steps.size() == 1 && !"SHAPE".equals(g.steps.get(0).key));
        int totalOps = 0;
        int leftOps = 0;

        for (int r = 0; r < g.rows; r++) {
            for (int c = 0; c < g.cols; c++) {
                int gridIdx = r * g.cols + c;
                int liveCol = c + colShift;
                boolean inBounds = (r < liveRows && liveCol >= 0 && liveCol < liveCols);
                int liveIdx = inBounds ? (r * liveCols + liveCol) : -1;

                boolean inLiveBase = inBounds && liveFilledFlat != null && liveIdx < liveFilledFlat.length && liveFilledFlat[liveIdx];
                int cellB = (inBounds && liveCells != null && liveIdx < liveCells.length) ? (liveCells[liveIdx] & 0xFF) : 0;
                int shadeB = (inBounds && liveShades != null && liveIdx < liveShades.length) ? liveShades[liveIdx] : 0;
                int inlayB = (inBounds && liveInlays != null && liveIdx < liveInlays.length) ? (liveInlays[liveIdx] & 0xFF) : 0;

                if (g.targetWelded[gridIdx]) {
                    totalOps++;
                    boolean weldedOk = inLiveBase || ((cellB & 0x80) != 0);
                    if (!weldedOk) {
                        leftOps++;
                        leftByKey.merge("WELD", 1, Integer::sum);
                    }
                }

                String mKey = g.markStepKey[gridIdx];
                if (mKey != null) {
                    totalOps++;
                    int st = checkMarkStatus(
                            g.markKind[gridIdx],
                            g.markInlayOrd[gridIdx],
                            g.markWireStyle[gridIdx],
                            (byte) 0,
                            inLiveBase,
                            cellB,
                            shadeB,
                            inlayB);
                    if (st != 0) {
                        leftOps++;
                        leftByKey.merge(mKey, 1, Integer::sum);
                    }
                }

                String tKey = g.temperStepKey[gridIdx];
                if (tKey != null) {
                    totalOps++;
                    int st = checkMarkStatus(
                            KIND_TEMPER,
                            (short) 0,
                            (byte) 0,
                            g.targetTemper[gridIdx],
                            inLiveBase,
                            cellB,
                            shadeB,
                            inlayB);
                    if (st != 0) {
                        leftOps++;
                        leftByKey.merge(tKey, 1, Integer::sum);
                    }
                }

                String sKey = g.shadeStepKey[gridIdx];
                if (sKey != null) {
                    totalOps++;
                    int st = checkMarkStatus(
                            KIND_SHADE,
                            (short) 0,
                            (byte) 0,
                            g.targetShade[gridIdx],
                            inLiveBase,
                            cellB,
                            shadeB,
                            inlayB);
                    if (st != 0) {
                        leftOps++;
                        leftByKey.merge(sKey, 1, Integer::sum);
                    }
                }

                if (g.baseFilled[gridIdx] && g.markKind[gridIdx] != KIND_CUT) {
                    boolean shapeOk = inLiveBase && ((cellB & 0x0F) != 7);
                    if (!hasFinishingSteps) {
                        totalOps++;
                        if (!shapeOk) {
                            leftOps++;
                        }
                    }
                    if (!shapeOk) {
                        leftByKey.merge("SHAPE", 1, Integer::sum);
                    }
                }
            }
        }

        int doneOps = Math.max(0, totalOps - leftOps);
        StringBuilder sb = new StringBuilder(256);
        sb.append("total=").append(totalOps).append('\n');
        sb.append("done=").append(doneOps).append('\n');
        sb.append("left=").append(leftOps).append('\n');
        for (Map.Entry<String, Integer> e : leftByKey.entrySet()) {
            sb.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        }
        scheduleProgressWrite(sb.toString());
    }

    private static synchronized void scheduleProgressWrite(String content) {
        pendingProgressText = content;
        if (progressWriterRunning) {
            return;
        }
        progressWriterRunning = true;
        Thread t = new Thread(() -> {
            while (true) {
                String text;
                synchronized (BlacksmithOverlay.class) {
                    text = pendingProgressText;
                    if (text == null) {
                        progressWriterRunning = false;
                        return;
                    }
                    pendingProgressText = null;
                }
                try {
                    Files.writeString(PROGRESS_TMP_FILE, text, StandardCharsets.UTF_8);
                    try {
                        Files.move(PROGRESS_TMP_FILE, PROGRESS_FILE,
                                StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                    } catch (Exception fallback) {
                        Files.move(PROGRESS_TMP_FILE, PROGRESS_FILE, StandardCopyOption.REPLACE_EXISTING);
                    }
                } catch (Exception ignored) {
                }
                try {
                    Thread.sleep(150L);
                } catch (InterruptedException ignored) {
                    synchronized (BlacksmithOverlay.class) {
                        progressWriterRunning = false;
                    }
                    return;
                }
            }
        }, "SAO-QoL-BlacksmithProgressWriter");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    private static void pollOnce() {
        if ("false".equals(System.getProperty("sao.qol.active"))) {
            enabled = false;
            lastJsonMtime = -1L;
            lastCfgMtime = -1L;
            return;
        }
        boolean jsonChanged = false;
        try {
            if (!Files.isRegularFile(OVERLAY_FILE)) {
                if (lastJsonMtime != -1L || currentGrid != null) {
                    enabled = false;
                    currentGrid = null;
                    filteredBasePixels = null;
                    activeRenderPixels = null;
                    lastJsonMtime = -1L;
                    blueprintVersion++;
                    renderVersion++;
                    if (textureId != null) {
                        pendingReleaseId = textureId;
                        textureId = null;
                        uploadedVersion = -1;
                    }
                    clearCache();
                }
            } else {
                long mtime = Files.getLastModifiedTime(OVERLAY_FILE).toMillis();
                if (mtime != lastJsonMtime) {
                    String json = Files.readString(OVERLAY_FILE, StandardCharsets.UTF_8);
                    BlueprintGrid parsed = parseBlueprint(json);
                    if (parsed != null) {
                        currentGrid = parsed;
                        lastJsonMtime = mtime;
                        jsonChanged = true;
                        if (!Files.isRegularFile(CONFIG_FILE)) {
                            enabled = true;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        boolean cfgChanged = false;
        try {
            if (Files.isRegularFile(CONFIG_FILE)) {
                long cmtime = Files.getLastModifiedTime(CONFIG_FILE).toMillis();
                if (cmtime != lastCfgMtime) {
                    String cfg = Files.readString(CONFIG_FILE, StandardCharsets.UTF_8);
                    cfgChanged = parseConfig(cfg);
                    lastCfgMtime = cmtime;
                }
            }
        } catch (Throwable ignored) {
        }

        if (jsonChanged || cfgChanged) {
            rebuildFilteredBasePixels();
        }
    }

    private static boolean parseConfig(String cfg) {
        boolean nextEnabled = enabled;
        boolean nextToolCheck = toolCheck;
        int nextOpacity = -1;
        String nextFilter = lastFilterSpec;

        int start = 0;
        int len = cfg.length();
        while (start < len) {
            int nl = cfg.indexOf('\n', start);
            String line = (nl < 0 ? cfg.substring(start) : cfg.substring(start, nl)).trim();
            start = (nl < 0) ? len : nl + 1;
            if (line.startsWith("enabled=")) {
                nextEnabled = Boolean.parseBoolean(line.substring(8).trim());
            } else if (line.startsWith("opacity=")) {
                try {
                    nextOpacity = Integer.parseInt(line.substring(8).trim());
                } catch (NumberFormatException ignored) {
                }
            } else if (line.startsWith("toolCheck=")) {
                nextToolCheck = Boolean.parseBoolean(line.substring(10).trim());
            } else if (line.startsWith("filter=")) {
                String f = line.substring(7).trim();
                nextFilter = f.isEmpty() ? "none" : f;
            }
        }

        if (nextOpacity >= 5 && nextOpacity <= 95) {
            int alpha = Math.round((nextOpacity * 255.0f) / 100.0f);
            tintArgb = ((alpha & 0xFF) << 24) | 0x00FFFFFF;
        }
        enabled = nextEnabled;
        boolean tcChanged = (nextToolCheck != toolCheck);
        toolCheck = nextToolCheck;
        if (!nextFilter.equals(lastFilterSpec) || tcChanged) {
            lastFilterSpec = nextFilter;
            return true;
        }
        return false;
    }

    private static boolean isStepSelected(Set<String> filter, String key) {
        if (filter == null) {
            return true; // "all"
        }
        return filter.contains(key);
    }

    private static void rebuildFilteredBasePixels() {
        BlueprintGrid g = currentGrid;
        if (g == null) {
            filteredBasePixels = null;
            activeRenderPixels = null;
            filterNone = false;
            return;
        }

        String spec = lastFilterSpec;
        Set<String> filterSet;
        if (spec == null || "all".equals(spec)) {
            filterSet = null;
            filterNone = false;
        } else if ("none".equals(spec) || spec.isEmpty()) {
            filterSet = Collections.emptySet();
            filterNone = true;
        } else {
            filterSet = new HashSet<>();
            int pos = 0;
            int len = spec.length();
            while (pos < len) {
                int comma = spec.indexOf(',', pos);
                String tok = (comma < 0 ? spec.substring(pos) : spec.substring(pos, comma)).trim();
                if (!tok.isEmpty()) {
                    filterSet.add(tok);
                }
                pos = (comma < 0) ? len : comma + 1;
            }
            filterNone = filterSet.isEmpty();
        }
        activeStepFilter = filterSet;

        // Texture pixels: width = rows (x = r), height = cols (y = c)
        int[] out = new int[g.rows * g.cols];
        if (!filterNone) {
            boolean weldSel = isStepSelected(filterSet, "WELD");
            boolean shapeSel = isStepSelected(filterSet, "SHAPE");
            for (int r = 0; r < g.rows; r++) {
                for (int c = 0; c < g.cols; c++) {
                    int texIdx = c * g.rows + r;
                    int gridIdx = r * g.cols + c;
                    int argb = 0;

                    if (shapeSel && g.baseFilled[gridIdx] && g.markKind[gridIdx] != KIND_CUT) {
                        argb = 0xFF000000 | g.baseVisualRgb[gridIdx];
                    }
                    if (weldSel && g.targetWelded[gridIdx]) {
                        argb = 0xFF000000 | g.coreMidRgb;
                    }
                    String mKey = g.markStepKey[gridIdx];
                    String tKey = g.temperStepKey[gridIdx];
                    String sKey = g.shadeStepKey[gridIdx];
                    boolean mSel = mKey != null && isStepSelected(filterSet, mKey);
                    boolean tSel = tKey != null && isStepSelected(filterSet, tKey);
                    boolean sSel = sKey != null && isStepSelected(filterSet, sKey);
                    if (mSel && sSel && g.markKind[gridIdx] != KIND_GLOW && g.markKind[gridIdx] != KIND_CUT) {
                        argb = 0xFF000000 | g.combinedVisualRgb[gridIdx];
                    } else if (mSel && tSel && g.markKind[gridIdx] != KIND_GLOW && g.markKind[gridIdx] != KIND_CUT) {
                        argb = 0xFF000000 | g.combinedVisualRgb[gridIdx];
                    } else if (tSel && sSel) {
                        argb = 0xFF000000 | computeSaoShadeRgb(g.temperVisualRgb[gridIdx], g.corePal, g.targetShade[gridIdx]);
                    } else if (mSel) {
                        argb = 0xFF000000 | g.markVisualRgb[gridIdx];
                    } else if (tSel) {
                        argb = 0xFF000000 | g.temperVisualRgb[gridIdx];
                    } else if (sSel) {
                        argb = 0xFF000000 | g.shadeVisualRgb[gridIdx];
                    }
                    out[texIdx] = argb;
                }
            }
        }

        filteredBasePixels = out;
        if (!toolCheck) {
            activeRenderPixels = out;
        }
        blueprintVersion++;
        renderVersion++;
        lastAnvilHash = 0;
    }

    // ==================== BLUEPRINT JSON PARSER (ZERO DEPENDENCIES) ====================

    private static final Pattern PAT_TEMPLATE = Pattern.compile("\"template\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern PAT_NAME = Pattern.compile("\"name\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern PAT_CUSTOM_NAME = Pattern.compile("\"weaponCustomName\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern PAT_ROWS = Pattern.compile("\"gridRows\"\\s*:\\s*(\\d+)");
    private static final Pattern PAT_COLS = Pattern.compile("\"gridCols\"\\s*:\\s*(\\d+)");
    private static final Pattern PAT_VERSION = Pattern.compile("\"version\"\\s*:\\s*(\\d+)");
    private static final Pattern PAT_SHADE_SIGNED = Pattern.compile("\"shadeSigned\"\\s*:\\s*(true|false)");
    private static final Pattern PAT_CORE = Pattern.compile("\"core\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern PAT_EDGE = Pattern.compile("\"edge\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern PAT_INLAY_METAL = Pattern.compile("\"inlay\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern PAT_PATTERN = Pattern.compile("\"pattern\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern PAT_GUARD = Pattern.compile("\"guard\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern PAT_GRIP = Pattern.compile("\"grip\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern PAT_POMMEL = Pattern.compile("\"pommel\"\\s*:\\s*\"([^\"]+)\"");

    private static final Pattern PAT_MARK_ENTRY = Pattern.compile(
            "\"(-?\\d+)\\s*,\\s*(-?\\d+)\"\\s*:\\s*\\{([^}]*)\\}");
    private static final Pattern PAT_MARK_ARR_OBJ = Pattern.compile("\\{([^}]*)\\}");
    private static final Pattern PAT_M_R = Pattern.compile("\"r\"\\s*:\\s*(-?\\d+)");
    private static final Pattern PAT_M_DR = Pattern.compile("\"dr\"\\s*:\\s*(-?\\d+)");
    private static final Pattern PAT_M_TOOL = Pattern.compile("\"(?:tool|mark)\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern PAT_M_ID = Pattern.compile("\"(?:id|inlay)\"\\s*:\\s*\"([^\"]*)\"");
    private static final Pattern PAT_M_COLOR = Pattern.compile("\"color\"\\s*:\\s*\"([^\"]*)\"");
    private static final Pattern PAT_M_STYLE = Pattern.compile("\"(?:style|wireStyle)\"\\s*:\\s*\"([^\"]*)\"");
    private static final Pattern PAT_M_TEMPER = Pattern.compile("\"temper\"\\s*:\\s*(-?\\d+)");
    private static final Pattern PAT_M_SHADE = Pattern.compile("\"shade\"\\s*:\\s*(-?\\d+)");
    private static final Pattern PAT_M_WELDED = Pattern.compile("\"welded\"\\s*:\\s*(true|false)");

    private static BlueprintGrid parseBlueprint(String json) {
        if (json == null || json.isEmpty()) {
            return null;
        }
        // Check that this is a blade blueprint (not a painting JSON)
        Matcher mTmpl = PAT_TEMPLATE.matcher(json);
        if (!mTmpl.find()) {
            return null;
        }
        String templateId = mTmpl.group(1).trim().toLowerCase();
        String[] tmplMeta = defaultTemplateMeta(templateId);
        String templateDisplay = tmplMeta[0];
        int rows = Integer.parseInt(tmplMeta[1]);
        int cols = Integer.parseInt(tmplMeta[2]);
        String defaultRle = tmplMeta[3];

        Matcher mr = PAT_ROWS.matcher(json);
        if (mr.find()) {
            int parsedR = Integer.parseInt(mr.group(1));
            if (parsedR >= 8 && parsedR <= 256) rows = parsedR;
        }
        Matcher mc = PAT_COLS.matcher(json);
        if (mc.find()) {
            int parsedC = Integer.parseInt(mc.group(1));
            if (parsedC >= 8 && parsedC <= 256) cols = parsedC;
        }

        String name = matchGroup(PAT_CUSTOM_NAME, json, matchGroup(PAT_NAME, json, templateDisplay));
        int version = 1;
        Matcher mv = PAT_VERSION.matcher(json);
        if (mv.find()) {
            try {
                version = Integer.parseInt(mv.group(1));
            } catch (NumberFormatException ignored) {
            }
        }
        boolean shadeSigned = version >= 2 || "true".equalsIgnoreCase(matchGroup(PAT_SHADE_SIGNED, json, "false"));

        String coreId = matchGroup(PAT_CORE, json, "IRON").toUpperCase();
        String edgeId = matchGroup(PAT_EDGE, json, coreId).toUpperCase();
        String inlayMetalId = matchGroup(PAT_INLAY_METAL, json, coreId).toUpperCase();
        String patternId = matchGroup(PAT_PATTERN, json, "NONE").toUpperCase();

        String guard = formatTitle(matchGroup(PAT_GUARD, json, ""));
        String grip = formatTitle(matchGroup(PAT_GRIP, json, ""));
        String pommel = formatTitle(matchGroup(PAT_POMMEL, json, ""));

        int[] corePal = METAL_PALETTE.getOrDefault(coreId, METAL_PALETTE.get("IRON"));
        int[] edgePal = METAL_PALETTE.getOrDefault(edgeId, corePal);
        int[] inlayPal = METAL_PALETTE.getOrDefault(inlayMetalId, corePal);
        String coreName = METAL_NAMES.getOrDefault(coreId, formatTitle(coreId));

        StringBuilder rec = new StringBuilder();
        rec.append(templateDisplay).append(" (").append(rows).append("×").append(cols).append(") • ").append(coreName);
        if (!edgeId.equals(coreId)) {
            rec.append(" / ").append(METAL_NAMES.getOrDefault(edgeId, formatTitle(edgeId)));
        }
        if (!guard.isEmpty() || !grip.isEmpty() || !pommel.isEmpty()) {
            rec.append(" • Hilt: ");
            if (!guard.isEmpty()) rec.append(guard);
            if (!grip.isEmpty()) rec.append(guard.isEmpty() ? "" : " / ").append(grip);
            if (!pommel.isEmpty()) rec.append((guard.isEmpty() && grip.isEmpty()) ? "" : " / ").append(pommel);
        }
        String recipeLine = rec.toString();

        boolean[] baseFilled = parseFilledGrid(json, rows, cols, defaultRle);
        int total = rows * cols;
        boolean[] targetWelded = new boolean[total];
        byte[] markKind = new byte[total];
        short[] markInlayOrd = new short[total];
        byte[] markWireStyle = new byte[total];
        byte[] targetTemper = new byte[total];
        byte[] targetShade = new byte[total];
        int[] markVisualRgb = new int[total];
        int[] temperVisualRgb = new int[total];
        int[] shadeVisualRgb = new int[total];
        int[] combinedVisualRgb = new int[total];
        int[] baseVisualRgb = new int[total];
        String[] markStepKey = new String[total];
        String[] temperStepKey = new String[total];
        String[] shadeStepKey = new String[total];

        int midC = cols / 2;
        int coreBaseRgb = lerpRgb(corePal[1], corePal[2], 0.55f);

        // Compute base metal colors for SHAPE preview
        for (int r = 0; r < rows; r++) {
            int lo = 999, hi = -999;
            for (int c = 0; c < cols; c++) {
                if (baseFilled[r * cols + c]) {
                    int dr = c - midC;
                    if (dr < lo) lo = dr;
                    if (dr > hi) hi = dr;
                }
            }
            for (int c = 0; c < cols; c++) {
                int idx = r * cols + c;
                if (!baseFilled[idx]) continue;
                int dr = c - midC;
                int col = corePal[1];
                if (dr == lo || dr == hi) col = edgePal[0];
                else if (dr == 0 && r < rows - 3) col = inlayPal[1];
                else if ("WILD".equals(patternId) && Math.floorMod(r * 3 + dr * 2, 3) == 0) col = edgePal[1];
                else if ("LADDER".equals(patternId) && (r % 2 == 0)) col = edgePal[1];
                else if ("RAINDROP".equals(patternId) && (r % 3 == 1) && (Math.abs(dr) % 2 == 1)) col = inlayPal[0];
                else if ("TWIST".equals(patternId) && Math.floorMod(r + dr, 2) == 0) col = edgePal[1];
                else if ("FEATHER".equals(patternId) && ((r + Math.abs(dr)) % 2 == 0)) col = inlayPal[0];
                baseVisualRgb[idx] = col;
            }
        }

        // Extract rawMarks object {"r,dr": {...}} or marks array [{"r":..., "dr":..., ...}]
        int marksStart = findObjectBlockStart(json, "\"rawMarks\"");
        int marksArrStart = -1;
        if (marksStart < 0) {
            marksStart = findObjectBlockStart(json, "\"marks\"");
            if (marksStart < 0) {
                marksArrStart = findArrayBlockStart(json, "\"marks\"");
            }
        }

        Map<String, StepBuilder> stepBuilders = new HashMap<>();
        List<String[]> rawMarkItems = new ArrayList<>();
        if (marksStart >= 0) {
            String marksBlock = extractBalancedBraces(json, marksStart);
            Matcher me = PAT_MARK_ENTRY.matcher(marksBlock);
            while (me.find()) {
                rawMarkItems.add(new String[] { me.group(1), me.group(2), me.group(3) });
            }
        } else if (marksArrStart >= 0) {
            String arrBlock = extractBalancedBrackets(json, marksArrStart);
            Matcher ma = PAT_MARK_ARR_OBJ.matcher(arrBlock);
            while (ma.find()) {
                String body = ma.group(1);
                String rStr = matchGroup(PAT_M_R, body, "");
                String drStr = matchGroup(PAT_M_DR, body, "");
                if (!rStr.isEmpty() && !drStr.isEmpty()) {
                    rawMarkItems.add(new String[] { rStr, drStr, body });
                }
            }
        }

        if (!rawMarkItems.isEmpty()) {
            for (String[] item : rawMarkItems) {
                int r;
                int dr;
                try {
                    r = Integer.parseInt(item[0]);
                    dr = Integer.parseInt(item[1]);
                } catch (NumberFormatException ex) {
                    continue;
                }
                int c = dr + midC;
                if (r < 0 || r >= rows || c < 0 || c >= cols) {
                    continue;
                }
                String body = item[2];
                String tool = matchGroup(PAT_M_TOOL, body, "").toUpperCase();
                if (tool.isEmpty()) continue;
                if ("FILE".equals(tool)) tool = "CUT";

                String mId = matchGroup(PAT_M_ID, body, "").toUpperCase();
                String mColor = matchGroup(PAT_M_COLOR, body, "");
                String mStyle = matchGroup(PAT_M_STYLE, body, "PLAIN").toUpperCase();
                int mTemper = parseIntSafe(matchGroup(PAT_M_TEMPER, body, "0"), 0);
                int mShade = parseIntSafe(matchGroup(PAT_M_SHADE, body, "0"), 0);
                boolean mWelded = "WELD".equals(tool)
                        || "true".equalsIgnoreCase(matchGroup(PAT_M_WELDED, body, "false"));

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

                if (!shadeSigned && "SHADE".equals(tool) && mShade > 0) {
                    mShade = -mShade;
                }
                mShade = Math.max(-15, Math.min(15, mShade));
                mTemper = Math.max(0, Math.min(7, mTemper));

                int idx = r * cols + c;
                boolean inBase = baseFilled[idx];

                if (!inBase && mWelded && !"CUT".equals(tool)) {
                    targetWelded[idx] = true;
                    addStepCount(stepBuilders, "WELD", 10, "9 Weld on (Extend Edge)", corePal[1]);
                }
                if (!inBase && !targetWelded[idx] && !"CUT".equals(tool)) {
                    continue;
                }

                if ("CUT".equals(tool)) {
                    if (!inBase || r < 4) continue;
                    markKind[idx] = KIND_CUT;
                    markVisualRgb[idx] = 0xEF4444;
                    combinedVisualRgb[idx] = 0xEF4444;
                    markStepKey[idx] = "CUT";
                    addStepCount(stepBuilders, "CUT", 20, "8 File (Cut Away)", 0xEF4444);
                    continue;
                }

                int surfaceRgb = inBase ? baseVisualRgb[idx] : coreBaseRgb;
                if (surfaceRgb == 0) surfaceRgb = coreBaseRgb;

                // 1. Temper channel (1..7) — stacks with surface marks, wires, and shade
                int effTemper = mTemper;
                if ("TEMPER".equals(tool) && effTemper == 0) {
                    effTemper = 5;
                }
                if (effTemper >= 1 && effTemper <= 7) {
                    float tAlpha = Math.min(1.0f, 0.25f + effTemper * 0.12f) * 0.70f;
                    int tSwatch = lerpRgb(coreBaseRgb, TEMPER_RGB[effTemper - 1], tAlpha);
                    surfaceRgb = lerpRgb(surfaceRgb, TEMPER_RGB[effTemper - 1], tAlpha);
                    String tKey = "TEMPER:" + effTemper;
                    String tLabel = "7 Temper — Heat Level " + effTemper + "/7";
                    targetTemper[idx] = (byte) effTemper;
                    temperVisualRgb[idx] = tSwatch;
                    temperStepKey[idx] = tKey;
                    addStepCount(stepBuilders, tKey, 90 + effTemper, tLabel, tSwatch);
                }

                // 2. Surface mark / Inlay channel (FULLER, WIRE, GLOW, ETCH, POLISH, HONE, WELD)
                switch (tool) {
                    case "WELD": {
                        markKind[idx] = KIND_WELD_ONLY;
                        markVisualRgb[idx] = corePal[1];
                        break;
                    }
                    case "FULLER": {
                        int rgb = lerpRgb(surfaceRgb, corePal[2], 0.40f);
                        surfaceRgb = rgb;
                        markKind[idx] = KIND_FULLER;
                        markVisualRgb[idx] = corePal[2];
                        markStepKey[idx] = "FULLER";
                        addStepCount(stepBuilders, "FULLER", 30, "1 Fuller (Groove)", corePal[2]);
                        break;
                    }
                    case "WIRE": {
                        String wireId = mId.isEmpty() ? "GOLD_WIRE" : mId;
                        int ord = INLAY_ID_TO_ORD.getOrDefault(wireId, 1);
                        byte stOrd = wireStyleOrdinal(mStyle);
                        int wireMidRgb = INLAY_DEFAULT_RGB.getOrDefault(wireId, parseHexRgb(mColor, 0xE0B040));
                        surfaceRgb = wireMidRgb;
                        String key = "WIRE:" + wireId + ":" + wireStyleName(stOrd);
                        String wName = INLAY_DISPLAY_NAMES.getOrDefault(wireId, formatTitle(wireId));
                        String label = "2 Wire — " + wName + " (" + formatTitle(wireStyleName(stOrd)) + ")";
                        markKind[idx] = KIND_WIRE;
                        markInlayOrd[idx] = (short) ord;
                        markWireStyle[idx] = stOrd;
                        markVisualRgb[idx] = wireMidRgb;
                        markStepKey[idx] = key;
                        addStepCount(stepBuilders, key, 40, label, wireMidRgb);
                        break;
                    }
                    case "GLOW": {
                        String glowId = mId.isEmpty() ? "GLOWMOSS" : mId;
                        if ("SPIRE".equals(glowId)) glowId = "SPIRELIGHT";
                        int ord = INLAY_ID_TO_ORD.getOrDefault(glowId, 15);
                        int rgb = INLAY_DEFAULT_RGB.getOrDefault(glowId, parseHexRgb(mColor, 0x7CFF8A));
                        surfaceRgb = rgb;
                        String key = "GLOW:" + glowId;
                        String gName = INLAY_DISPLAY_NAMES.getOrDefault(glowId, formatTitle(glowId));
                        String label = "3 Glow — " + gName;
                        markKind[idx] = KIND_GLOW;
                        markInlayOrd[idx] = (short) ord;
                        markVisualRgb[idx] = rgb;
                        markStepKey[idx] = key;
                        addStepCount(stepBuilders, key, 50, label, rgb);
                        break;
                    }
                    case "ETCH": {
                        surfaceRgb = lerpRgb(surfaceRgb, 0x26282C, 0.54f);
                        markKind[idx] = KIND_ETCH;
                        markVisualRgb[idx] = 0x26282C;
                        markStepKey[idx] = "ETCH";
                        addStepCount(stepBuilders, "ETCH", 60, "4 Etch (Acid Dark)", 0x26282C);
                        break;
                    }
                    case "POLISH": {
                        int rgb = lerpRgb(surfaceRgb, 0xFFFFFF, 0.35f);
                        surfaceRgb = rgb;
                        markKind[idx] = KIND_POLISH;
                        markVisualRgb[idx] = rgb;
                        markStepKey[idx] = "POLISH";
                        addStepCount(stepBuilders, "POLISH", 70, "5 Polish (Mirror Bright)", rgb);
                        break;
                    }
                    case "HONE": {
                        int rgb = lerpRgb(edgePal[0], 0xFFFFFF, 0.30f);
                        surfaceRgb = rgb;
                        markKind[idx] = KIND_HONE;
                        markVisualRgb[idx] = rgb;
                        markStepKey[idx] = "HONE";
                        addStepCount(stepBuilders, "HONE", 80, "6 Hone (Keen Edge)", rgb);
                        break;
                    }
                    default:
                        break;
                }

                // 3. Shade channel (-15..+15) — stacks ON TOP of surface marks, wires, and temper!
                if (mShade != 0) {
                    int sSwatch = computeSaoShadeRgb(coreBaseRgb, corePal, mShade);
                    if (markKind[idx] != KIND_GLOW) {
                        surfaceRgb = computeSaoShadeRgb(surfaceRgb, corePal, mShade);
                    }
                    String sKey = "SHADE:" + mShade;
                    String signDesc = mShade > 0 ? ("+" + mShade + " Lighten") : (mShade + " Darken");
                    String sLabel = "S Shade (" + signDesc + ")";
                    int order = mShade < 0 ? (110 + (15 + mShade)) : (140 + mShade);
                    targetShade[idx] = (byte) mShade;
                    shadeVisualRgb[idx] = sSwatch;
                    shadeStepKey[idx] = sKey;
                    addStepCount(stepBuilders, sKey, order, sLabel, sSwatch);
                }

                combinedVisualRgb[idx] = surfaceRgb;
            }
        }

        List<StepBuilder> sortedBuilders = new ArrayList<>(stepBuilders.values());
        sortedBuilders.sort((a, b) -> a.order != b.order
                ? Integer.compare(a.order, b.order)
                : Integer.compare(b.count, a.count));

        boolean hasFinishing = !sortedBuilders.isEmpty();
        List<UiStepInfo> uiSteps = new ArrayList<>(sortedBuilders.size() + 1);
        for (StepBuilder sb : sortedBuilders) {
            uiSteps.add(new UiStepInfo(sb.key, sb.order, sb.label, sb.rgb, sb.count, true));
        }

        int baseShapeCount = 0;
        for (int i = 0; i < total; i++) {
            if (baseFilled[i] && markKind[i] != KIND_CUT) {
                baseShapeCount++;
            }
        }
        if (baseShapeCount > 0) {
            uiSteps.add(new UiStepInfo(
                    "SHAPE",
                    200,
                    "Base Blade Shape — " + templateDisplay + " (" + rows + "×" + cols + " · " + coreName + ")",
                    corePal[1],
                    baseShapeCount,
                    !hasFinishing));
        }

        return new BlueprintGrid(
                templateId,
                templateDisplay,
                name,
                recipeLine,
                rows,
                cols,
                corePal[1],
                corePal,
                baseFilled,
                targetWelded,
                markKind,
                markInlayOrd,
                markWireStyle,
                targetTemper,
                targetShade,
                markVisualRgb,
                temperVisualRgb,
                shadeVisualRgb,
                combinedVisualRgb,
                baseVisualRgb,
                markStepKey,
                temperStepKey,
                shadeStepKey,
                uiSteps);
    }

    private static final class StepBuilder {
        final String key;
        final int order;
        final String label;
        final int rgb;
        int count;

        StepBuilder(String key, int order, String label, int rgb) {
            this.key = key;
            this.order = order;
            this.label = label;
            this.rgb = rgb;
            this.count = 0;
        }
    }

    private static void addStepCount(Map<String, StepBuilder> map, String key, int order, String label, int rgb) {
        StepBuilder sb = map.get(key);
        if (sb == null) {
            sb = new StepBuilder(key, order, label, rgb);
            map.put(key, sb);
        }
        sb.count++;
    }

    private static byte wireStyleOrdinal(String s) {
        if ("TWISTED".equals(s)) return 1;
        if ("BEADED".equals(s)) return 2;
        if ("BRAIDED".equals(s)) return 3;
        return 0;
    }

    private static String wireStyleName(byte ord) {
        switch (ord) {
            case 1: return "TWISTED";
            case 2: return "BEADED";
            case 3: return "BRAIDED";
            default: return "PLAIN";
        }
    }

    public static int computeSaoShadeRgb(int baseRgb, int[] metalPal, int shade) {
        if (shade == 0) return baseRgb;
        float amt = Math.min(15, Math.abs(shade)) / 15.0f;
        if (shade > 0) {
            int hiTarget = lerpRgb(metalPal[0], 0xFFFFFF, 0.35f);
            return lerpRgb(baseRgb, hiTarget, 0.85f * amt);
        } else {
            int shTarget = lerpRgb(metalPal[2], 0x000000, 0.60f);
            return lerpRgb(baseRgb, shTarget, 0.90f * amt);
        }
    }

    private static int lerpRgb(int a, int b, float t) {
        float cl = Math.max(0f, Math.min(1f, t));
        int ar = (a >>> 16) & 0xFF, ag = (a >>> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >>> 16) & 0xFF, bg = (b >>> 8) & 0xFF, bb = b & 0xFF;
        int r = Math.round(ar + (br - ar) * cl);
        int g = Math.round(ag + (bg - ag) * cl);
        int bl = Math.round(ab + (bb - ab) * cl);
        return ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (bl & 0xFF);
    }

    private static boolean[] parseFilledGrid(String json, int rows, int cols, String fallbackRle) {
        boolean[] out = new boolean[rows * cols];
        int keyIdx = json.indexOf("\"filledGrid\"");
        if (keyIdx >= 0) {
            int bracket = json.indexOf('[', keyIdx);
            int endBracket = bracket >= 0 ? json.indexOf(']', bracket) : -1;
            if (bracket >= 0 && endBracket > bracket) {
                int r = 0;
                int i = bracket + 1;
                while (i < endBracket && r < rows) {
                    if (json.charAt(i) == '"') {
                        int q2 = json.indexOf('"', i + 1);
                        if (q2 < 0 || q2 > endBracket) break;
                        int len = Math.min(cols, q2 - (i + 1));
                        for (int c = 0; c < len; c++) {
                            out[r * cols + c] = json.charAt(i + 1 + c) == '1';
                        }
                        r++;
                        i = q2 + 1;
                    } else {
                        i++;
                    }
                }
                if (r > 0) {
                    return out;
                }
            }
        }
        // Fallback RLE expansion
        int r = 0;
        for (String seg : fallbackRle.split(";")) {
            if (seg.isEmpty() || r >= rows) continue;
            String[] parts = seg.split(",");
            if (parts.length < 3) continue;
            int cnt = parseIntSafe(parts[0], 0);
            int start = parseIntSafe(parts[1], 0);
            int len = parseIntSafe(parts[2], 0);
            for (int k = 0; k < cnt && r < rows; k++, r++) {
                for (int c = Math.max(0, start); c < Math.min(cols, start + len); c++) {
                    out[r * cols + c] = true;
                }
            }
        }
        return out;
    }

    private static String[] defaultTemplateMeta(String id) {
        switch (id) {
            case "needle_blade":
            case "rapier":
                return new String[] { "Rapier", "89", "31", "9,12,6;54,13,4;8,14,2;18,0,0" };
            case "dirk_blade":
            case "dagger":
                return new String[] { "Dagger", "48", "37", "18,13,10;10,14,8;2,15,6;2,16,4;1,17,2;15,0,0" };
            case "curved_blade":
            case "katana":
                return new String[] { "Katana", "79", "36", "12,12,8;12,13,7;16,14,7;6,15,7;6,16,6;4,16,7;2,17,6;1,18,5;2,19,4;1,20,2;2,21,1;15,0,0" };
            case "great_blade":
            case "greatsword":
                return new String[] { "Greatsword", "96", "39", "30,12,14;40,13,12;2,14,10;2,15,8;3,16,6;2,17,4;2,18,2;15,0,0" };
            case "bearded_head":
            case "axe":
            case "battle_axe":
                return new String[] { "Axe", "39", "67", "2,31,18;5,32,16;2,31,17;1,31,16;1,30,18;1,29,19;1,28,20;1,27,21;1,26,22;1,24,24;1,23,26;1,22,27;1,21,28;1,20,30;1,18,31;1,17,33;1,15,35;1,14,36;1,13,38;14,0,0" };
            case "leaf_head":
            case "spear":
                return new String[] { "Spear", "62", "39", "3,15,8;7,14,10;23,13,12;6,14,10;2,15,8;2,16,6;2,17,4;2,18,2;15,0,0" };
            default:
                return new String[] { "Sword", "78", "35", "27,12,10;27,13,9;3,14,6;3,15,4;3,16,2;15,0,0" };
        }
    }

    private static int findObjectBlockStart(String json, String keyQuoted) {
        int idx = json.indexOf(keyQuoted);
        if (idx < 0) return -1;
        int colon = json.indexOf(':', idx + keyQuoted.length());
        if (colon < 0) return -1;
        for (int i = colon + 1; i < json.length(); i++) {
            char ch = json.charAt(i);
            if (Character.isWhitespace(ch)) continue;
            return ch == '{' ? i : -1;
        }
        return -1;
    }

    private static int findArrayBlockStart(String json, String keyQuoted) {
        int idx = json.indexOf(keyQuoted);
        if (idx < 0) return -1;
        int colon = json.indexOf(':', idx + keyQuoted.length());
        if (colon < 0) return -1;
        for (int i = colon + 1; i < json.length(); i++) {
            char ch = json.charAt(i);
            if (Character.isWhitespace(ch)) continue;
            return ch == '[' ? i : -1;
        }
        return -1;
    }

    private static String extractBalancedBrackets(String json, int openBracketIdx) {
        int depth = 0;
        boolean inStr = false;
        boolean esc = false;
        int len = json.length();
        for (int i = openBracketIdx; i < len; i++) {
            char ch = json.charAt(i);
            if (esc) {
                esc = false;
            } else if (ch == '\\' && inStr) {
                esc = true;
            } else if (ch == '"') {
                inStr = !inStr;
            } else if (!inStr) {
                if (ch == '[') depth++;
                else if (ch == ']') {
                    depth--;
                    if (depth == 0) {
                        return json.substring(openBracketIdx + 1, i);
                    }
                }
            }
        }
        return json.substring(openBracketIdx + 1);
    }

    private static String extractBalancedBraces(String json, int openBraceIdx) {
        int depth = 0;
        boolean inStr = false;
        boolean esc = false;
        int len = json.length();
        for (int i = openBraceIdx; i < len; i++) {
            char ch = json.charAt(i);
            if (esc) {
                esc = false;
            } else if (ch == '\\' && inStr) {
                esc = true;
            } else if (ch == '"') {
                inStr = !inStr;
            } else if (!inStr) {
                if (ch == '{') depth++;
                else if (ch == '}') {
                    depth--;
                    if (depth == 0) {
                        return json.substring(openBraceIdx + 1, i);
                    }
                }
            }
        }
        return json.substring(openBraceIdx + 1);
    }

    private static String matchGroup(Pattern p, String text, String fallback) {
        Matcher m = p.matcher(text);
        return m.find() ? m.group(1) : fallback;
    }

    private static int parseIntSafe(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private static int parseHexRgb(String hex, int fallback) {
        if (hex == null || hex.isEmpty()) return fallback;
        String clean = hex.startsWith("#") ? hex.substring(1) : hex;
        if (clean.length() != 6) return fallback;
        try {
            return Integer.parseInt(clean, 16) & 0x00FFFFFF;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String formatTitle(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        String[] parts = raw.toLowerCase().split("[_\\s]+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(p.charAt(0)));
            if (p.length() > 1) sb.append(p.substring(1));
        }
        return sb.toString();
    }
}
