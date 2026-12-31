package fishing;

import java.util.Arrays;
import java.util.Locale;

/**
 * Bootstrap-safe state & draw-command builder for the SAO Aincrad Fishing Minigame HUD.
 * Depends strictly on java.base and contains zero inner classes so hot-reload and
 * clean uninject require only this single class file.
 */
public final class FishingHudHook {

    // Exact SAO Aincrad holographic palette (ARGB)
    private static final int COL_DEEP_NAVY       = 0xEB071522;
    private static final int COL_DEEP_NAVY_SOLID = 0xFF071522;
    private static final int COL_TRACK_DARK      = 0xEE040E17;
    private static final int COL_PANEL_BLUE      = 0xE6102C40;
    private static final int COL_PANEL_SOFT      = 0xC8102C40;
    private static final int COL_HOLO_CYAN       = 0xFF36CFFF;
    private static final int COL_LIGHT_CYAN      = 0xFF8CEBFF;
    private static final int COL_ICE_WHITE       = 0xFFE5F8FF;
    private static final int COL_TEXT_MUTED      = 0xFF8FAFC4;
    private static final int COL_TEXT_DIM        = 0xFF5D7A8E;
    private static final int COL_BORDER_DIM      = 0xAA25445A;
    private static final int COL_GLOW_CYAN       = 0x3636CFFF;
    private static final int COL_GLOW_LIGHT      = 0x488CEBFF;
    private static final int COL_KEY_ACTIVE_BG   = 0xD836CFFF;
    private static final int COL_KEY_TARGET_BG   = 0x5236CFFF;
    private static final int COL_KEY_TELL_BG     = 0x408CEBFF;
    private static final int COL_WARN_CORAL      = 0xFFE57373;
    private static final int COL_WARN_RED        = 0xFFFF4D5E;
    private static final int COL_WARN_BG         = 0x55E57373;
    private static final int COL_WARN_GLOW       = 0x40FF4D5E;
    private static final int COL_CUT_AMBER       = 0xFF8CEBFF;

    // Pre-allocated primitive draw command buffers (zero per-frame allocations)
    private static final int MAX_RECTS = 240;
    private static final int MAX_TEXTS = 24;
    private static final int[] RECT_BUF = new int[MAX_RECTS * 5];
    private static final String[] TEXT_STR_BUF = new String[MAX_TEXTS];
    private static final int[] TEXT_DATA_BUF = new int[MAX_TEXTS * 3];

    private static volatile int rectCount = 0;
    private static volatile int textCount = 0;
    private static volatile int currentToastShift = 0;

    // Bite alert state (from server event packet)
    private static volatile int biteHookId = -1;
    private static volatile long biteTimestampMs = 0L;
    private static volatile int biteRank = 0;

    // Smooth animation state (render thread)
    private static int lastHookId = -1;
    private static long lastFrameNs = 0L;
    private static float smoothFishX = 0f;     // -1.0 (left) .. 0.0 (center) .. +1.0 (right)
    private static float smoothStamina = 1f;
    private static float smoothStrain = 0f;
    private static float comboMeter = 0f;      // 0..1 glow bar when holding the right counter key
    private static int streakTicks = 0;
    private static int wrongFlashTicks = 0;
    private static float animPhase = 0f;

    // Cached layout origin/scale for helper methods during prepareFrame
    private static int curCx = 0;
    private static int curBottomY = 0;
    private static float curScale = 1f;

    private FishingHudHook() {}

    public static boolean isActive() {
        return !"false".equals(System.getProperty("sao.qol.active"));
    }

    public static boolean isMinigameEnabled() {
        return isActive() && !"false".equals(System.getProperty("sao.qol.fishHud"));
    }

    public static boolean isRadarEnabled() {
        return isActive() && !"false".equals(System.getProperty("sao.qol.fishRadar"));
    }

    public static boolean shouldSuppressVanillaFightHint() {
        return isMinigameEnabled();
    }

    public static int getScalePercent() {
        String raw = System.getProperty("sao.qol.fishScale");
        if (raw == null || raw.isEmpty()) {
            return 100;
        }
        try {
            int v = Integer.parseInt(raw.trim());
            return Math.max(75, Math.min(150, v));
        } catch (NumberFormatException ignored) {
            return 100;
        }
    }

    public static int getYOffset() {
        String raw = System.getProperty("sao.qol.fishYOffset");
        if (raw == null || raw.isEmpty()) {
            return 0;
        }
        try {
            int v = Integer.parseInt(raw.trim());
            return Math.max(-120, Math.min(60, v));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    public static void onFishEvent(int hookId, boolean isLocalAngler, int kindOrdinal, int rank) {
        if (!isLocalAngler || !isActive()) {
            return;
        }
        if (kindOrdinal == 0) {
            // BITE
            biteHookId = hookId;
            biteTimestampMs = System.currentTimeMillis();
            biteRank = rank;
        } else {
            // LANDED (1), SNAPPED (2), ESCAPED (3)
            if (biteHookId == hookId || hookId < 0) {
                biteHookId = -1;
                biteTimestampMs = 0L;
                biteRank = 0;
            }
            comboMeter = 0f;
            streakTicks = 0;
            wrongFlashTicks = 0;
        }
    }

    public static int adjustVanillaToastY(int vanillaY) {
        if (!isActive() || (!isMinigameEnabled() && !isRadarEnabled())) {
            return vanillaY;
        }
        int shift = currentToastShift;
        return shift > 0 ? Math.max(12, vanillaY - shift) : vanillaY;
    }

    public static void reset() {
        rectCount = 0;
        textCount = 0;
        currentToastShift = 0;
        Arrays.fill(TEXT_STR_BUF, null);
        biteHookId = -1;
        biteTimestampMs = 0L;
        biteRank = 0;
        lastHookId = -1;
        lastFrameNs = 0L;
        smoothFishX = 0f;
        smoothStamina = 1f;
        smoothStrain = 0f;
        comboMeter = 0f;
        streakTicks = 0;
        wrongFlashTicks = 0;
        animPhase = 0f;
    }

    public static int getRectCount() {
        if (!isActive() || (!isMinigameEnabled() && !isRadarEnabled())) {
            return 0;
        }
        return rectCount;
    }

    public static int[] getRectBuffer() {
        return RECT_BUF;
    }

    public static int getTextCount() {
        if (!isActive() || (!isMinigameEnabled() && !isRadarEnabled())) {
            return 0;
        }
        return textCount;
    }

    /** Clears draw buffer counts immediately after one render pass so buffers can never double-draw. */
    public static void finishFrameDraw() {
        rectCount = 0;
        textCount = 0;
    }

    public static String[] getTextStrings() {
        return TEXT_STR_BUF;
    }

    public static int[] getTextData() {
        return TEXT_DATA_BUF;
    }

    /**
     * Updates smooth animation state and builds the full draw command buffer for the current frame.
     *
     * @param phaseOrd        -1 = none, 0 = APPROACH, 1 = NIBBLE, 2 = FIGHT
     * @param modeOrd         0 = REST, 1 = TELL, 2 = RUN, 3 = SPENT
     * @param runOrd          0 = AWAY, 1 = LEFT, 2 = RIGHT
     * @param clientKeysMask  1 = A, 2 = D, 4 = S (0ms instant client input)
     * @param serverPullsMask 1 = A, 2 = D, 4 = S, 8 = Cut (server echoed)
     * @return pixels to shift SAO's vanilla toast upward so it never overlaps the minigame HUD
     */
    public static int prepareFrame(
            int guiW,
            int guiH,
            int hookId,
            int phaseOrd,
            int modeOrd,
            int runOrd,
            float tension,
            float strain,
            float stamina,
            double distMeters,
            int clientKeysMask,
            int serverPullsMask,
            int nibbles,
            float nibblePulse,
            int cutHoldTicks,
            float partialTick) {
        rectCount = 0;
        textCount = 0;

        if (!isActive() || phaseOrd < 0 || hookId < 0) {
            if (lastHookId != -1) {
                smoothFishX = 0f;
                smoothStamina = 1f;
                smoothStrain = 0f;
                comboMeter = 0f;
                streakTicks = 0;
                wrongFlashTicks = 0;
                lastHookId = -1;
            }
            lastFrameNs = System.nanoTime();
            currentToastShift = 0;
            return 0;
        }

        long nowNs = System.nanoTime();
        float dt = (lastFrameNs == 0L) ? 0.016f : ((nowNs - lastFrameNs) / 1_000_000_000f);
        lastFrameNs = nowNs;
        if (dt < 0.001f) dt = 0.001f;
        if (dt > 0.1f) dt = 0.1f;
        animPhase += dt;

        if (hookId != lastHookId) {
            lastHookId = hookId;
            smoothFishX = 0f;
            smoothStamina = clamp01(stamina);
            smoothStrain = clamp01(strain);
            comboMeter = 0f;
            streakTicks = 0;
            wrongFlashTicks = 0;
        }

        curCx = guiW / 2;
        curScale = getScalePercent() / 100f;
        curBottomY = guiH - 58 + getYOffset();

        // APPROACH (0) or NIBBLE (1) -> Bite & Approach Radar
        if (phaseOrd == 0 || phaseOrd == 1) {
            if (!isRadarEnabled()) {
                currentToastShift = 0;
                return 0;
            }
            long nowMs = System.currentTimeMillis();
            boolean biteActive = (biteHookId == hookId) && (nowMs - biteTimestampMs) < 2600L;
            buildRadarHud(biteActive, phaseOrd, nibbles, nibblePulse);
            int shift = Math.round(36 * curScale);
            currentToastShift = shift;
            return shift;
        }

        // FIGHT (2) -> Full A / S / D Interactive Minigame HUD
        if (phaseOrd != 2 || !isMinigameEnabled()) {
            currentToastShift = 0;
            return 0;
        }

        // Clear stale bite flash once hooked into fight
        if (biteHookId == hookId) {
            biteHookId = -1;
            biteTimestampMs = 0L;
        }

        float clampedStrain = clamp01(strain);
        float clampedStamina = clamp01(stamina);
        float lerpRate = 1f - (float) Math.exp(-dt * 12f);
        smoothStrain += (clampedStrain - smoothStrain) * lerpRate;
        smoothStamina += (clampedStamina - smoothStamina) * lerpRate;

        // Determine exact optimal counter key from verified SAO physics:
        // Fish LEFT (1) -> Hold D (2)
        // Fish RIGHT (2) -> Hold A (1)
        // Fish AWAY (0) / REST / SPENT -> Hold S (4)
        int reqKey;
        String headerText;
        int headerColor = COL_ICE_WHITE;
        float targetFishX = 0f;
        boolean isRun = (modeOrd == 2);
        boolean isTell = (modeOrd == 1);
        boolean isSpent = (modeOrd == 3);

        if (isRun || isTell) {
            if (runOrd == 1) targetFishX = -0.78f;
            else if (runOrd == 2) targetFishX = 0.78f;
            else targetFishX = 0f;
        } else if (isSpent) {
            targetFishX = (float) Math.sin(animPhase * 2.0f) * 0.08f;
        } else {
            targetFishX = (float) Math.sin(animPhase * 1.4f) * 0.16f;
        }
        float fishLerp = 1f - (float) Math.exp(-dt * (isRun ? 14f : isTell ? 9f : 5f));
        smoothFishX += (targetFishX - smoothFishX) * fishLerp;

        if (isRun) {
            if (runOrd == 1) {
                reqKey = 2; // D
                headerText = "FISH LEFT  >>  HOLD [D]";
                headerColor = COL_LIGHT_CYAN;
            } else if (runOrd == 2) {
                reqKey = 1; // A
                headerText = "HOLD [A]  <<  FISH RIGHT";
                headerColor = COL_LIGHT_CYAN;
            } else {
                reqKey = 4; // S
                headerText = "FISH AWAY  --  HOLD [S]";
                headerColor = COL_LIGHT_CYAN;
            }
        } else if (isTell) {
            if (runOrd == 1) {
                reqKey = 2; // D
                headerText = "SURGE LEFT  >>  READY [D]";
                headerColor = COL_ICE_WHITE;
            } else if (runOrd == 2) {
                reqKey = 1; // A
                headerText = "READY [A]  <<  SURGE RIGHT";
                headerColor = COL_ICE_WHITE;
            } else {
                reqKey = 4; // S
                headerText = "SURGE AWAY  --  READY [S]";
                headerColor = COL_ICE_WHITE;
            }
        } else if (isSpent) {
            reqKey = 4; // S
            headerText = "FISH TIRED  --  HOLD [S] LAND!";
            headerColor = COL_LIGHT_CYAN;
        } else {
            reqKey = 4; // S
            headerText = "RESTING  --  HOLD [S] REEL IN";
            headerColor = COL_ICE_WHITE;
        }

        int activeKeys = (clientKeysMask != 0) ? clientKeysMask : (serverPullsMask & 7);
        boolean wrongKeyPressed = false;
        boolean matching;
        if (isRun) {
            boolean hasReq = (activeKeys & reqKey) != 0;
            boolean hasBothSides = (activeKeys & 3) == 3;
            boolean wrongSide = (reqKey == 2 && (activeKeys & 1) != 0)
                    || (reqKey == 1 && (activeKeys & 2) != 0);
            matching = hasReq && !hasBothSides && !wrongSide;
            wrongKeyPressed = wrongSide || hasBothSides;
        } else {
            matching = (activeKeys & reqKey) != 0;
        }

        if (wrongKeyPressed) {
            wrongFlashTicks = 8;
            comboMeter = Math.max(0f, comboMeter - dt * 2.8f);
            streakTicks = 0;
        } else {
            if (wrongFlashTicks > 0) wrongFlashTicks--;
            if (matching) {
                comboMeter = Math.min(1f, comboMeter + dt * 2.2f);
                if (streakTicks < 9999) streakTicks++;
            } else {
                comboMeter = Math.max(0f, comboMeter - dt * 1.4f);
                streakTicks = 0;
            }
        }

        buildFightHud(
                headerText,
                headerColor,
                reqKey,
                activeKeys,
                matching,
                wrongKeyPressed,
                isRun,
                isTell,
                isSpent,
                runOrd,
                tension,
                smoothStrain,
                smoothStamina,
                distMeters,
                cutHoldTicks);

        int shift = Math.round(58 * curScale);
        currentToastShift = shift;
        return shift;
    }

    private static void buildRadarHud(boolean biteActive, int phaseOrd, int nibbles, float nibblePulse) {
        int w = sc(biteActive ? 178 : 162);
        int h = sc(biteActive ? 30 : 26);
        int x1 = curCx - w / 2;
        int x2 = x1 + w;
        int y2 = curBottomY;
        int y1 = y2 - h;

        float pulse = 0.5f + 0.5f * (float) Math.sin(animPhase * (biteActive ? 14f : 5f));
        int borderCol = biteActive
                ? (pulse > 0.45f ? COL_LIGHT_CYAN : COL_HOLO_CYAN)
                : (nibblePulse > 0.2f ? COL_LIGHT_CYAN : COL_HOLO_CYAN);
        int glowCol = biteActive
                ? withAlpha(COL_LIGHT_CYAN, 70 + Math.round(pulse * 55))
                : withAlpha(COL_HOLO_CYAN, 38 + Math.round(nibblePulse * 55));

        // Outer glow & panel frame
        addRect(x1 - 2, y1 - 2, x2 + 2, y2 + 2, glowCol);
        addRect(x1, y1, x2, y2, COL_DEEP_NAVY);
        addBorder(x1, y1, x2, y2, borderCol);

        // Header bar accent
        addRect(x1 + 1, y1 + 1, x2 - 1, y1 + sc(13), COL_PANEL_SOFT);

        String title;
        int titleCol;
        if (biteActive) {
            if (biteRank >= 3) {
                title = "BOSS BITE! [RIGHT-CLICK]";
                titleCol = COL_LIGHT_CYAN;
            } else if (biteRank == 2) {
                title = "RARE BITE! [RIGHT-CLICK]";
                titleCol = COL_LIGHT_CYAN;
            } else {
                title = "HOOK NOW! [RIGHT-CLICK]";
                titleCol = COL_ICE_WHITE;
            }
        } else if (phaseOrd == 1) {
            title = "FISH NIBBLING... WAIT";
            titleCol = nibblePulse > 0.2f ? COL_LIGHT_CYAN : COL_ICE_WHITE;
        } else {
            title = "FISH APPROACHING BOBBER";
            titleCol = COL_TEXT_MUTED;
        }
        addText(title, curCx, y1 + Math.max(2, (sc(13) - 8) / 2), titleCol);

        // Radar track at bottom
        int padX = sc(10);
        int tx1 = x1 + padX;
        int tx2 = x2 - padX;
        int trackH = Math.max(4, sc(5));
        int ty2 = y2 - Math.max(4, sc(5));
        int ty1 = ty2 - trackH;
        addRect(tx1, ty1, tx2, ty2, COL_TRACK_DARK);
        addBorder(tx1, ty1, tx2, ty2, COL_BORDER_DIM);

        int midX = (tx1 + tx2) / 2;
        if (biteActive) {
            int span = Math.round(((tx2 - tx1) / 2f - 2) * (0.35f + 0.65f * pulse));
            addRect(midX - span, ty1 + 1, midX + span, ty2 - 1, withAlpha(COL_HOLO_CYAN, 170));
            addRect(midX - 2, ty1 - 1, midX + 2, ty2 + 1, COL_ICE_WHITE);
        } else if (phaseOrd == 1) {
            // Show nibble pips + bobber pulse ring
            int pipCount = Math.max(1, Math.min(4, nibbles));
            int pipW = Math.max(5, sc(12));
            int gap = Math.max(3, sc(5));
            int totalW = 4 * pipW + 3 * gap;
            int px = curCx - totalW / 2;
            for (int i = 0; i < 4; i++) {
                int col = (i < pipCount)
                        ? (nibblePulse > 0.2f && i == pipCount - 1 ? COL_LIGHT_CYAN : COL_HOLO_CYAN)
                        : COL_PANEL_BLUE;
                addRect(px, ty1 + 1, px + pipW, ty2 - 1, col);
                px += pipW + gap;
            }
        } else {
            // Animated swimming blip gliding toward bobber center
            float wave = (float) Math.sin(animPhase * 2.8f) * 0.42f;
            int blipX = Math.round(midX + wave * (tx2 - tx1 - 12));
            int bw = Math.max(6, sc(10));
            addRect(blipX - bw / 2, ty1 + 1, blipX + bw / 2, ty2 - 1, COL_HOLO_CYAN);
            addRect(midX - 1, ty1, midX + 1, ty2, COL_LIGHT_CYAN);
        }
    }

    private static void buildFightHud(
            String headerText,
            int headerColor,
            int reqKey,
            int activeKeys,
            boolean matching,
            boolean wrongKeyPressed,
            boolean isRun,
            boolean isTell,
            boolean isSpent,
            int runOrd,
            float tension,
            float strain,
            float stamina,
            double distMeters,
            int cutHoldTicks) {
        int w = sc(218);
        int h = sc(55);
        int x1 = curCx - w / 2;
        int x2 = x1 + w;
        int y2 = curBottomY;
        int y1 = y2 - h;

        float pulse = 0.5f + 0.5f * (float) Math.sin(animPhase * (isTell ? 12f : 7f));

        int frameBorder = wrongFlashTicks > 0 ? COL_WARN_CORAL : (matching ? COL_LIGHT_CYAN : COL_HOLO_CYAN);
        int outerGlow = matching ? COL_GLOW_LIGHT : COL_GLOW_CYAN;

        // Outer holographic glow & main Deep Navy panel
        addRect(x1 - 2, y1 - 2, x2 + 2, y2 + 2, outerGlow);
        addRect(x1, y1, x2, y2, COL_DEEP_NAVY);
        addBorder(x1, y1, x2, y2, frameBorder);

        // Corner accent brackets (classic SAO Aincrad frame styling)
        int brk = Math.max(4, sc(6));
        addRect(x1 - 1, y1 - 1, x1 + brk, y1 + 1, frameBorder);
        addRect(x1 - 1, y1 - 1, x1 + 1, y1 + brk, frameBorder);
        addRect(x2 - brk, y1 - 1, x2 + 1, y1 + 1, frameBorder);
        addRect(x2 - 1, y1 - 1, x2 + 1, y1 + brk, frameBorder);
        addRect(x1 - 1, y2 - 1, x1 + brk, y2 + 1, frameBorder);
        addRect(x1 - 1, y2 - brk, x1 + 1, y2 + 1, frameBorder);
        addRect(x2 - brk, y2 - 1, x2 + 1, y2 + 1, frameBorder);
        addRect(x2 - 1, y2 - brk, x2 + 1, y2 + 1, frameBorder);

        // 1) Top header bar (Panel Blue)
        int hdrH = sc(14);
        addRect(x1 + 1, y1 + 1, x2 - 1, y1 + hdrH, COL_PANEL_BLUE);
        addRect(x1 + 1, y1 + hdrH, x2 - 1, y1 + hdrH + 1, withAlpha(frameBorder, 140));
        // Combo progress underline across header divider when matching!
        if (comboMeter > 0.02f) {
            int cw = Math.round((w - 2) * comboMeter);
            addRect(curCx - cw / 2, y1 + hdrH - 1, curCx + cw / 2, y1 + hdrH + 1, COL_LIGHT_CYAN);
        }
        int distPad = sc(24);
        addText(headerText, curCx - sc(10), y1 + Math.max(2, (hdrH - 8) / 2), headerColor);
        String distText = String.format(Locale.ROOT, "%.1fm", Math.max(0.0, distMeters));
        addText(distText, x2 - distPad + sc(6), y1 + Math.max(2, (hdrH - 8) / 2), COL_ICE_WHITE);

        // 2) Animated Fish Battle Lane
        int laneX1 = x1 + sc(8);
        int laneX2 = x2 - sc(8);
        int laneY1 = y1 + hdrH + sc(4);
        int laneY2 = laneY1 + sc(13);
        int laneMidX = (laneX1 + laneX2) / 2;
        int laneMidY = (laneY1 + laneY2) / 2;

        addRect(laneX1, laneY1, laneX2, laneY2, COL_TRACK_DARK);
        addBorder(laneX1, laneY1, laneX2, laneY2, COL_BORDER_DIM);

        // Active directional highlight zone inside track
        int thirdW = (laneX2 - laneX1 - 2) / 3;
        if (isRun || isTell) {
            int zoneAlpha = isRun ? (70 + Math.round(pulse * 50)) : (35 + Math.round(pulse * 65));
            int zoneCol = withAlpha(isRun ? COL_HOLO_CYAN : COL_LIGHT_CYAN, zoneAlpha);
            if (runOrd == 1) {
                addRect(laneX1 + 1, laneY1 + 1, laneX1 + 1 + thirdW, laneY2 - 1, zoneCol);
            } else if (runOrd == 2) {
                addRect(laneX2 - 1 - thirdW, laneY1 + 1, laneX2 - 1, laneY2 - 1, zoneCol);
            } else {
                addRect(laneMidX - thirdW / 2, laneY1 + 1, laneMidX + thirdW / 2, laneY2 - 1, zoneCol);
            }
        } else if (isSpent) {
            addRect(laneMidX - thirdW / 2, laneY1 + 1, laneMidX + thirdW / 2, laneY2 - 1,
                    withAlpha(COL_LIGHT_CYAN, 40 + Math.round(pulse * 40)));
        }

        // Subtle center guide tick
        addRect(laneMidX, laneY1 + 1, laneMidX + 1, laneY2 - 1, withAlpha(COL_TEXT_DIM, 130));

        // Animated pixel-art holographic fish avatar on the lane
        int usableHalf = Math.max(12, (laneX2 - laneX1) / 2 - sc(10));
        int fishX = laneMidX + Math.round(smoothFishX * usableHalf);
        int bobY = Math.round((float) Math.sin(animPhase * (isRun ? 18f : 4f)) * (isRun ? 1.5f : 0.7f));
        int fishY = laneMidY + bobY;
        boolean facingLeft = (runOrd == 1 && (isRun || isTell));
        drawPixelFish(fishX, fishY, facingLeft, isRun ? COL_LIGHT_CYAN : COL_HOLO_CYAN);

        // Wake trail bars behind fish when running
        if (isRun) {
            int dirSign = facingLeft ? 1 : -1;
            int wCol = withAlpha(COL_LIGHT_CYAN, 110 + Math.round(pulse * 70));
            for (int i = 1; i <= 3; i++) {
                int wx = fishX + dirSign * (sc(6) + i * sc(4));
                if (wx > laneX1 + 2 && wx < laneX2 - 2) {
                    int wh = Math.max(1, 4 - i);
                    addRect(wx, fishY - wh, wx + 2, fishY + wh, wCol);
                }
            }
        }

        // 3) Arcade Key Trio: [ A ]   [ S ]   [ D ]
        int keyRowY1 = laneY2 + sc(4);
        int keyH = sc(16);
        int keyW = sc(54);
        int keyGap = sc(10);
        int totalKeysW = keyW * 3 + keyGap * 2;
        int kxA = curCx - totalKeysW / 2;
        int kxS = kxA + keyW + keyGap;
        int kxD = kxS + keyW + keyGap;

        drawKeyCap(kxA, keyRowY1, keyW, keyH, "A", 1, reqKey, activeKeys, isTell, isRun, pulse);
        drawKeyCap(kxS, keyRowY1, keyW, keyH, "S", 4, reqKey, activeKeys, isTell, isRun, pulse);
        drawKeyCap(kxD, keyRowY1, keyW, keyH, "D", 2, reqKey, activeKeys, isTell, isRun, pulse);

        // Optional cut-line hold bar at very bottom if player is holding Right-Click to cut
        if (cutHoldTicks > 0) {
            float cutProg = clamp01((cutHoldTicks + 0.0f) / 16f);
            int barW = Math.round((w - 4) * cutProg);
            addRect(x1 + 2, y2 + 2, x2 - 2, y2 + 5, COL_DEEP_NAVY);
            addRect(x1 + 2, y2 + 2, x1 + 2 + barW, y2 + 5, COL_CUT_AMBER);
        }
    }

    private static void drawKeyCap(
            int x1,
            int y1,
            int w,
            int h,
            String keyLabel,
            int keyBit,
            int reqKey,
            int activeKeys,
            boolean isTell,
            boolean isRun,
            float pulse) {
        int x2 = x1 + w;
        int y2 = y1 + h;
        boolean isTarget = (reqKey == keyBit);
        boolean isHeld = (activeKeys & keyBit) != 0;
        boolean isWrong = isHeld && ((isRun && !isTarget && keyBit != 4)
                || (isRun && reqKey == 2 && keyBit == 1)
                || (isRun && reqKey == 1 && keyBit == 2));
        boolean isPerfect = isTarget && isHeld && !isWrong;

        int bg;
        int border;
        int textCol;
        int keyCenterX = (x1 + x2) / 2;
        int keyCenterY = (y1 + y2) / 2;

        if (isWrong) {
            bg = COL_WARN_BG;
            border = COL_WARN_RED;
            textCol = COL_ICE_WHITE;
            addRect(x1 - 1, y1 - 1, x2 + 1, y2 + 1, COL_WARN_GLOW);
        } else if (isPerfect) {
            bg = COL_KEY_ACTIVE_BG;
            border = COL_ICE_WHITE;
            textCol = COL_DEEP_NAVY_SOLID;
            addRect(x1 - 1, y1 - 1, x2 + 1, y2 + 1, COL_GLOW_LIGHT);
        } else if (isTarget) {
            bg = isTell ? COL_KEY_TELL_BG : COL_KEY_TARGET_BG;
            border = pulse > 0.45f ? COL_LIGHT_CYAN : COL_HOLO_CYAN;
            textCol = COL_ICE_WHITE;
            addRect(x1 - 1, y1 - 1, x2 + 1, y2 + 1, withAlpha(COL_HOLO_CYAN, 48 + Math.round(pulse * 56)));
        } else if (isHeld) {
            bg = withAlpha(COL_PANEL_BLUE, 240);
            border = COL_HOLO_CYAN;
            textCol = COL_ICE_WHITE;
        } else {
            bg = COL_PANEL_SOFT;
            border = COL_BORDER_DIM;
            textCol = COL_TEXT_DIM;
        }

        addRect(x1, y1, x2, y2, bg);
        addBorder(x1, y1, x2, y2, border);

        // Tactile keycap accents & crisp pixel icons (zero missing-glyph Unicode characters)
        if (isPerfect) {
            addRect(x1 + 1, y1 + 1, x2 - 1, y1 + 2, withAlpha(COL_LIGHT_CYAN, 220));
            drawPixelCheck(x2 - sc(10), keyCenterY - 2, COL_DEEP_NAVY_SOLID);
        } else if (isTarget) {
            int barCol = pulse > 0.45f ? COL_LIGHT_CYAN : COL_HOLO_CYAN;
            addRect(x1 + 2, y1 + 1, x2 - 2, y1 + 2, withAlpha(barCol, 190));
            addRect(x1 + 2, y2 - 2, x2 - 2, y2 - 1, withAlpha(barCol, 210));
            int slide = Math.round(pulse * sc(2));
            int chevCol = pulse > 0.35f ? COL_LIGHT_CYAN : COL_HOLO_CYAN;
            drawPixelChevron(x1 + sc(9) + slide, keyCenterY, 1, chevCol);
            drawPixelChevron(x2 - sc(9) - slide, keyCenterY, -1, chevCol);
        } else if (isWrong) {
            int markX = x2 - sc(9);
            addRect(markX, keyCenterY - 3, markX + 1, keyCenterY + 1, COL_ICE_WHITE);
            addRect(markX, keyCenterY + 2, markX + 1, keyCenterY + 3, COL_ICE_WHITE);
        } else {
            addRect(x1 + 1, y2 - 2, x2 - 1, y2 - 1, withAlpha(COL_DEEP_NAVY_SOLID, 165));
        }

        addText(keyLabel, keyCenterX, y1 + Math.max(1, (h - 8) / 2), textCol);
    }

    /** Draws a crisp 5px-tall pixel chevron pointing right (dir=+1) or left (dir=-1). */
    private static void drawPixelChevron(int cx, int cy, int dir, int color) {
        addRect(cx - dir * 2, cy - 2, cx - dir * 2 + 1, cy - 1, color);
        addRect(cx - dir * 1, cy - 1, cx - dir * 1 + 1, cy, color);
        addRect(cx, cy, cx + 1, cy + 1, color);
        addRect(cx - dir * 1, cy + 1, cx - dir * 1 + 1, cy + 2, color);
        addRect(cx - dir * 2, cy + 2, cx - dir * 2 + 1, cy + 3, color);
    }

    /** Draws a crisp pixel checkmark anchored near its left tip. */
    private static void drawPixelCheck(int x, int y, int color) {
        addRect(x, y + 2, x + 1, y + 3, color);
        addRect(x + 1, y + 3, x + 2, y + 4, color);
        addRect(x + 2, y + 2, x + 3, y + 3, color);
        addRect(x + 3, y + 1, x + 4, y + 2, color);
        addRect(x + 4, y, x + 5, y + 1, color);
    }

    private static void drawPixelFish(int cx, int cy, boolean facingLeft, int color) {
        int dir = facingLeft ? -1 : 1;
        // Body
        addRect(cx - 4, cy - 2, cx + 4, cy + 2, color);
        // Nose
        addRect(cx + dir * 4, cy - 1, cx + dir * 6, cy + 1, color);
        // Tail fin
        addRect(cx - dir * 7, cy - 3, cx - dir * 4, cy - 1, withAlpha(color, 210));
        addRect(cx - dir * 7, cy + 1, cx - dir * 4, cy + 3, withAlpha(color, 210));
        addRect(cx - dir * 5, cy - 1, cx - dir * 4, cy + 1, color);
        // Eye
        addRect(cx + dir * 2, cy - 1, cx + dir * 3, cy, COL_DEEP_NAVY_SOLID);
    }

    private static int sc(int px) {
        return Math.max(1, Math.round(px * curScale));
    }

    private static void addRect(int x1, int y1, int x2, int y2, int argb) {
        if (rectCount >= MAX_RECTS || x2 <= x1 || y2 <= y1) {
            return;
        }
        int b = rectCount * 5;
        RECT_BUF[b] = x1;
        RECT_BUF[b + 1] = y1;
        RECT_BUF[b + 2] = x2;
        RECT_BUF[b + 3] = y2;
        RECT_BUF[b + 4] = argb;
        rectCount++;
    }

    private static void addBorder(int x1, int y1, int x2, int y2, int argb) {
        addRect(x1, y1, x2, y1 + 1, argb);
        addRect(x1, y2 - 1, x2, y2, argb);
        addRect(x1, y1 + 1, x1 + 1, y2 - 1, argb);
        addRect(x2 - 1, y1 + 1, x2, y2 - 1, argb);
    }

    private static void addText(String str, int centerX, int y, int argb) {
        if (textCount >= MAX_TEXTS || str == null || str.isEmpty()) {
            return;
        }
        TEXT_STR_BUF[textCount] = str;
        int b = textCount * 3;
        TEXT_DATA_BUF[b] = centerX;
        TEXT_DATA_BUF[b + 1] = y;
        TEXT_DATA_BUF[b + 2] = argb;
        textCount++;
    }

    private static float clamp01(float v) {
        if (Float.isNaN(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }

    private static int withAlpha(int rgb, int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        return (a << 24) | (rgb & 0x00FFFFFF);
    }
}
