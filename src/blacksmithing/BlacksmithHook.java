package blacksmithing;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Bootstrap-loaded 3D spherical orbit, screen-plane pan, and hybrid distance + optical FOV zoom
 * state for the Sword Art Offline blacksmithing forging screen.
 * MUST ONLY depend on java.base classes so NeoForge's ModuleClassLoader can invoke it safely.
 */
public final class BlacksmithHook {

    private static final Path CONFIG_FILE = Path.of(System.getProperty("java.io.tmpdir"), "Painting-overlay-cfg.txt");
    private static volatile boolean watcherStarted = false;
    private static volatile long lastCfgMtime = -1L;

    public static final float MIN_ZOOM = 0.015f;
    public static final float MAX_ZOOM = 2.40f;
    public static final float DIST_FLOOR = 0.42f;
    public static final float ZOOM_STEP = 1.22f;
    public static final float MIN_EFFECTIVE_FOV = 2.2f;
    public static final float MAX_EFFECTIVE_FOV = 110.0f;

    /** Scratch buffers populated by GLFW.glfwGetCursorPos(window, CURSOR_X, CURSOR_Y). */
    public static final double[] CURSOR_X = new double[1];
    public static final double[] CURSOR_Y = new double[1];

    private static volatile boolean zoomEnabled = true;
    private static volatile boolean orbitEnabled = true;
    private static volatile int lastResetSeq = 0;
    private static volatile boolean pendingVanillaFieldReset = false;

    private static volatile long activeAnvilPosLong = Long.MIN_VALUE;
    private static volatile long lastExitMillis = 0L;

    private static volatile float targetZoom = 1.0f;
    private static volatile float smoothFovScale = 1.0f;
    private static volatile long lastFovNanos = 0L;
    private static volatile float nextTargetPanX = -8.0f;

    private static volatile float scrollLocalZ = 8.0f;
    private static volatile long lastScrollLocalNanos = 0L;

    private static volatile double baseTargetX = 0.0;
    private static volatile double baseTargetY = 0.0;
    private static volatile double baseTargetZ = 0.0;
    private static volatile double baseCamX = 0.0;
    private static volatile double baseCamY = 0.0;
    private static volatile double baseCamZ = 0.0;
    private static volatile boolean hasBaseTarget = false;

    private static volatile float targetYawOffset = 0.0f;
    private static volatile float targetPitchOffset = 0.0f;
    private static volatile float smoothYawOffset = 0.0f;
    private static volatile float smoothPitchOffset = 0.0f;

    private static volatile double targetPanWX = 0.0;
    private static volatile double targetPanWY = 0.0;
    private static volatile double targetPanWZ = 0.0;
    private static volatile double smoothPanWX = 0.0;
    private static volatile double smoothPanWY = 0.0;
    private static volatile double smoothPanWZ = 0.0;
    private static volatile boolean manualPanActive = false;

    private static volatile long lastPoseNanos = 0L;
    private static volatile double lastOrbitRadius = 1.425;
    private static volatile float lastFinalYaw = 0.0f;
    private static volatile float lastFinalPitch = 75.0f;
    private static volatile float lastEffectiveFov = 70.0f;
    private static volatile int lastPhysWinH = 1080;

    private static volatile boolean rightDown = false;
    private static volatile boolean rightDragged = false;
    private static volatile boolean pressCursorPending = false;
    private static volatile double pressX = 0.0;
    private static volatile double pressY = 0.0;
    private static volatile double lastX = 0.0;
    private static volatile double lastY = 0.0;
    private static volatile boolean replayingRightClick = false;

    private BlacksmithHook() {}

    public static void ensureWatcher() {
        if (watcherStarted) {
            return;
        }
        synchronized (BlacksmithHook.class) {
            if (watcherStarted) {
                return;
            }
            watcherStarted = true;
            pollConfigOnce();
            Thread t = new Thread(() -> {
                while (true) {
                    try {
                        Thread.sleep(250L);
                        pollConfigOnce();
                    } catch (InterruptedException e) {
                        return;
                    } catch (Throwable ignored) {
                    }
                }
            }, "SAO-QoL-BlacksmithCfgWatcher");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            t.start();
        }
    }

    private static void pollConfigOnce() {
        if ("false".equals(System.getProperty("sao.qol.active"))) {
            zoomEnabled = false;
            orbitEnabled = false;
            lastCfgMtime = -1L;
            return;
        }
        try {
            if (!Files.isRegularFile(CONFIG_FILE)) {
                return;
            }
            long mtime = Files.getLastModifiedTime(CONFIG_FILE).toMillis();
            if (mtime == lastCfgMtime) {
                return;
            }
            String cfg = Files.readString(CONFIG_FILE, StandardCharsets.UTF_8);
            lastCfgMtime = mtime;
            boolean nextZoom = zoomEnabled;
            boolean nextOrbit = orbitEnabled;
            int nextReset = lastResetSeq;
            int start = 0;
            int len = cfg.length();
            while (start < len) {
                int nl = cfg.indexOf('\n', start);
                String line = (nl < 0 ? cfg.substring(start) : cfg.substring(start, nl)).trim();
                start = (nl < 0) ? len : nl + 1;
                if (line.startsWith("forgeZoom=")) {
                    nextZoom = Boolean.parseBoolean(line.substring(10).trim());
                } else if (line.startsWith("forgeOrbit=")) {
                    nextOrbit = Boolean.parseBoolean(line.substring(11).trim());
                } else if (line.startsWith("forgeResetSeq=")) {
                    try {
                        nextReset = Integer.parseInt(line.substring(14).trim());
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            applyConfig(nextZoom, nextOrbit, nextReset);
        } catch (Throwable ignored) {
        }
    }

    public static void applyConfig(boolean zoom, boolean orbit, int resetSeq) {
        zoomEnabled = zoom;
        orbitEnabled = orbit;
        if (!orbit) {
            rightDown = false;
            rightDragged = false;
        }
        if (resetSeq != lastResetSeq) {
            lastResetSeq = resetSeq;
            resetCameraView();
            pendingVanillaFieldReset = true;
        }
    }

    public static boolean isZoomEnabled() {
        if ("false".equals(System.getProperty("sao.qol.active"))) {
            return false;
        }
        ensureWatcher();
        return zoomEnabled;
    }

    public static boolean isOrbitEnabled() {
        if ("false".equals(System.getProperty("sao.qol.active"))) {
            return false;
        }
        ensureWatcher();
        return orbitEnabled;
    }

    public static boolean consumePendingVanillaFieldReset() {
        if (pendingVanillaFieldReset) {
            pendingVanillaFieldReset = false;
            return true;
        }
        return false;
    }

    public static void reset() {
        resetCameraView();
        zoomEnabled = false;
        orbitEnabled = false;
        lastCfgMtime = -1L;
        activeAnvilPosLong = Long.MIN_VALUE;
        lastExitMillis = 0L;
        hasBaseTarget = false;
        replayingRightClick = false;
        pendingVanillaFieldReset = false;
    }

    public static void resetCameraView() {
        targetZoom = 1.0f;
        smoothFovScale = 1.0f;
        nextTargetPanX = -8.0f;
        targetYawOffset = 0.0f;
        targetPitchOffset = 0.0f;
        smoothYawOffset = 0.0f;
        smoothPitchOffset = 0.0f;
        targetPanWX = 0.0;
        targetPanWY = 0.0;
        targetPanWZ = 0.0;
        smoothPanWX = 0.0;
        smoothPanWY = 0.0;
        smoothPanWZ = 0.0;
        manualPanActive = false;
        rightDown = false;
        rightDragged = false;
        pressCursorPending = false;
    }

    public static void onEnterAnvil(long blockPosLong) {
        ensureWatcher();
        long now = System.currentTimeMillis();
        boolean sameSession = (blockPosLong == activeAnvilPosLong) && (now - lastExitMillis < 1800L);
        activeAnvilPosLong = blockPosLong;
        rightDown = false;
        rightDragged = false;
        pressCursorPending = false;
        if (!sameSession) {
            resetCameraView();
        }
    }

    public static void onExitAnvil() {
        lastExitMillis = System.currentTimeMillis();
        rightDown = false;
        rightDragged = false;
        pressCursorPending = false;
    }

    public static void recordScrollFocusLocal(float[] local3) {
        if (local3 != null && local3.length >= 3 && Float.isFinite(local3[2])) {
            scrollLocalZ = local3[2];
            lastScrollLocalNanos = System.nanoTime();
        }
    }

    public static float onZoomStep(boolean zoomIn, Float focusX, float curDistZoom, float curPanX) {
        // If vanilla reset camera on fresh anvil open (curDistZoom == 1.0 && targetZoom != 1.0 while smoothFovScale == 1.0)
        float z = targetZoom;
        if (!Float.isFinite(z) || z <= 0.0f) {
            z = 1.0f;
        }
        double zoomSensMult = 0.80;
        try {
            String rawZoomSens = System.getProperty("sao.qol.forgeZoomSens");
            if (rawZoomSens != null && !rawZoomSens.isEmpty()) {
                zoomSensMult = clampD(Integer.parseInt(rawZoomSens) / 100.0, 0.10, 3.0);
            }
        } catch (Throwable ignored) {
        }
        float stepFactor = (float) Math.pow(ZOOM_STEP, zoomSensMult);
        z = zoomIn ? (z / stepFactor) : (z * stepFactor);
        z = clamp(z, MIN_ZOOM, MAX_ZOOM);
        float snapEps = clamp((stepFactor - 1.0f) * 0.25f, 0.004f, 0.03f);
        if (Math.abs(z - 1.0f) < snapEps) {
            z = 1.0f;
        }
        targetZoom = z;

        if (z >= 0.99f) {
            nextTargetPanX = -8.0f;
            if (!manualPanActive) {
                targetPanWX = 0.0;
                targetPanWY = 0.0;
                targetPanWZ = 0.0;
            }
        } else if (zoomIn && focusX != null && Float.isFinite(focusX)) {
            // Smoothly step toward hovered X across full weapon length (no -22..6 cutoff)
            float panFollow = clamp((float) (0.45 * Math.min(1.25, zoomSensMult)), 0.08f, 0.60f);
            float clampedX = clamp(focusX, -96.0f, 80.0f);
            nextTargetPanX = curPanX + (clampedX - curPanX) * panFollow;

            // Also shift lateral Z focus if scroll happened over the blade
            if (hasBaseTarget && (System.nanoTime() - lastScrollLocalNanos) < 80_000_000L) {
                double dzWorldX = baseTargetX - baseCamX;
                double dzWorldZ = baseTargetZ - baseCamZ;
                double horiz = Math.hypot(dzWorldX, dzWorldZ);
                if (horiz > 1.0e-4) {
                    double ux = dzWorldX / horiz;
                    double uz = dzWorldZ / horiz;
                    double lateralBlocks = clamp((scrollLocalZ - 8.0f) / 16.0f, -1.5f, 1.5f);
                    double curLat = targetPanWX * ux + targetPanWZ * uz;
                    double deltaLat = (lateralBlocks - curLat) * panFollow;
                    targetPanWX += ux * deltaLat;
                    targetPanWZ += uz * deltaLat;
                }
            }
        } else {
            nextTargetPanX = curPanX;
        }

        return clamp(z, DIST_FLOOR, MAX_ZOOM);
    }

    public static float getNextTargetPanX() {
        return nextTargetPanX;
    }

    public static float getRestoredDistZoom() {
        return clamp(targetZoom, DIST_FLOOR, MAX_ZOOM);
    }

    public static float computeFov(float baseFov) {
        if ("false".equals(System.getProperty("sao.qol.active")) || !zoomEnabled) {
            lastEffectiveFov = baseFov;
            return baseFov;
        }
        float desiredScale = (targetZoom < DIST_FLOOR) ? (targetZoom / DIST_FLOOR) : 1.0f;
        long now = System.nanoTime();
        long prev = lastFovNanos;
        lastFovNanos = now;
        float dt = (prev == 0L) ? 0.016f : Math.min(0.1f, Math.max(0.0005f, (now - prev) * 1.0e-9f));
        float alpha = 1.0f - (float) Math.exp(-12.0 * dt);
        smoothFovScale += (desiredScale - smoothFovScale) * alpha;

        if (Math.abs(smoothFovScale - 1.0f) < 0.0015f) {
            smoothFovScale = 1.0f;
            lastEffectiveFov = baseFov;
            return baseFov;
        }

        double halfRad = Math.toRadians(clamp(baseFov, 10.0f, 130.0f) * 0.5);
        double scaledFov = Math.toDegrees(2.0 * Math.atan(Math.tan(halfRad) * smoothFovScale));
        float out = clamp((float) scaledFov, MIN_EFFECTIVE_FOV, MAX_EFFECTIVE_FOV);
        lastEffectiveFov = out;
        return out;
    }

    public static void recordBaseTargetAndCam(
            double tx, double ty, double tz,
            double cx, double cy, double cz) {
        baseTargetX = tx;
        baseTargetY = ty;
        baseTargetZ = tz;
        baseCamX = cx;
        baseCamY = cy;
        baseCamZ = cz;
        hasBaseTarget = true;
    }

    public static boolean shouldInterceptRightPress(int button, boolean camActive) {
        if ("false".equals(System.getProperty("sao.qol.active"))
                || button != 1 || !camActive || !orbitEnabled || replayingRightClick) {
            return false;
        }
        rightDown = true;
        rightDragged = false;
        pressCursorPending = true;
        return true;
    }

    public static void onFrameInput(boolean rmbDown, boolean shiftDown, int physWinH) {
        if (physWinH > 64) {
            lastPhysWinH = physWinH;
        }
        if (!rightDown) {
            return;
        }
        if (!orbitEnabled) {
            rightDown = false;
            rightDragged = false;
            pressCursorPending = false;
            return;
        }
        double cx = CURSOR_X[0];
        double cy = CURSOR_Y[0];
        if (!Double.isFinite(cx) || !Double.isFinite(cy)) {
            return;
        }
        if (pressCursorPending) {
            pressX = cx;
            pressY = cy;
            lastX = cx;
            lastY = cy;
            pressCursorPending = false;
            return;
        }
        if (!rmbDown) {
            // If user already dragged and released outside normal screen callback, end drag cleanly
            if (rightDragged) {
                rightDown = false;
                rightDragged = false;
            }
            return;
        }

        if (!rightDragged) {
            double dist = Math.hypot(cx - pressX, cy - pressY);
            double threshold = Math.max(4.0, lastPhysWinH * 0.004);
            if (dist < threshold) {
                return;
            }
            rightDragged = true;
            lastX = pressX;
            lastY = pressY;
        }

        double dx = cx - lastX;
        double dy = cy - lastY;
        lastX = cx;
        lastY = cy;
        if (dx == 0.0 && dy == 0.0) {
            return;
        }

        if (shiftDown) {
            // 1:1 pixel-locked 3D screen-plane pan
            double yawRad = Math.toRadians(lastFinalYaw);
            double pitchRad = Math.toRadians(lastFinalPitch);
            double sinY = Math.sin(yawRad);
            double cosY = Math.cos(yawRad);
            double sinP = Math.sin(pitchRad);
            double cosP = Math.cos(pitchRad);

            // Orthonormal screen Right & Up vectors in Minecraft world space
            double rx = -cosY;
            double ry = 0.0;
            double rz = -sinY;

            double ux = -sinY * sinP;
            double uy = cosP;
            double uz = cosY * sinP;

            double worldPerPx = (2.0 * Math.max(0.15, lastOrbitRadius)
                    * Math.tan(Math.toRadians(clamp(lastEffectiveFov, 2.0f, 110.0f) * 0.5)))
                    / Math.max(240.0, lastPhysWinH);

            double moveRight = -dx * worldPerPx;
            double moveUp = dy * worldPerPx;

            targetPanWX = clampD(targetPanWX + rx * moveRight + ux * moveUp, -4.0, 4.0);
            targetPanWY = clampD(targetPanWY + ry * moveRight + uy * moveUp, -2.5, 2.5);
            targetPanWZ = clampD(targetPanWZ + rz * moveRight + uz * moveUp, -4.0, 4.0);
            manualPanActive = true;
        } else {
            // 360-degree spherical turntable orbit around target pivot
            double sensMult = 0.45;
            try {
                String rawSens = System.getProperty("sao.qol.forgeSens");
                if (rawSens != null && !rawSens.isEmpty()) {
                    sensMult = clampD(Integer.parseInt(rawSens) / 100.0, 0.05, 3.0);
                }
            } catch (Throwable ignored) {
            }
            double fovDamp = clamp((lastEffectiveFov / 55.0f), 0.35f, 1.0f);
            double degPerPx = (110.0 / Math.max(360.0, lastPhysWinH)) * fovDamp * sensMult;
            targetYawOffset += (float) (dx * degPerPx);
            if (targetYawOffset > 18000.0f || targetYawOffset < -18000.0f) {
                targetYawOffset %= 360.0f;
                smoothYawOffset %= 360.0f;
            }
            targetPitchOffset = clamp(targetPitchOffset + (float) (dy * degPerPx), -155.0f, 90.0f);
        }
    }

    public static boolean onMouseReleaseCheckQuickTap(int button) {
        if (button != 1 || replayingRightClick) {
            return false;
        }
        if (!rightDown) {
            return false;
        }
        boolean wasQuickTap = !rightDragged;
        rightDown = false;
        rightDragged = false;
        pressCursorPending = false;
        return wasQuickTap;
    }

    public static void beginReplayRightClick() {
        replayingRightClick = true;
    }

    public static void endReplayRightClick() {
        replayingRightClick = false;
    }

    /**
     * Transforms the vanilla forging camera pose into the orbited & panned 3D pose.
     * Returns null when no custom orbit/pan is active so vanilla pose passes through untouched.
     */
    public static double[] transformPose(double px, double py, double pz, float baseYaw, float basePitch) {
        if ("false".equals(System.getProperty("sao.qol.active"))) {
            lastFinalYaw = baseYaw;
            lastFinalPitch = basePitch;
            return null;
        }
        long now = System.nanoTime();
        long prev = lastPoseNanos;
        lastPoseNanos = now;
        float dt = (prev == 0L) ? 0.016f : Math.min(0.1f, Math.max(0.0005f, (now - prev) * 1.0e-9f));
        float alpha = 1.0f - (float) Math.exp(-24.0 * dt);

        float goalYaw = orbitEnabled ? targetYawOffset : 0.0f;
        float goalPitch = orbitEnabled ? targetPitchOffset : 0.0f;
        smoothYawOffset += (goalYaw - smoothYawOffset) * alpha;
        smoothPitchOffset += (goalPitch - smoothPitchOffset) * alpha;

        double goalPanX = (orbitEnabled || zoomEnabled) ? targetPanWX : 0.0;
        double goalPanY = (orbitEnabled || zoomEnabled) ? targetPanWY : 0.0;
        double goalPanZ = (orbitEnabled || zoomEnabled) ? targetPanWZ : 0.0;
        smoothPanWX += (goalPanX - smoothPanWX) * alpha;
        smoothPanWY += (goalPanY - smoothPanWY) * alpha;
        smoothPanWZ += (goalPanZ - smoothPanWZ) * alpha;

        boolean hasOrbit = Math.abs(smoothYawOffset) > 0.002f || Math.abs(smoothPitchOffset) > 0.002f;
        boolean hasPan = Math.abs(smoothPanWX) > 1.0e-4
                || Math.abs(smoothPanWY) > 1.0e-4
                || Math.abs(smoothPanWZ) > 1.0e-4;

        if (hasBaseTarget) {
            double rdx = baseTargetX - baseCamX;
            double rdy = baseTargetY - baseCamY;
            double rdz = baseTargetZ - baseCamZ;
            double r = Math.sqrt(rdx * rdx + rdy * rdy + rdz * rdz);
            if (r > 0.05) {
                lastOrbitRadius = r;
            }
        }

        if (!hasOrbit && !hasPan) {
            lastFinalYaw = baseYaw;
            lastFinalPitch = basePitch;
            return null;
        }

        double pivotX;
        double pivotY;
        double pivotZ;
        double radius;

        if (hasBaseTarget) {
            // Preserve smooth entry transition offset (px - baseCamX) if still lerping in
            double entryShiftX = px - baseCamX;
            double entryShiftY = py - baseCamY;
            double entryShiftZ = pz - baseCamZ;
            pivotX = baseTargetX + entryShiftX + smoothPanWX;
            pivotY = baseTargetY + entryShiftY + smoothPanWY;
            pivotZ = baseTargetZ + entryShiftZ + smoothPanWZ;

            double rdx = baseTargetX - baseCamX;
            double rdy = baseTargetY - baseCamY;
            double rdz = baseTargetZ - baseCamZ;
            radius = Math.max(0.12, Math.sqrt(rdx * rdx + rdy * rdy + rdz * rdz));
        } else {
            double bYawRad = Math.toRadians(baseYaw);
            double bPitchRad = Math.toRadians(basePitch);
            radius = lastOrbitRadius;
            pivotX = px + (-Math.sin(bYawRad) * Math.cos(bPitchRad)) * radius + smoothPanWX;
            pivotY = py + (-Math.sin(bPitchRad)) * radius + smoothPanWY;
            pivotZ = pz + (Math.cos(bYawRad) * Math.cos(bPitchRad)) * radius + smoothPanWZ;
        }
        lastOrbitRadius = radius;

        float finalYaw = baseYaw + smoothYawOffset;
        float finalPitch = clamp(basePitch + smoothPitchOffset, -85.0f, 89.0f);
        lastFinalYaw = finalYaw;
        lastFinalPitch = finalPitch;

        double yawRad = Math.toRadians(finalYaw);
        double pitchRad = Math.toRadians(finalPitch);
        double cosP = Math.cos(pitchRad);
        double fx = -Math.sin(yawRad) * cosP;
        double fy = -Math.sin(pitchRad);
        double fz = Math.cos(yawRad) * cosP;

        double outX = pivotX - radius * fx;
        double outY = pivotY - radius * fy;
        double outZ = pivotZ - radius * fz;

        return new double[] { outX, outY, outZ, finalYaw, finalPitch };
    }

    private static float clamp(float v, float min, float max) {
        return v < min ? min : (v > max ? max : v);
    }

    private static double clampD(double v, double min, double max) {
        return v < min ? min : (v > max ? max : v);
    }
}
