package painting;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Bootstrap-loaded exact SAO color matching, perceptual Color Check,
 * progress tracking, and hover recipe inspector for PaintingOverlay.
 * MUST ONLY depend on java.base classes and declare zero inner classes.
 */
public final class PaintingColorCheck {

    public static final int PAPER_R = 240;
    public static final int PAPER_G = 231;
    public static final int PAPER_B = 210;
    public static final int PAPER_RGB = 0x00F0E7D2; // 0xFFF0E7D2 == -989230

    public static final int MATCH_MAX_REDMEAN = 1450;
    public static final int CLOSE_MAX_REDMEAN = 7500;

    public static final int COLOR_WARN_YELLOW = 0xE0FACC15;
    public static final int COLOR_ERR_RED = 0xE8EF4444;

    public static final int BORDER_CYAN = 0xFF36CFFF;
    public static final int BORDER_YELLOW = 0xFFFACC15;
    public static final int BORDER_RED = 0xFFEF4444;

    private static final int MAX_PALETTE_ID = 76;
    private static final int[] PALETTE_ARGB = new int[MAX_PALETTE_ID + 1];

    private static final int[] SAO_DYE_ARGB = {
        -856606, -881358, -3908917, -10110758,
        -863159, -6501563, -1269575, -11183770,
        -4670528, -14181729, -7974730, -12164165,
        -7905987, -11503044, -4374207, -14474452
    };

    private static final String[] SAO_DYE_NAMES = {
        "White", "Orange", "Magenta", "Light Blue",
        "Yellow", "Lime", "Pink", "Gray",
        "Light Gray", "Cyan", "Purple", "Blue",
        "Brown", "Green", "Red", "Black"
    };

    private static final String[] SAO_DYE_LOWER = new String[16];
    private static final int[] SAO_DYE_R = new int[16];
    private static final int[] SAO_DYE_G = new int[16];
    private static final int[] SAO_DYE_B = new int[16];
    private static final double[] LOG_LIN_R = new double[16];
    private static final double[] LOG_LIN_G = new double[16];
    private static final double[] LOG_LIN_B = new double[16];

    private static final int[][] TWO_RATIOS = { { 1, 1 }, { 2, 1 }, { 1, 2 }, { 3, 1 }, { 1, 3 } };
    private static final int[][] THREE_RATIOS = { { 1, 1, 1 }, { 2, 1, 1 }, { 1, 2, 1 }, { 1, 1, 2 } };
    private static final int[] OPACITY_PERCENTS = { 100, 75, 50, 25 };

    // Precomputed achievable SAO palette (parallel primitive arrays; zero inner classes)
    private static final int[] PAL_RGB;
    private static final int[] PAL_OPACITY;
    private static final int[] PAL_COMPLEXITY;
    private static final String[] PAL_RECIPE;
    private static final String[] PAL_PURE_NAME;
    private static final int PAL_COUNT;

    static {
        for (int i = 0; i < 16; i++) {
            int c = SAO_DYE_ARGB[i];
            int r = (c >>> 16) & 0xFF;
            int g = (c >>> 8) & 0xFF;
            int b = c & 0xFF;
            SAO_DYE_R[i] = r;
            SAO_DYE_G[i] = g;
            SAO_DYE_B[i] = b;
            SAO_DYE_LOWER[i] = SAO_DYE_NAMES[i].toLowerCase();
            LOG_LIN_R[i] = Math.log(Math.max(1e-4, srgbToLinear(r)));
            LOG_LIN_G[i] = Math.log(Math.max(1e-4, srgbToLinear(g)));
            LOG_LIN_B[i] = Math.log(Math.max(1e-4, srgbToLinear(b)));
        }

        // Worst-case entries: (16 + 120*5 + 560*4) * 4 = 11424
        int maxEntries = (16 + 120 * TWO_RATIOS.length + 560 * THREE_RATIOS.length) * OPACITY_PERCENTS.length;
        int[] tmpRgb = new int[maxEntries];
        int[] tmpOp = new int[maxEntries];
        int[] tmpComp = new int[maxEntries];
        String[] tmpRec = new String[maxEntries];
        String[] tmpPure = new String[maxEntries];
        int[] dedupIdx = new int[1 << 15]; // hash table of index+1
        int dedupMask = dedupIdx.length - 1;
        int count = 0;

        // 1) Pure dyes (16)
        for (int i = 0; i < 16; i++) {
            int mr = SAO_DYE_R[i];
            int mg = SAO_DYE_G[i];
            int mb = SAO_DYE_B[i];
            int[] js = { i };
            int[] ps = { 1 };
            count = addPaletteEntry(tmpRgb, tmpOp, tmpComp, tmpRec, tmpPure, dedupIdx, dedupMask, count,
                    mr, mg, mb, js, ps, 1, 1, SAO_DYE_NAMES[i]);
        }

        // 2) 2-jar mixes
        for (int i = 0; i < 16; i++) {
            for (int j = i + 1; j < 16; j++) {
                for (int rIdx = 0; rIdx < TWO_RATIOS.length; rIdx++) {
                    int a = TWO_RATIOS[rIdx][0];
                    int b = TWO_RATIOS[rIdx][1];
                    int tot = a + b;
                    double wa = a / (double) tot;
                    double wb = b / (double) tot;
                    int mr = linearToSrgb(Math.exp(wa * LOG_LIN_R[i] + wb * LOG_LIN_R[j]));
                    int mg = linearToSrgb(Math.exp(wa * LOG_LIN_G[i] + wb * LOG_LIN_G[j]));
                    int mb = linearToSrgb(Math.exp(wa * LOG_LIN_B[i] + wb * LOG_LIN_B[j]));
                    int[] js = { i, j };
                    int[] ps = { a, b };
                    count = addPaletteEntry(tmpRgb, tmpOp, tmpComp, tmpRec, tmpPure, dedupIdx, dedupMask, count,
                            mr, mg, mb, js, ps, 2, tot, null);
                }
            }
        }

        // 3) 3-jar mixes
        for (int i = 0; i < 16; i++) {
            for (int j = i + 1; j < 16; j++) {
                for (int k = j + 1; k < 16; k++) {
                    for (int rIdx = 0; rIdx < THREE_RATIOS.length; rIdx++) {
                        int a = THREE_RATIOS[rIdx][0];
                        int b = THREE_RATIOS[rIdx][1];
                        int c = THREE_RATIOS[rIdx][2];
                        int tot = a + b + c;
                        double wa = a / (double) tot;
                        double wb = b / (double) tot;
                        double wc = c / (double) tot;
                        int mr = linearToSrgb(Math.exp(wa * LOG_LIN_R[i] + wb * LOG_LIN_R[j] + wc * LOG_LIN_R[k]));
                        int mg = linearToSrgb(Math.exp(wa * LOG_LIN_G[i] + wb * LOG_LIN_G[j] + wc * LOG_LIN_G[k]));
                        int mb = linearToSrgb(Math.exp(wa * LOG_LIN_B[i] + wb * LOG_LIN_B[j] + wc * LOG_LIN_B[k]));
                        int[] js = { i, j, k };
                        int[] ps = { a, b, c };
                        count = addPaletteEntry(tmpRgb, tmpOp, tmpComp, tmpRec, tmpPure, dedupIdx, dedupMask, count,
                                mr, mg, mb, js, ps, 3, tot, null);
                    }
                }
            }
        }

        PAL_COUNT = count;
        PAL_RGB = new int[count];
        PAL_OPACITY = new int[count];
        PAL_COMPLEXITY = new int[count];
        PAL_RECIPE = new String[count];
        PAL_PURE_NAME = new String[count];
        System.arraycopy(tmpRgb, 0, PAL_RGB, 0, count);
        System.arraycopy(tmpOp, 0, PAL_OPACITY, 0, count);
        System.arraycopy(tmpComp, 0, PAL_COMPLEXITY, 0, count);
        System.arraycopy(tmpRec, 0, PAL_RECIPE, 0, count);
        System.arraycopy(tmpPure, 0, PAL_PURE_NAME, 0, count);
    }

    private static final Path PROGRESS_FILE = Path.of(System.getProperty("java.io.tmpdir"), "Painting-progress.txt");
    private static final Path PROGRESS_TMP_FILE = Path.of(System.getProperty("java.io.tmpdir"), "Painting-progress.txt.tmp");

    // Current overlay JSON metadata
    private static volatile int jsonWidth = 0;
    private static volatile int jsonHeight = 0;
    private static volatile int[] lastRawRef = null;
    private static volatile int[] expectedSaoPixels = null;
    private static volatile int expectedVersion = 0;

    // Open-addressing map from raw target rgb (0x00FFFFFF, stored as slotKey where 0->0x01000000) to recipe + expected RGB
    private static volatile int[] metaKeys = null;
    private static volatile int[] metaExpectedRgb = null;
    private static volatile String[] metaRecipes = null;

    // Cached render output state
    private static volatile int[] renderOutPixels = null;
    private static volatile int renderVersion = 0;
    private static int lastGuideAlpha = -1;
    private static boolean lastColorCheck = false;
    private static boolean lastGlow = false;
    private static int lastFilterVersion = -1;
    private static int lastExpectedVersion = -1;
    private static int lastPaletteHash = 0;
    private static int lastCompHash = 0;
    private static int lastDocColorsHash = 0;
    private static int lastCanvasW = 0;
    private static int lastCanvasH = 0;
    private static int lastProgressHash = 0;
    private static int lastProgressExpectedVer = -1;
    private static int lastProgressCanvasW = -1;
    private static int lastProgressCanvasH = -1;

    private static volatile boolean cfgColorCheck = false;
    private static volatile boolean cfgGlow = false;
    private static volatile int cfgGuideAlpha = 115;

    // Remaining-square glow mask and zero-allocation screen-space rect buffer
    private static final int MAX_GLOW_RECTS = 4096;
    private static final int[] GLOW_RECT_DATA = new int[MAX_GLOW_RECTS * 5];
    private static volatile byte[] glowMask = null;
    private static volatile int glowRemainingCount = 0;

    // Hover inspector banner state
    private static volatile boolean hoverBannerVisible = false;
    private static volatile String hoverBannerText = "";
    private static volatile int hoverBannerBorderArgb = BORDER_CYAN;

    // Async progress writer
    private static volatile String pendingProgressText = null;
    private static volatile boolean progressWriterRunning = false;

    private PaintingColorCheck() {}

    public static int[] getPaletteArgbBuffer() {
        return PALETTE_ARGB;
    }

    public static boolean shouldRenderOverlay(
            boolean enabled,
            boolean filterNone,
            boolean colorCheck,
            int w,
            int h,
            int[] rawPixels) {
        return enabled && w > 0 && h > 0 && rawPixels != null && (!filterNone || colorCheck);
    }

    public static int getBlitTintArgb() {
        return 0xFFFFFFFF;
    }

    public static boolean isGlowEnabled() {
        return cfgGlow;
    }

    public static void onConfigUpdated(int guideAlpha, boolean colorCheck) {
        onConfigUpdated(guideAlpha, colorCheck, cfgGlow);
    }

    public static void onConfigUpdated(int guideAlpha, boolean colorCheck, boolean glow) {
        cfgGuideAlpha = guideAlpha < 1 ? 1 : (guideAlpha > 255 ? 255 : guideAlpha);
        cfgColorCheck = colorCheck;
        cfgGlow = glow;
    }

    public static void clearAll() {
        jsonWidth = 0;
        jsonHeight = 0;
        lastRawRef = null;
        expectedSaoPixels = null;
        metaKeys = null;
        metaExpectedRgb = null;
        metaRecipes = null;
        renderOutPixels = null;
        glowMask = null;
        glowRemainingCount = 0;
        cfgGlow = false;
        System.getProperties().remove("sao.qol.glowActive");
        System.getProperties().remove("sao.qol.glowBuf");
        lastGuideAlpha = -1;
        lastColorCheck = false;
        lastGlow = false;
        lastFilterVersion = -1;
        lastExpectedVersion = -1;
        lastPaletteHash = 0;
        lastCompHash = 0;
        lastDocColorsHash = 0;
        lastCanvasW = 0;
        lastCanvasH = 0;
        lastProgressHash = 0;
        lastProgressExpectedVer = -1;
        lastProgressCanvasW = -1;
        lastProgressCanvasH = -1;
        hoverBannerVisible = false;
        hoverBannerText = "";
        hoverBannerBorderArgb = BORDER_CYAN;
        expectedVersion++;
        renderVersion++;
    }

    public static void onJsonParsed(String json, int w, int h, int[] rawPixels) {
        if (w <= 0 || h <= 0 || rawPixels == null) {
            clearAll();
            return;
        }
        // Build distinct target color map
        int cap = 256;
        int mask = cap - 1;
        int[] keys = new int[cap];
        int distinct = 0;
        for (int i = 0; i < rawPixels.length; i++) {
            int p = rawPixels[i];
            if (p == 0) {
                continue;
            }
            int rgb = p & 0x00FFFFFF;
            int slotKey = rgb == 0 ? 0x01000000 : rgb;
            if (distinct * 2 >= cap) {
                cap <<= 1;
                mask = cap - 1;
                int[] nKeys = new int[cap];
                for (int k = 0; k < keys.length; k++) {
                    int existing = keys[k];
                    if (existing != 0) {
                        int ns = mixHash(existing) & mask;
                        while (nKeys[ns] != 0) {
                            ns = (ns + 1) & mask;
                        }
                        nKeys[ns] = existing;
                    }
                }
                keys = nKeys;
            }
            int slot = mixHash(slotKey) & mask;
            while (true) {
                int cur = keys[slot];
                if (cur == 0) {
                    keys[slot] = slotKey;
                    distinct++;
                    break;
                }
                if (cur == slotKey) {
                    break;
                }
                slot = (slot + 1) & mask;
            }
        }

        int[] expMap = new int[cap];
        String[] recMap = new String[cap];

        // Parse JSON "palette" object if present
        if (json != null) {
            parsePaletteRecipesInto(json, keys, mask, expMap, recMap);
        }

        // Fill missing/unparseable entries via full SAO palette fallback
        for (int k = 0; k < cap; k++) {
            int sk = keys[k];
            if (sk == 0 || recMap[k] != null) {
                continue;
            }
            int rgb = sk == 0x01000000 ? 0 : sk;
            int idx = findBestPaletteIndex((rgb >>> 16) & 0xFF, (rgb >>> 8) & 0xFF, rgb & 0xFF);
            expMap[k] = PAL_RGB[idx];
            recMap[k] = PAL_RECIPE[idx];
        }

        // Build parallel expectedSaoPixels array
        int[] expected = new int[rawPixels.length];
        for (int i = 0; i < rawPixels.length; i++) {
            int p = rawPixels[i];
            if (p == 0) {
                continue;
            }
            int rgb = p & 0x00FFFFFF;
            int slotKey = rgb == 0 ? 0x01000000 : rgb;
            int slot = findSlot(keys, mask, slotKey);
            int expRgb = slot >= 0 ? expMap[slot] : rgb;
            expected[i] = 0xFF000000 | expRgb;
        }

        metaKeys = keys;
        metaExpectedRgb = expMap;
        metaRecipes = recMap;
        expectedSaoPixels = expected;
        lastRawRef = rawPixels;
        jsonWidth = w;
        jsonHeight = h;
        expectedVersion++;
        lastProgressHash = 0;
        lastProgressExpectedVer = -1;
        renderVersion++;
    }

    public static int updateRenderPixels(
            int[] rawPixels,
            int[] filteredPixels,
            int filterVersion,
            int w,
            int hh,
            boolean colorCheck,
            int guideAlpha,
            int[] canvasComposite,
            int[] docColors,
            int canvasW,
            int canvasH) {
        if (rawPixels == null || w <= 0 || hh <= 0) {
            renderOutPixels = null;
            return renderVersion;
        }
        if (rawPixels != lastRawRef || expectedSaoPixels == null || expectedSaoPixels.length != rawPixels.length) {
            onJsonParsed(null, w, hh, rawPixels);
        }
        int[] expected = expectedSaoPixels;
        int expVer = expectedVersion;
        int gAlpha = guideAlpha < 1 ? 1 : (guideAlpha > 255 ? 255 : guideAlpha);

        boolean hasCanvas = canvasComposite != null && docColors != null && canvasW > 0 && canvasH > 0;
        int compHash = 0;
        int docHash = 0;
        int palHash = 0;
        if (hasCanvas) {
            compHash = canvasComposite.length;
            for (int i = 0; i < canvasComposite.length; i++) {
                compHash = compHash * 31 + canvasComposite[i];
            }
            docHash = docColors.length;
            for (int i = 0; i < docColors.length; i++) {
                docHash = docHash * 31 + docColors[i];
            }
            palHash = MAX_PALETTE_ID;
            for (int i = 1; i <= MAX_PALETTE_ID; i++) {
                palHash = palHash * 31 + PALETTE_ARGB[i];
            }
            int combined = compHash * 31 + docHash;
            combined = combined * 31 + palHash;
            if (combined != lastProgressHash
                    || expVer != lastProgressExpectedVer
                    || canvasW != lastProgressCanvasW
                    || canvasH != lastProgressCanvasH) {
                lastProgressHash = combined;
                lastProgressExpectedVer = expVer;
                lastProgressCanvasW = canvasW;
                lastProgressCanvasH = canvasH;
                computeAndScheduleProgress(rawPixels, expected, canvasComposite, docColors, w, hh, canvasW, canvasH);
            }
        }

        boolean glowOn = cfgGlow;
        if (renderOutPixels != null
                && renderOutPixels.length == rawPixels.length
                && gAlpha == lastGuideAlpha
                && colorCheck == lastColorCheck
                && glowOn == lastGlow
                && filterVersion == lastFilterVersion
                && expVer == lastExpectedVersion
                && canvasW == lastCanvasW
                && canvasH == lastCanvasH
                && compHash == lastCompHash
                && docHash == lastDocColorsHash
                && palHash == lastPaletteHash) {
            return renderVersion;
        }

        int[] out = (renderOutPixels != null && renderOutPixels.length == rawPixels.length)
                ? renderOutPixels
                : new int[rawPixels.length];
        byte[] gMask = (glowMask != null && glowMask.length == rawPixels.length)
                ? glowMask
                : new byte[rawPixels.length];
        int gCount = 0;
        int alphaBits = gAlpha << 24;
        int glowAlphaBits = Math.max(gAlpha, 185) << 24;
        boolean downsampled = hasCanvas && (w > canvasW || hh > canvasH);

        for (int oy = 0; oy < hh; oy++) {
            int oRow = oy * w;
            int cy = hasCanvas ? (oy * canvasH) / hh : 0;
            int cRow = hasCanvas ? cy * canvasW : 0;
            for (int ox = 0; ox < w; ox++) {
                int idx = oRow + ox;
                int rawTarget = rawPixels[idx];
                if (rawTarget == 0) {
                    out[idx] = 0;
                    gMask[idx] = 0;
                    continue;
                }
                boolean selected = filteredPixels != null && idx < filteredPixels.length && filteredPixels[idx] != 0;
                if (!hasCanvas) {
                    if (selected) {
                        out[idx] = (glowOn ? glowAlphaBits : alphaBits) | (rawTarget & 0x00FFFFFF);
                        if (glowOn) {
                            gMask[idx] = 1;
                            gCount++;
                        } else {
                            gMask[idx] = 0;
                        }
                    } else {
                        out[idx] = 0;
                        gMask[idx] = 0;
                    }
                    continue;
                }
                int cx = (ox * canvasW) / w;
                int cIdx = cRow + cx;
                int colorId = (cIdx >= 0 && cIdx < canvasComposite.length) ? canvasComposite[cIdx] : 0;
                if (colorId <= 0) {
                    if (selected) {
                        out[idx] = (glowOn ? glowAlphaBits : alphaBits) | (rawTarget & 0x00FFFFFF);
                        if (glowOn) {
                            gMask[idx] = 1;
                            gCount++;
                        } else {
                            gMask[idx] = 0;
                        }
                    } else {
                        out[idx] = 0;
                        gMask[idx] = 0;
                    }
                    continue;
                }
                if (!colorCheck && !glowOn) {
                    out[idx] = selected ? (alphaBits | (rawTarget & 0x00FFFFFF)) : 0;
                    gMask[idx] = 0;
                    continue;
                }
                int visibleRgb = (cIdx >= 0 && cIdx < docColors.length) ? (docColors[cIdx] & 0x00FFFFFF) : PAPER_RGB;
                int topArgb = (colorId >= 1 && colorId <= MAX_PALETTE_ID) ? PALETTE_ARGB[colorId] : 0;
                int topPaperRgb = topArgb != 0 ? blendOverPaper(topArgb) : visibleRgb;
                int bestDist;
                if (downsampled) {
                    bestDist = minCellDistanceSubpixels(
                            rawPixels, expected, w, hh, canvasW, canvasH, cx, cy, visibleRgb, topPaperRgb);
                } else {
                    int expRgb = expected[idx] & 0x00FFFFFF;
                    bestDist = minMatchDistance(visibleRgb, topPaperRgb, rawTarget & 0x00FFFFFF, expRgb);
                }
                if (bestDist <= MATCH_MAX_REDMEAN) {
                    out[idx] = 0;
                    gMask[idx] = 0;
                } else if (colorCheck) {
                    out[idx] = bestDist <= CLOSE_MAX_REDMEAN ? COLOR_WARN_YELLOW : COLOR_ERR_RED;
                    if (glowOn && selected) {
                        gMask[idx] = 1;
                        gCount++;
                    } else {
                        gMask[idx] = 0;
                    }
                } else {
                    if (selected) {
                        out[idx] = glowAlphaBits | (rawTarget & 0x00FFFFFF);
                        gMask[idx] = 1;
                        gCount++;
                    } else {
                        out[idx] = 0;
                        gMask[idx] = 0;
                    }
                }
            }
        }

        renderOutPixels = out;
        glowMask = gMask;
        glowRemainingCount = gCount;
        lastGuideAlpha = gAlpha;
        lastColorCheck = colorCheck;
        lastGlow = glowOn;
        lastFilterVersion = filterVersion;
        lastExpectedVersion = expVer;
        lastCanvasW = canvasW;
        lastCanvasH = canvasH;
        lastCompHash = compHash;
        lastDocColorsHash = docHash;
        lastPaletteHash = palHash;
        renderVersion++;
        return renderVersion;
    }

    public static int[] getGlowRectData() {
        Object over = System.getProperties().get("sao.qol.glowActive");
        return (over instanceof int[] arr) ? arr : GLOW_RECT_DATA;
    }

    /**
     * Builds zero-allocation screen-space SAO Aincrad cyan contour halo rectangles and a
     * pulsing outer beacon ring around all remaining active squares/clusters.
     */
    public static int prepareGlowRects(int ix0, int iy0, int drawW, int drawH) {
        if (!cfgGlow || "false".equals(System.getProperty("sao.qol.active"))) {
            return 0;
        }
        int rem = glowRemainingCount;
        byte[] mask = glowMask;
        int w = jsonWidth;
        int hh = jsonHeight;
        if (rem <= 0 || mask == null || w <= 0 || hh <= 0 || drawW <= 0 || drawH <= 0
                || mask.length < w * hh) {
            return 0;
        }

        double cellPx = Math.min((double) drawW / w, (double) drawH / hh);
        int coreT = cellPx >= 18.0 ? 2 : 1;
        int midT = coreT + 1;
        int outerT = midT + (cellPx >= 12.0 ? 2 : 1);

        double pulse = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() * 0.0072);
        int pulseStep = (int) Math.round(pulse * (cellPx >= 10.0 ? 2.5 : 1.5));
        int bOff = outerT + 1 + pulseStep;

        int outerA = 70 + (int) Math.round(pulse * 55.0);
        int midA = 140 + (int) Math.round(pulse * 75.0);
        int coreA = 230 + (int) Math.round(pulse * 25.0);
        int ringA = 140 + (int) Math.round(pulse * 105.0);
        // Electric royal blue outer aura -> vivid blue-cyan mid glow -> crisp SAO cyan-blue core
        int outerBlue = (outerA << 24) | 0x000A7CFF;
        int midBlue = (midA << 24) | 0x001EB8FF;
        int cr = 0x36 + (int) Math.round((0x8C - 0x36) * pulse);
        int cg = 0xCF + (int) Math.round((0xEB - 0xCF) * pulse);
        int cb = 0xFF;
        int coreBlue = (coreA << 24) | (cr << 16) | (cg << 8) | cb;
        int ringColor = (ringA << 24) | ((pulse >= 0.5 ? coreBlue : midBlue) & 0x00FFFFFF);

        // Count merged exposed edge segments first so core outline & pulsing beacon are never starved
        int edgeCount = 0;
        for (int y = 0; y < hh; y++) {
            int row = y * w;
            int x = 0;
            while (x < w) {
                if (mask[row + x] != 0 && (y == 0 || mask[row - w + x] == 0)) {
                    while (x + 1 < w && mask[row + x + 1] != 0 && (y == 0 || mask[row - w + x + 1] == 0)) {
                        x++;
                    }
                    edgeCount++;
                }
                x++;
            }
            x = 0;
            while (x < w) {
                if (mask[row + x] != 0 && (y == hh - 1 || mask[row + w + x] == 0)) {
                    while (x + 1 < w && mask[row + x + 1] != 0 && (y == hh - 1 || mask[row + w + x + 1] == 0)) {
                        x++;
                    }
                    edgeCount++;
                }
                x++;
            }
        }
        for (int x = 0; x < w; x++) {
            int y = 0;
            while (y < hh) {
                int idx = y * w + x;
                if (mask[idx] != 0 && (x == 0 || mask[idx - 1] == 0)) {
                    while (y + 1 < hh && mask[(y + 1) * w + x] != 0 && (x == 0 || mask[(y + 1) * w + x - 1] == 0)) {
                        y++;
                    }
                    edgeCount++;
                }
                y++;
            }
            y = 0;
            while (y < hh) {
                int idx = y * w + x;
                if (mask[idx] != 0 && (x == w - 1 || mask[idx + 1] == 0)) {
                    while (y + 1 < hh && mask[(y + 1) * w + x] != 0 && (x == w - 1 || mask[(y + 1) * w + x + 1] == 0)) {
                        y++;
                    }
                    edgeCount++;
                }
                y++;
            }
        }

        // Allocate/reuse an overflow buffer in System.getProperties() whenever edgeCount * 4 exceeds
        // the static GLOW_RECT_DATA size so EVERY remaining square always renders all 4 passes
        // (outerBlue, midBlue, coreBlue, and pulsing outer beacon) with zero cap and zero schema changes.
        int neededRects = edgeCount * 4;
        if (neededRects <= 0) {
            return 0;
        }
        int neededInts = neededRects * 5;
        int[] buf;
        if (neededInts <= GLOW_RECT_DATA.length) {
            buf = GLOW_RECT_DATA;
            System.getProperties().remove("sao.qol.glowActive");
        } else {
            Object cached = System.getProperties().get("sao.qol.glowBuf");
            if (cached instanceof int[] arr && arr.length >= neededInts) {
                buf = arr;
            } else {
                int allocInts = Math.max(neededInts, 65536 * 5);
                buf = new int[allocInts];
                System.getProperties().put("sao.qol.glowBuf", buf);
            }
            System.getProperties().put("sao.qol.glowActive", buf);
        }
        int cap = buf.length / 5;

        int n = 0;

        // Pass 0: outerBlue [0..outerT], Pass 1: midBlue [0..midT], Pass 2: coreBlue [0..coreT],
        // Pass 3: pulsing outer beacon ring [bOff..bOff+1] around ALL remaining squares/clusters.
        for (int pass = 0; pass < 4; pass++) {
            int d0 = pass == 3 ? bOff : 0;
            int d1 = pass == 0 ? outerT : (pass == 1 ? midT : (pass == 2 ? coreT : (bOff + 1)));
            int color = pass == 0 ? outerBlue : (pass == 1 ? midBlue : (pass == 2 ? coreBlue : ringColor));

            // Merged horizontal exposed edges (top & bottom)
            for (int y = 0; y < hh; y++) {
                int row = y * w;
                // Top edges
                int x = 0;
                while (x < w) {
                    if (mask[row + x] != 0 && (y == 0 || mask[row - w + x] == 0)) {
                        int xStart = x;
                        while (x + 1 < w && mask[row + x + 1] != 0 && (y == 0 || mask[row - w + x + 1] == 0)) {
                            x++;
                        }
                        int sx0 = ix0 + (xStart * drawW) / w;
                        int sx1 = Math.max(sx0 + 1, ix0 + ((x + 1) * drawW) / w);
                        int sy = iy0 + (y * drawH) / hh;
                        boolean leftOpen = xStart == 0
                                || (mask[row + xStart - 1] == 0 && (y == 0 || mask[row - w + xStart - 1] == 0));
                        boolean rightOpen = x == w - 1
                                || (mask[row + x + 1] == 0 && (y == 0 || mask[row - w + x + 1] == 0));
                        int rx0 = leftOpen ? (sx0 - d1) : Math.min(sx1, sx0 + d0);
                        int rx1 = rightOpen ? (sx1 + d1) : Math.max(rx0, sx1 - d0);
                        if (rx1 > rx0 && sy - d0 > sy - d1 && n < cap) {
                            int off = n * 5;
                            buf[off] = rx0;
                            buf[off + 1] = sy - d1;
                            buf[off + 2] = rx1;
                            buf[off + 3] = sy - d0;
                            buf[off + 4] = color;
                            n++;
                        }
                    }
                    x++;
                }
                // Bottom edges
                x = 0;
                while (x < w) {
                    if (mask[row + x] != 0 && (y == hh - 1 || mask[row + w + x] == 0)) {
                        int xStart = x;
                        while (x + 1 < w && mask[row + x + 1] != 0 && (y == hh - 1 || mask[row + w + x + 1] == 0)) {
                            x++;
                        }
                        int sx0 = ix0 + (xStart * drawW) / w;
                        int sx1 = Math.max(sx0 + 1, ix0 + ((x + 1) * drawW) / w);
                        int sy = Math.max(iy0 + (y * drawH) / hh + 1, iy0 + ((y + 1) * drawH) / hh);
                        boolean leftOpen = xStart == 0
                                || (mask[row + xStart - 1] == 0 && (y == hh - 1 || mask[row + w + xStart - 1] == 0));
                        boolean rightOpen = x == w - 1
                                || (mask[row + x + 1] == 0 && (y == hh - 1 || mask[row + w + x + 1] == 0));
                        int rx0 = leftOpen ? (sx0 - d1) : Math.min(sx1, sx0 + d0);
                        int rx1 = rightOpen ? (sx1 + d1) : Math.max(rx0, sx1 - d0);
                        if (rx1 > rx0 && sy + d1 > sy + d0 && n < cap) {
                            int off = n * 5;
                            buf[off] = rx0;
                            buf[off + 1] = sy + d0;
                            buf[off + 2] = rx1;
                            buf[off + 3] = sy + d1;
                            buf[off + 4] = color;
                            n++;
                        }
                    }
                    x++;
                }
            }

            // Merged vertical exposed edges (left & right), exact corner partitioning with zero overlap
            for (int x = 0; x < w; x++) {
                // Left edges
                int y = 0;
                while (y < hh) {
                    int idx = y * w + x;
                    if (mask[idx] != 0 && (x == 0 || mask[idx - 1] == 0)) {
                        int yStart = y;
                        while (y + 1 < hh && mask[(y + 1) * w + x] != 0 && (x == 0 || mask[(y + 1) * w + x - 1] == 0)) {
                            y++;
                        }
                        int sy0 = iy0 + (yStart * drawH) / hh;
                        int sy1 = Math.max(sy0 + 1, iy0 + ((y + 1) * drawH) / hh);
                        int sx = ix0 + (x * drawW) / w;
                        boolean topConcave = x > 0 && yStart > 0 && mask[(yStart - 1) * w + x - 1] != 0;
                        boolean botConcave = x > 0 && y < hh - 1 && mask[(y + 1) * w + x - 1] != 0;
                        int ry0 = topConcave ? Math.min(sy1, sy0 + d1) : (sy0 - d0);
                        int ry1 = botConcave ? Math.max(ry0, sy1 - d1) : (sy1 + d0);
                        if (ry1 > ry0 && sx - d0 > sx - d1 && n < cap) {
                            int off = n * 5;
                            buf[off] = sx - d1;
                            buf[off + 1] = ry0;
                            buf[off + 2] = sx - d0;
                            buf[off + 3] = ry1;
                            buf[off + 4] = color;
                            n++;
                        }
                    }
                    y++;
                }
                // Right edges
                y = 0;
                while (y < hh) {
                    int idx = y * w + x;
                    if (mask[idx] != 0 && (x == w - 1 || mask[idx + 1] == 0)) {
                        int yStart = y;
                        while (y + 1 < hh && mask[(y + 1) * w + x] != 0 && (x == w - 1 || mask[(y + 1) * w + x + 1] == 0)) {
                            y++;
                        }
                        int sy0 = iy0 + (yStart * drawH) / hh;
                        int sy1 = Math.max(sy0 + 1, iy0 + ((y + 1) * drawH) / hh);
                        int sx = Math.max(ix0 + (x * drawW) / w + 1, ix0 + ((x + 1) * drawW) / w);
                        boolean topConcave = x < w - 1 && yStart > 0 && mask[(yStart - 1) * w + x + 1] != 0;
                        boolean botConcave = x < w - 1 && y < hh - 1 && mask[(y + 1) * w + x + 1] != 0;
                        int ry0 = topConcave ? Math.min(sy1, sy0 + d1) : (sy0 - d0);
                        int ry1 = botConcave ? Math.max(ry0, sy1 - d1) : (sy1 + d0);
                        if (ry1 > ry0 && sx + d1 > sx + d0 && n < cap) {
                            int off = n * 5;
                            buf[off] = sx + d0;
                            buf[off + 1] = ry0;
                            buf[off + 2] = sx + d1;
                            buf[off + 3] = ry1;
                            buf[off + 4] = color;
                            n++;
                        }
                    }
                    y++;
                }
            }
        }

        return n;
    }

    private static int pushGlowRect(int count, int x0, int y0, int x1, int y1, int argb) {
        if (count >= MAX_GLOW_RECTS || x1 <= x0 || y1 <= y0) {
            return count;
        }
        int off = count * 5;
        GLOW_RECT_DATA[off] = x0;
        GLOW_RECT_DATA[off + 1] = y0;
        GLOW_RECT_DATA[off + 2] = x1;
        GLOW_RECT_DATA[off + 3] = y1;
        GLOW_RECT_DATA[off + 4] = argb;
        return count + 1;
    }

    public static int[] getRenderPixels() {
        return renderOutPixels;
    }

    public static void updateHoverInspector(
            int cx,
            int cy,
            int selectedColorId,
            int[] canvasComposite,
            int[] docColors,
            int canvasW,
            int canvasH) {
        int[] raw = lastRawRef;
        int[] expected = expectedSaoPixels;
        int w = jsonWidth;
        int hh = jsonHeight;
        if (raw == null || expected == null || w <= 0 || hh <= 0
                || canvasW <= 0 || canvasH <= 0 || cx < 0 || cy < 0 || cx >= canvasW || cy >= canvasH) {
            hoverBannerVisible = false;
            return;
        }

        // Find primary overlay pixel mapping to (cx, cy)
        int oxStart = (cx * w) / canvasW;
        int oyStart = (cy * hh) / canvasH;
        int oxEnd = Math.max(oxStart + 1, ((cx + 1) * w + canvasW - 1) / canvasW);
        int oyEnd = Math.max(oyStart + 1, ((cy + 1) * hh + canvasH - 1) / canvasH);
        if (oxEnd > w) oxEnd = w;
        if (oyEnd > hh) oyEnd = hh;

        int pickedIdx = -1;
        for (int oy = oyStart; oy < oyEnd && pickedIdx < 0; oy++) {
            int cRow = (oy * canvasH) / hh;
            if (cRow != cy) continue;
            for (int ox = oxStart; ox < oxEnd; ox++) {
                if ((ox * canvasW) / w != cx) continue;
                int i = oy * w + ox;
                if (raw[i] != 0) {
                    pickedIdx = i;
                    break;
                }
            }
        }
        if (pickedIdx < 0) {
            hoverBannerVisible = false;
            return;
        }

        int rawTarget = raw[pickedIdx] & 0x00FFFFFF;
        String targetRecipe = lookupRecipe(rawTarget);
        int cIdx = cy * canvasW + cx;
        int paintedId = (canvasComposite != null && cIdx >= 0 && cIdx < canvasComposite.length) ? canvasComposite[cIdx] : 0;

        String brushStatus = "";
        int brushBorder = BORDER_CYAN;
        if (selectedColorId >= 1 && selectedColorId <= MAX_PALETTE_ID) {
            int brushArgb = (selectedColorId <= 16)
                    ? SAO_DYE_ARGB[selectedColorId - 1]
                    : PALETTE_ARGB[selectedColorId];
            if (brushArgb != 0) {
                int brushPaperRgb = blendOverPaper(brushArgb);
                int brushDist;
                if (w > canvasW || hh > canvasH) {
                    brushDist = minCellDistanceSubpixels(raw, expected, w, hh, canvasW, canvasH, cx, cy, brushPaperRgb, brushPaperRgb);
                } else {
                    brushDist = minMatchDistance(brushPaperRgb, brushPaperRgb, rawTarget, expected[pickedIdx] & 0x00FFFFFF);
                }
                if (brushDist <= MATCH_MAX_REDMEAN) {
                    brushStatus = "Brush: OK";
                } else {
                    brushStatus = "Brush: DIFF";
                }
            }
        }

        if (paintedId > 0 && cfgColorCheck && docColors != null && cIdx >= 0 && cIdx < docColors.length) {
            int visibleRgb = docColors[cIdx] & 0x00FFFFFF;
            int topArgb = (paintedId >= 1 && paintedId <= MAX_PALETTE_ID) ? PALETTE_ARGB[paintedId] : 0;
            int topPaperRgb = topArgb != 0 ? blendOverPaper(topArgb) : visibleRgb;
            int bestDist;
            if (w > canvasW || hh > canvasH) {
                bestDist = minCellDistanceSubpixels(raw, expected, w, hh, canvasW, canvasH, cx, cy, visibleRgb, topPaperRgb);
            } else {
                bestDist = minMatchDistance(visibleRgb, topPaperRgb, rawTarget, expected[pickedIdx] & 0x00FFFFFF);
            }
            if (bestDist > MATCH_MAX_REDMEAN) {
                String tag = bestDist <= CLOSE_MAX_REDMEAN ? "CLOSE" : "WRONG";
                String paintedHint = describePaintedColor(paintedId, topArgb, topPaperRgb);
                String text = tag + " - Need: " + targetRecipe + " [Painted: " + paintedHint + "]";
                hoverBannerText = trimAscii(text, 78);
                hoverBannerBorderArgb = bestDist <= CLOSE_MAX_REDMEAN ? BORDER_YELLOW : BORDER_RED;
                hoverBannerVisible = true;
                return;
            }
        }

        String text = "Target: " + targetRecipe + (cfgColorCheck && !brushStatus.isEmpty() ? ("  |  " + brushStatus) : "");
        hoverBannerText = trimAscii(text, 78);
        hoverBannerBorderArgb = brushBorder;
        hoverBannerVisible = true;
    }

    public static boolean hasHoverBanner() {
        return hoverBannerVisible && hoverBannerText != null && !hoverBannerText.isEmpty();
    }

    public static String getHoverBannerText() {
        return hoverBannerText;
    }

    public static int getHoverBannerBorderArgb() {
        return hoverBannerBorderArgb;
    }

    public static int blendOverPaper(int argb) {
        int a = (argb >>> 24) & 0xFF;
        if (a >= 255) {
            return argb & 0x00FFFFFF;
        }
        if (a == 0) {
            return PAPER_RGB;
        }
        int inv = 255 - a;
        int r = (((argb >>> 16) & 0xFF) * a + PAPER_R * inv + 127) / 255;
        int g = (((argb >>> 8) & 0xFF) * a + PAPER_G * inv + 127) / 255;
        int b = ((argb & 0xFF) * a + PAPER_B * inv + 127) / 255;
        return (r << 16) | (g << 8) | b;
    }

    public static int redmeanDist(int rgb1, int rgb2) {
        int r1 = (rgb1 >>> 16) & 0xFF;
        int g1 = (rgb1 >>> 8) & 0xFF;
        int b1 = rgb1 & 0xFF;
        int r2 = (rgb2 >>> 16) & 0xFF;
        int g2 = (rgb2 >>> 8) & 0xFF;
        int b2 = rgb2 & 0xFF;
        return redmeanDistRgb(r1, g1, b1, r2, g2, b2);
    }

    public static int redmeanDistRgb(int r1, int g1, int b1, int r2, int g2, int b2) {
        int rMean = (r1 + r2) >> 1;
        int dr = r1 - r2;
        int dg = g1 - g2;
        int db = b1 - b2;
        return (((512 + rMean) * dr * dr) >> 8) + 4 * dg * dg + (((767 - rMean) * db * db) >> 8);
    }

    /**
     * Searches the full SAO achievable palette (16 pure + 2-jar + 3-jar across 100/75/50/25% opacities)
     * and returns { colorName, recipeWithExplicitOpacity, hex6OfExpectedSaoRgb }.
     */
    public static String[] findBestSaoRecipe(int r, int g, int b) {
        int idx = findBestPaletteIndex(r, g, b);
        int expRgb = PAL_RGB[idx];
        String name = describeColorName(r, g, b, PAL_PURE_NAME[idx]);
        String hex6 = toHex6(expRgb);
        return new String[] { name, PAL_RECIPE[idx], hex6 };
    }

    private static int findBestPaletteIndex(int r, int g, int b) {
        int bestIdx = 0;
        int bestDist = Integer.MAX_VALUE;
        int bestComp = Integer.MAX_VALUE;
        for (int i = 0; i < PAL_COUNT; i++) {
            int c = PAL_RGB[i];
            int d = redmeanDistRgb(r, g, b, (c >>> 16) & 0xFF, (c >>> 8) & 0xFF, c & 0xFF);
            if (d < bestDist || (d == bestDist && PAL_COMPLEXITY[i] < bestComp)) {
                bestDist = d;
                bestComp = PAL_COMPLEXITY[i];
                bestIdx = i;
                if (d == 0 && bestComp <= 101) {
                    break;
                }
            }
        }
        return bestIdx;
    }

    private static int minMatchDistance(int visibleRgb, int topPaperRgb, int rawTargetRgb, int expectedSaoRgb) {
        int d = redmeanDist(visibleRgb, rawTargetRgb);
        int d2 = redmeanDist(visibleRgb, expectedSaoRgb);
        if (d2 < d) d = d2;
        if (topPaperRgb != visibleRgb) {
            int d3 = redmeanDist(topPaperRgb, rawTargetRgb);
            if (d3 < d) d = d3;
            int d4 = redmeanDist(topPaperRgb, expectedSaoRgb);
            if (d4 < d) d = d4;
        }
        return d;
    }

    private static int minCellDistanceSubpixels(
            int[] rawPixels,
            int[] expected,
            int w,
            int hh,
            int canvasW,
            int canvasH,
            int cx,
            int cy,
            int visibleRgb,
            int topPaperRgb) {
        int oxStart = (cx * w) / canvasW;
        int oyStart = (cy * hh) / canvasH;
        int oxEnd = ((cx + 1) * w + canvasW - 1) / canvasW;
        int oyEnd = ((cy + 1) * hh + canvasH - 1) / canvasH;
        if (oxStart < 0) oxStart = 0;
        if (oyStart < 0) oyStart = 0;
        if (oxEnd > w) oxEnd = w;
        if (oyEnd > hh) oyEnd = hh;

        int best = Integer.MAX_VALUE;
        for (int oy = oyStart; oy < oyEnd; oy++) {
            if ((oy * canvasH) / hh != cy) continue;
            int row = oy * w;
            for (int ox = oxStart; ox < oxEnd; ox++) {
                if ((ox * canvasW) / w != cx) continue;
                int i = row + ox;
                int rt = rawPixels[i];
                if (rt == 0) continue;
                int d = minMatchDistance(visibleRgb, topPaperRgb, rt & 0x00FFFFFF, expected[i] & 0x00FFFFFF);
                if (d < best) {
                    best = d;
                    if (best <= MATCH_MAX_REDMEAN) {
                        return best;
                    }
                }
            }
        }
        return best == Integer.MAX_VALUE ? 0 : best;
    }

    private static void computeAndScheduleProgress(
            int[] raw,
            int[] expected,
            int[] canvasComposite,
            int[] docColors,
            int w,
            int hh,
            int canvasW,
            int canvasH) {
        int total = 0;
        int done = 0;
        int cap = 256;
        int mask = cap - 1;
        int[] keys = new int[cap];
        int[] leftCounts = new int[cap];
        int distinct = 0;
        boolean downsampled = (w > canvasW || hh > canvasH);

        for (int oy = 0; oy < hh; oy++) {
            int cy = (oy * canvasH) / hh;
            int oRow = oy * w;
            int cRow = cy * canvasW;
            for (int ox = 0; ox < w; ox++) {
                int idx = oRow + ox;
                int target = raw[idx];
                if (target == 0) {
                    continue;
                }
                total++;
                int cx = (ox * canvasW) / w;
                int cIdx = cRow + cx;
                int colorId = (cIdx >= 0 && cIdx < canvasComposite.length) ? canvasComposite[cIdx] : 0;
                boolean match = false;
                if (colorId > 0 && cIdx >= 0 && cIdx < docColors.length) {
                    int visibleRgb = docColors[cIdx] & 0x00FFFFFF;
                    int topArgb = (colorId >= 1 && colorId <= MAX_PALETTE_ID) ? PALETTE_ARGB[colorId] : 0;
                    int topPaperRgb = topArgb != 0 ? blendOverPaper(topArgb) : visibleRgb;
                    int dist = downsampled
                            ? minCellDistanceSubpixels(raw, expected, w, hh, canvasW, canvasH, cx, cy, visibleRgb, topPaperRgb)
                            : minMatchDistance(visibleRgb, topPaperRgb, target & 0x00FFFFFF, expected[idx] & 0x00FFFFFF);
                    match = dist <= MATCH_MAX_REDMEAN;
                }
                if (match) {
                    done++;
                } else {
                    int rgbKey = target & 0x00FFFFFF;
                    int slotKey = rgbKey == 0 ? 0x01000000 : rgbKey;
                    if (distinct * 2 >= cap) {
                        cap <<= 1;
                        mask = cap - 1;
                        int[] nKeys = new int[cap];
                        int[] nCounts = new int[cap];
                        for (int k = 0; k < keys.length; k++) {
                            if (keys[k] != 0) {
                                int ns = mixHash(keys[k]) & mask;
                                while (nKeys[ns] != 0) {
                                    ns = (ns + 1) & mask;
                                }
                                nKeys[ns] = keys[k];
                                nCounts[ns] = leftCounts[k];
                            }
                        }
                        keys = nKeys;
                        leftCounts = nCounts;
                    }
                    int slot = mixHash(slotKey) & mask;
                    while (true) {
                        if (keys[slot] == 0) {
                            keys[slot] = slotKey;
                            leftCounts[slot] = 1;
                            distinct++;
                            break;
                        }
                        if (keys[slot] == slotKey) {
                            leftCounts[slot]++;
                            break;
                        }
                        slot = (slot + 1) & mask;
                    }
                }
            }
        }

        int left = total - done;
        StringBuilder sb = new StringBuilder(320);
        sb.append("total=").append(total).append('\n');
        sb.append("done=").append(done).append('\n');
        sb.append("left=").append(left).append('\n');
        sb.append("canvasW=").append(canvasW).append('\n');
        sb.append("canvasH=").append(canvasH).append('\n');
        for (int k = 0; k < keys.length; k++) {
            if (keys[k] != 0) {
                int rgb = keys[k] == 0x01000000 ? 0 : keys[k];
                sb.append(toHex6(rgb)).append('=').append(leftCounts[k]).append('\n');
            }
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
                synchronized (PaintingColorCheck.class) {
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
                    synchronized (PaintingColorCheck.class) {
                        progressWriterRunning = false;
                    }
                    return;
                }
            }
        }, "Painting-ProgressWriter");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    private static String lookupRecipe(int rgb) {
        int[] keys = metaKeys;
        String[] recs = metaRecipes;
        if (keys != null && recs != null) {
            int slotKey = rgb == 0 ? 0x01000000 : rgb;
            int slot = findSlot(keys, keys.length - 1, slotKey);
            if (slot >= 0 && recs[slot] != null) {
                return recs[slot];
            }
        }
        int idx = findBestPaletteIndex((rgb >>> 16) & 0xFF, (rgb >>> 8) & 0xFF, rgb & 0xFF);
        return PAL_RECIPE[idx];
    }

    private static String describePaintedColor(int paintedId, int topArgb, int topPaperRgb) {
        int opPct = 100;
        if (paintedId >= 1 && paintedId <= 16) {
            return SAO_DYE_NAMES[paintedId - 1] + " 100%";
        }
        if (topArgb != 0) {
            int a = (topArgb >>> 24) & 0xFF;
            if (a <= 96) opPct = 25;
            else if (a <= 160) opPct = 50;
            else if (a < 250) opPct = 75;
        }
        int r = (topPaperRgb >>> 16) & 0xFF;
        int g = (topPaperRgb >>> 8) & 0xFF;
        int b = topPaperRgb & 0xFF;
        int idx = findBestPaletteIndex(r, g, b);
        String name = describeColorName(r, g, b, PAL_PURE_NAME[idx]);
        return name + " " + opPct + "%";
    }

    private static void parsePaletteRecipesInto(String json, int[] keys, int mask, int[] expMap, String[] recMap) {
        int pKey = json.indexOf("\"palette\"");
        if (pKey < 0) {
            return;
        }
        int brace = json.indexOf('{', pKey + 9);
        if (brace < 0) {
            return;
        }
        int end = findMatchingBrace(json, brace);
        if (end <= brace) {
            return;
        }
        int i = brace + 1;
        while (i < end) {
            int q1 = json.indexOf('"', i);
            if (q1 < 0 || q1 >= end) break;
            int q2 = json.indexOf('"', q1 + 1);
            if (q2 < 0 || q2 >= end) break;
            int entryBrace = json.indexOf('{', q2 + 1);
            if (entryBrace < 0 || entryBrace >= end) break;
            int entryEnd = findMatchingBrace(json, entryBrace);
            if (entryEnd <= entryBrace || entryEnd > end) break;

            int tokLen = q2 - (q1 + 1);
            int rgb = -1;
            if (tokLen == 7 && json.charAt(q1 + 1) == '#') {
                rgb = parseHex6(json, q1 + 2);
            } else if (tokLen == 6) {
                rgb = parseHex6(json, q1 + 1);
            }
            if (rgb >= 0) {
                int slotKey = rgb == 0 ? 0x01000000 : rgb;
                int slot = findSlot(keys, mask, slotKey);
                if (slot >= 0) {
                    String recipeRaw = readJsonStringField(json, entryBrace, entryEnd, "\"recipe\"");
                    if (recipeRaw != null && !recipeRaw.isEmpty()) {
                        int[] parsedExpected = new int[1];
                        String normalized = parseRecipeToSaoRgb(recipeRaw, parsedExpected);
                        if (normalized != null) {
                            expMap[slot] = parsedExpected[0];
                            recMap[slot] = normalized;
                        }
                    }
                }
            }
            i = entryEnd + 1;
        }
    }

    private static String parseRecipeToSaoRgb(String recipe, int[] outExpectedRgb) {
        if (recipe == null || recipe.isBlank()) {
            return null;
        }
        String lower = recipe.toLowerCase();
        int opPct = 100;
        int pctIdx = lower.indexOf('%');
        if (pctIdx > 0) {
            int start = pctIdx - 1;
            while (start >= 0 && (lower.charAt(start) == ' ' || (lower.charAt(start) >= '0' && lower.charAt(start) <= '9'))) {
                start--;
            }
            String numStr = lower.substring(start + 1, pctIdx).trim();
            try {
                int parsedPct = Integer.parseInt(numStr);
                if (parsedPct <= 37) opPct = 25;
                else if (parsedPct <= 62) opPct = 50;
                else if (parsedPct <= 87) opPct = 75;
                else opPct = 100;
            } catch (NumberFormatException ignored) {
            }
        }

        // Strip opacity tail (comma or parenthesis)
        String mixPart = lower;
        int comma = mixPart.indexOf(',');
        if (comma >= 0) mixPart = mixPart.substring(0, comma);
        int paren = mixPart.indexOf('(');
        if (paren >= 0) mixPart = mixPart.substring(0, paren);
        int bracketEnd = mixPart.indexOf(']');
        if (mixPart.trim().startsWith("[") && bracketEnd > 0) {
            mixPart = mixPart.substring(bracketEnd + 1);
        }

        int[] jars = new int[3];
        int[] parts = new int[3];
        int jarCount = 0;
        int totalParts = 0;

        int pos = 0;
        int len = mixPart.length();
        while (pos < len && jarCount < 3) {
            int plus = mixPart.indexOf('+', pos);
            int segEnd = plus < 0 ? len : plus;
            String seg = mixPart.substring(pos, segEnd).trim();
            if (!seg.isEmpty()) {
                int qty = 1;
                int sp = 0;
                while (sp < seg.length() && seg.charAt(sp) >= '0' && seg.charAt(sp) <= '9') {
                    sp++;
                }
                String namePart;
                if (sp > 0) {
                    try {
                        qty = Math.max(1, Integer.parseInt(seg.substring(0, sp)));
                    } catch (NumberFormatException ignored) {
                        qty = 1;
                    }
                    namePart = seg.substring(sp).trim();
                } else {
                    namePart = seg;
                }
                int dyeIdx = matchDyeNameIndex(namePart);
                if (dyeIdx < 0) {
                    return null;
                }
                jars[jarCount] = dyeIdx;
                parts[jarCount] = qty;
                jarCount++;
                totalParts += qty;
            }
            if (plus < 0) break;
            pos = plus + 1;
        }

        if (jarCount == 0 || totalParts <= 0) {
            return null;
        }

        int mr, mg, mb;
        if (jarCount == 1) {
            mr = SAO_DYE_R[jars[0]];
            mg = SAO_DYE_G[jars[0]];
            mb = SAO_DYE_B[jars[0]];
        } else {
            double lr = 0.0, lg = 0.0, lb = 0.0;
            for (int i = 0; i < jarCount; i++) {
                double w = parts[i] / (double) totalParts;
                lr += w * LOG_LIN_R[jars[i]];
                lg += w * LOG_LIN_G[jars[i]];
                lb += w * LOG_LIN_B[jars[i]];
            }
            mr = linearToSrgb(Math.exp(lr));
            mg = linearToSrgb(Math.exp(lg));
            mb = linearToSrgb(Math.exp(lb));
        }

        int a = opPct == 100 ? 255 : (opPct / 25) * 64;
        int br = a == 255 ? mr : (mr * a + PAPER_R * (255 - a) + 127) / 255;
        int bg = a == 255 ? mg : (mg * a + PAPER_G * (255 - a) + 127) / 255;
        int bb = a == 255 ? mb : (mb * a + PAPER_B * (255 - a) + 127) / 255;
        outExpectedRgb[0] = (br << 16) | (bg << 8) | bb;

        StringBuilder sb = new StringBuilder(48);
        for (int i = 0; i < jarCount; i++) {
            if (i > 0) sb.append(" + ");
            sb.append(parts[i]).append(' ').append(SAO_DYE_NAMES[jars[i]]);
        }
        sb.append(" (").append(opPct).append("%)");
        return sb.toString();
    }

    private static int matchDyeNameIndex(String lowerName) {
        if (lowerName == null || lowerName.isEmpty()) {
            return -1;
        }
        String norm = lowerName.replace('_', ' ').trim();
        // Exact match first (so "light blue" doesn't match "blue")
        for (int i = 0; i < 16; i++) {
            if (SAO_DYE_LOWER[i].equals(norm)) {
                return i;
            }
        }
        // Handle optional trailing " dye"
        if (norm.endsWith(" dye")) {
            norm = norm.substring(0, norm.length() - 4).trim();
            for (int i = 0; i < 16; i++) {
                if (SAO_DYE_LOWER[i].equals(norm)) {
                    return i;
                }
            }
        }
        return -1;
    }

    private static int addPaletteEntry(
            int[] tmpRgb,
            int[] tmpOp,
            int[] tmpComp,
            String[] tmpRec,
            String[] tmpPure,
            int[] dedupIdx,
            int dedupMask,
            int count,
            int mr,
            int mg,
            int mb,
            int[] jars,
            int[] parts,
            int jarCount,
            int totalParts,
            String pureName) {
        for (int oIdx = 0; oIdx < OPACITY_PERCENTS.length; oIdx++) {
            int op = OPACITY_PERCENTS[oIdx];
            int a = op == 100 ? 255 : (op / 25) * 64;
            int r = a == 255 ? mr : (mr * a + PAPER_R * (255 - a) + 127) / 255;
            int g = a == 255 ? mg : (mg * a + PAPER_G * (255 - a) + 127) / 255;
            int b = a == 255 ? mb : (mb * a + PAPER_B * (255 - a) + 127) / 255;
            int rgb = (r << 16) | (g << 8) | b;
            int comp = jarCount * 100 + (100 - op) * 2 + totalParts;

            int slotKey = rgb == 0 ? 0x01000000 : rgb;
            int slot = mixHash(slotKey) & dedupMask;
            while (true) {
                int entry = dedupIdx[slot];
                if (entry == 0) {
                    if (count >= tmpRgb.length) {
                        return count;
                    }
                    tmpRgb[count] = rgb;
                    tmpOp[count] = op;
                    tmpComp[count] = comp;
                    tmpRec[count] = formatSortedRecipe(jars, parts, jarCount, op);
                    tmpPure[count] = op == 100 ? pureName : null;
                    dedupIdx[slot] = count + 1;
                    count++;
                    break;
                }
                int existingIdx = entry - 1;
                if (tmpRgb[existingIdx] == rgb) {
                    if (comp < tmpComp[existingIdx]) {
                        tmpOp[existingIdx] = op;
                        tmpComp[existingIdx] = comp;
                        tmpRec[existingIdx] = formatSortedRecipe(jars, parts, jarCount, op);
                        tmpPure[existingIdx] = op == 100 ? pureName : null;
                    }
                    break;
                }
                slot = (slot + 1) & dedupMask;
            }
        }
        return count;
    }

    private static String formatSortedRecipe(int[] jars, int[] parts, int jarCount, int opacity) {
        int[] order = new int[jarCount];
        for (int i = 0; i < jarCount; i++) order[i] = i;
        for (int i = 0; i < jarCount; i++) {
            for (int j = i + 1; j < jarCount; j++) {
                int oi = order[i];
                int oj = order[j];
                if (parts[oj] > parts[oi] || (parts[oj] == parts[oi] && jars[oj] < jars[oi])) {
                    order[i] = oj;
                    order[j] = oi;
                }
            }
        }
        StringBuilder sb = new StringBuilder(48);
        for (int i = 0; i < jarCount; i++) {
            if (i > 0) sb.append(" + ");
            int idx = order[i];
            sb.append(parts[idx]).append(' ').append(SAO_DYE_NAMES[jars[idx]]);
        }
        sb.append(" (").append(opacity).append("%)");
        return sb.toString();
    }

    private static int findMatchingBrace(String json, int openIdx) {
        int depth = 1;
        boolean inStr = false;
        boolean esc = false;
        int len = json.length();
        for (int i = openIdx + 1; i < len; i++) {
            char c = json.charAt(i);
            if (esc) {
                esc = false;
            } else if (c == '\\' && inStr) {
                esc = true;
            } else if (c == '"') {
                inStr = !inStr;
            } else if (!inStr) {
                if (c == '{') depth++;
                else if (c == '}') {
                    depth--;
                    if (depth == 0) return i;
                }
            }
        }
        return -1;
    }

    private static String readJsonStringField(String json, int start, int end, String quotedKey) {
        int k = json.indexOf(quotedKey, start);
        if (k < 0 || k >= end) return null;
        int colon = json.indexOf(':', k + quotedKey.length());
        if (colon < 0 || colon >= end) return null;
        int q1 = json.indexOf('"', colon + 1);
        if (q1 < 0 || q1 >= end) return null;
        int q2 = json.indexOf('"', q1 + 1);
        if (q2 < 0 || q2 > end) return null;
        return json.substring(q1 + 1, q2);
    }

    private static int findSlot(int[] keys, int mask, int slotKey) {
        int slot = mixHash(slotKey) & mask;
        while (true) {
            int cur = keys[slot];
            if (cur == 0) return -1;
            if (cur == slotKey) return slot;
            slot = (slot + 1) & mask;
        }
    }

    private static int mixHash(int x) {
        x ^= (x >>> 16);
        x *= 0x85ebca6b;
        return x ^ (x >>> 13);
    }

    private static double srgbToLinear(int c) {
        double n = c / 255.0;
        return n <= 0.04045 ? n / 12.92 : Math.pow((n + 0.055) / 1.055, 2.4);
    }

    private static int linearToSrgb(double x) {
        double n = x <= 0.0031308 ? x * 12.92 : 1.055 * Math.pow(x, 0.4166666666666667) - 0.055;
        return (int) Math.max(0, Math.min(255, Math.round(n * 255.0)));
    }

    private static int parseHex6(String s, int offset) {
        int val = 0;
        for (int k = 0; k < 6; k++) {
            int d = Character.digit(s.charAt(offset + k), 16);
            if (d < 0) return -1;
            val = (val << 4) | d;
        }
        return val;
    }

    private static String toHex6(int rgb) {
        String hex = Integer.toHexString(rgb & 0x00FFFFFF);
        if (hex.length() >= 6) return hex;
        StringBuilder sb = new StringBuilder(6);
        for (int p = hex.length(); p < 6; p++) sb.append('0');
        sb.append(hex);
        return sb.toString();
    }

    private static String trimAscii(String s, int maxLen) {
        if (s == null) return "";
        String t = s.length() <= maxLen ? s : (s.substring(0, maxLen - 3) + "...");
        return t;
    }

    private static String describeColorName(int r, int g, int b, String pureDyeName) {
        if (pureDyeName != null) return pureDyeName;
        double rn = r / 255.0;
        double gn = g / 255.0;
        double bn = b / 255.0;
        double max = Math.max(rn, Math.max(gn, bn));
        double min = Math.min(rn, Math.min(gn, bn));
        double l = (max + min) / 2.0;
        double d = max - min;
        if (d == 0.0) return neutralName(l);
        double s = d / (1.0 - Math.abs(2.0 * l - 1.0));
        if (s < 0.11) return neutralName(l);
        double hRaw;
        if (max == rn) hRaw = ((gn - bn) / d) % 6.0;
        else if (max == gn) hRaw = (bn - rn) / d + 2.0;
        else hRaw = (rn - gn) / d + 4.0;
        int h = (int) Math.round(hRaw * 60.0);
        if (h < 0) h += 360;

        String hueName;
        if (h < 12 || h >= 348) hueName = h >= 348 ? "Crimson" : "Red";
        else if (h < 22) hueName = l < 0.45 ? "Rust" : "Coral";
        else if (h < 36) hueName = (l < 0.42 && s < 0.65) ? "Brown" : "Orange";
        else if (h < 46) hueName = (l < 0.48 && s < 0.55) ? "Tan" : "Amber";
        else if (h < 54) hueName = (l > 0.78 && s < 0.55) ? "Cream" : "Gold";
        else if (h < 68) hueName = "Yellow";
        else if (h < 96) hueName = "Lime";
        else if (h < 152) hueName = "Green";
        else if (h < 176) hueName = "Teal";
        else if (h < 198) hueName = "Cyan";
        else if (h < 216) hueName = "Sky Blue";
        else if (h < 242) hueName = "Blue";
        else if (h < 268) hueName = "Indigo";
        else if (h < 296) hueName = "Purple";
        else if (h < 322) hueName = "Magenta";
        else if (h < 338) hueName = "Pink";
        else hueName = "Rose";

        String prefix = "";
        if (l < 0.24) prefix = "Deep ";
        else if (l < 0.40) prefix = "Dark ";
        else if (l > 0.82) prefix = "Pale ";
        else if (l > 0.68) prefix = s >= 0.55 ? "Light " : "Pastel ";
        else if (s < 0.34) prefix = "Muted ";
        else if (s < 0.52) prefix = "Soft ";
        else if (s >= 0.80 && l >= 0.45 && l <= 0.65) prefix = "Bright ";
        return prefix + hueName;
    }

    private static String neutralName(double l) {
        if (l < 0.14) return "Black";
        if (l < 0.28) return "Charcoal";
        if (l < 0.45) return "Dark Gray";
        if (l < 0.65) return "Gray";
        if (l < 0.82) return "Silver";
        if (l < 0.94) return "Off-White";
        return "White";
    }
}
