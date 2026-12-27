package misc;

import blacksmithing.BlacksmithHook;

/**
 * Bootstrap-loaded CS:GO-style 3D Item Inspect state for the Sword Art Offline
 * inventory menu screen (ptksaxgrfqyvksys / Items panel pwsuutculebgvhea).
 *
 * Renders any selected ItemStack (forged SAO weapons, vanilla items, armor, blocks, materials)
 * directly in 3D world space in front of the camera at full native screen resolution with
 * studio lighting, 360-degree camera-aligned trackball spin, Shift-drag pan, optical FOV zoom,
 * and an 'F' key CS:GO showcase flip animation.
 *
 * MUST ONLY depend on java.base classes so NeoForge's ModuleClassLoader can invoke it safely.
 */
public final class MenuInspectHook {

    private static final float INSPECT_DISTANCE = 0.24f;
    private static final float BASE_WORLD_SCALE = 0.145f;
    private static final float MIN_ZOOM = 0.04f; // up to 25x optical zoom-in
    private static final float MAX_ZOOM = 1.85f; // wide zoom-out
    private static final float BASE_ZOOM_STEP = 1.22f;
    private static final float MIN_EFFECTIVE_FOV = 2.4f;
    private static final float MAX_EFFECTIVE_FOV = 110.0f;
    private static final double SHOWCASE_DURATION_SEC = 4.8;

    private static volatile boolean inspectOpen = false;
    private static volatile Object inspectedStack = null;
    private static volatile String inspectedTitle = "";

    // Reusable ItemStackRenderState instance (stored as Object for bootstrap safety)
    private static volatile Object cachedRenderState = null;

    // Saved CameraType while temporarily forcing FIRST_PERSON during inspect
    private static volatile Object savedCameraType = null;
    private static volatile boolean pendingRestoreCamera = false;

    private static volatile boolean updatingInspectItem = false;
    private static volatile boolean submittingInspectItem = false;

    // Unified whole-item [-0.5..+0.5+] center & auto-fit span
    private static volatile boolean isForgedBlade = false;
    private static volatile float bladeCenterX = 0.0f;
    private static volatile float bladeCenterY = 0.0f;
    private static volatile float bladeCenterZ = 0.0f;
    private static volatile float autoFitDivisor = 1.0f;

    // Active world camera angles (degrees)
    private static volatile float camYawDeg = 0.0f;
    private static volatile float camPitchDeg = 0.0f;

    // View-space orientation quaternion (+X = Right, +Y = Up, +Z = Toward Camera)
    private static volatile float targetQx = 0.0f;
    private static volatile float targetQy = 1.0f;
    private static volatile float targetQz = 0.0f;
    private static volatile float targetQw = 0.0f;

    private static volatile float smoothQx = 0.0f;
    private static volatile float smoothQy = 1.0f;
    private static volatile float smoothQz = 0.0f;
    private static volatile float smoothQw = 0.0f;

    // View-space pan offset (in world blocks at INSPECT_DISTANCE)
    private static volatile float targetPanX = 0.0f;
    private static volatile float targetPanY = 0.0f;
    private static volatile float smoothPanX = 0.0f;
    private static volatile float smoothPanY = 0.0f;

    // Optical FOV zoom scale (1.0 = 100%, < 1.0 = zoomed in)
    private static volatile float targetZoom = 1.0f;
    private static volatile float smoothZoom = 1.0f;
    private static volatile long lastFovNanos = 0L;

    private static volatile float openAnimProgress = 0.0f;
    private static volatile long lastAnimNanos = 0L;
    private static volatile long showcaseStartNanos = 0L;

    // Mouse drag state
    private static volatile boolean dragging = false;
    private static volatile int dragButton = -1;
    private static volatile boolean pressCursorPending = false;
    private static volatile double lastCursorX = 0.0;
    private static volatile double lastCursorY = 0.0;

    private MenuInspectHook() {}

    public static boolean isInspectOpen() {
        if ("false".equals(System.getProperty("sao.qol.active"))) {
            return false;
        }
        if ("false".equals(System.getProperty("sao.qol.menuInspect"))
                && !"true".equals(System.getProperty("sao.qol.weaponPreview"))) {
            return false;
        }
        return inspectOpen && inspectedStack != null;
    }

    public static Object getInspectedStack() {
        return inspectedStack;
    }

    public static String getInspectedTitle() {
        String t = inspectedTitle;
        return (t != null && !t.isEmpty()) ? t : "Item Inspect";
    }

    public static String getZoomLabel() {
        int pct = Math.max(50, Math.round(100.0f / Math.max(0.04f, smoothZoom)));
        return "Zoom: " + pct + "%";
    }

    public static Object getCachedRenderState() {
        return cachedRenderState;
    }

    public static void setCachedRenderState(Object state) {
        cachedRenderState = state;
    }

    public static void openInspect(Object itemStack, String title) {
        if (itemStack == null || "false".equals(System.getProperty("sao.qol.active"))) {
            return;
        }
        if ("false".equals(System.getProperty("sao.qol.menuInspect"))
                && !"true".equals(System.getProperty("sao.qol.weaponPreview"))) {
            return;
        }
        inspectedStack = itemStack;
        inspectedTitle = (title != null) ? title : "Item Inspect";
        MenuInspectExtents.reset();
        isForgedBlade = false;
        bladeCenterX = 0.0f;
        bladeCenterY = 0.0f;
        bladeCenterZ = 0.0f;
        autoFitDivisor = 1.0f;
        openAnimProgress = 0.0f;
        lastAnimNanos = System.nanoTime();
        lastFovNanos = System.nanoTime();
        pendingRestoreCamera = false;
        resetPose();
        // Start with a subtle CS:GO 3D presentation angle so bevels & depth pop immediately
        setDefaultPresentationQuat(true);
        inspectOpen = true;
    }

    public static void closeInspect() {
        if (inspectOpen) {
            if (savedCameraType != null) {
                pendingRestoreCamera = true;
            }
            if ("true".equals(System.clearProperty("sao.qol.weaponPreviewCloseScreen"))) {
                System.setProperty("sao.qol.weaponPreviewPendingCloseScreen", "true");
            }
            System.clearProperty("sao.qol.weaponPreview");
        }
        inspectOpen = false;
        inspectedStack = null;
        updatingInspectItem = false;
        submittingInspectItem = false;
        dragging = false;
        dragButton = -1;
        pressCursorPending = false;
        showcaseStartNanos = 0L;
        targetZoom = 1.0f;
        smoothZoom = 1.0f;
    }

    public static void reset() {
        closeInspect();
        cachedRenderState = null;
        savedCameraType = null;
        pendingRestoreCamera = false;
    }

    public static void resetPose() {
        setDefaultPresentationQuat(false);
        targetPanX = 0.0f;
        targetPanY = 0.0f;
        smoothPanX = 0.0f;
        smoothPanY = 0.0f;
        targetZoom = 1.0f;
        showcaseStartNanos = 0L;
        dragging = false;
        dragButton = -1;
        pressCursorPending = false;
    }

    private static void setDefaultPresentationQuat(boolean snapSmooth) {
        // ItemDisplayContext.NONE already faces +Z toward camera (+Z_view) with +X right and +Y up;
        // add a subtle -14° yaw & +8° pitch so 3D edges/fuller/guard catch light right away
        float[] qBase = axisAngleQuat(0.0, 1.0, 0.0, Math.toRadians(-14.0));
        float[] qTilt = axisAngleQuat(1.0, 0.0, 0.0, Math.toRadians(8.0));
        float[] q = mulQuat(qTilt[0], qTilt[1], qTilt[2], qTilt[3], qBase[0], qBase[1], qBase[2], qBase[3]);
        targetQx = q[0];
        targetQy = q[1];
        targetQz = q[2];
        targetQw = q[3];
        if (snapSmooth) {
            smoothQx = q[0];
            smoothQy = q[1];
            smoothQz = q[2];
            smoothQw = q[3];
        }
    }

    public static boolean needsCameraSave() {
        return inspectOpen && savedCameraType == null;
    }

    public static void recordSavedCameraType(Object camType) {
        if (savedCameraType == null && camType != null) {
            savedCameraType = camType;
        }
    }

    public static Object consumePendingRestoreCameraType() {
        if (!pendingRestoreCamera) {
            return null;
        }
        pendingRestoreCamera = false;
        Object prev = savedCameraType;
        savedCameraType = null;
        return prev;
    }

    public static void beginUpdateInspectItem() {
        updatingInspectItem = true;
    }

    public static void endUpdateInspectItem() {
        updatingInspectItem = false;
    }

    public static boolean isUpdatingInspectItem() {
        return updatingInspectItem;
    }

    public static void beginSubmitInspectItem() {
        submittingInspectItem = true;
    }

    public static void endSubmitInspectItem() {
        submittingInspectItem = false;
    }

    public static boolean isSubmittingForgedInspectItem() {
        return submittingInspectItem && isForgedBlade;
    }

    public static float getBladeCenterX() {
        return bladeCenterX;
    }

    public static float getBladeCenterY() {
        return bladeCenterY;
    }

    public static float getBladeCenterZ() {
        return bladeCenterZ;
    }

    private static float extMinX;
    private static float extMinY;
    private static float extMinZ;
    private static float extMaxX;
    private static float extMaxY;
    private static float extMaxZ;
    private static int extCount;

    public static void beginBladeExtentScan() {
        extMinX = Float.POSITIVE_INFINITY;
        extMinY = Float.POSITIVE_INFINITY;
        extMinZ = Float.POSITIVE_INFINITY;
        extMaxX = Float.NEGATIVE_INFINITY;
        extMaxY = Float.NEGATIVE_INFINITY;
        extMaxZ = Float.NEGATIVE_INFINITY;
        extCount = 0;
    }

    public static void accumulateBladeExtent(float x, float y, float z) {
        if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z)) {
            return;
        }
        if (x < extMinX) extMinX = x;
        if (y < extMinY) extMinY = y;
        if (z < extMinZ) extMinZ = z;
        if (x > extMaxX) extMaxX = x;
        if (y > extMaxY) extMaxY = y;
        if (z > extMaxZ) extMaxZ = z;
        extCount++;
    }

    public static void finishBladeExtentScan() {
        if (extCount <= 0) {
            return;
        }
        isForgedBlade = true;
        bladeCenterX = (extMinX + extMaxX) * 0.5f;
        bladeCenterY = (extMinY + extMaxY) * 0.5f;
        bladeCenterZ = (extMinZ + extMaxZ) * 0.5f;

        float dx = extMaxX - extMinX;
        float dy = extMaxY - extMinY;
        float dz = extMaxZ - extMinZ;
        float maxSpan = Math.max(dx, Math.max(dy, dz * 0.85f));
        autoFitDivisor = clamp(Math.max(0.75f, maxSpan), 0.75f, 4.5f);
    }

    public static void recordCameraAngles(float yawDeg, float pitchDeg) {
        if (Float.isFinite(yawDeg) && Float.isFinite(pitchDeg)) {
            camYawDeg = yawDeg;
            camPitchDeg = pitchDeg;
        }
    }

    /**
     * Computes camera-relative 3D world placement for the inspected item:
     * returns float[8] = { tx, ty, tz, qx, qy, qz, qw, scale }.
     */
    public static float[] computeWorldTransform() {
        long now = System.nanoTime();
        long prev = lastAnimNanos;
        lastAnimNanos = now;
        float dt = (prev == 0L) ? 0.016f : Math.min(0.1f, Math.max(0.0005f, (now - prev) * 1.0e-9f));

        float openAlpha = 1.0f - (float) Math.exp(-14.0 * dt);
        openAnimProgress += (1.0f - openAnimProgress) * openAlpha;
        float popScale = 0.72f + 0.28f * smoothstep(clamp(openAnimProgress, 0.0f, 1.0f));

        float goalQx = targetQx;
        float goalQy = targetQy;
        float goalQz = targetQz;
        float goalQw = targetQw;

        long scStart = showcaseStartNanos;
        if (scStart != 0L) {
            double elapsed = (now - scStart) * 1.0e-9;
            if (elapsed >= SHOWCASE_DURATION_SEC) {
                showcaseStartNanos = 0L;
            } else {
                float[] sc = evaluateShowcaseViewQuat(elapsed / SHOWCASE_DURATION_SEC);
                float[] composed = mulQuat(sc[0], sc[1], sc[2], sc[3], goalQx, goalQy, goalQz, goalQw);
                goalQx = composed[0];
                goalQy = composed[1];
                goalQz = composed[2];
                goalQw = composed[3];
            }
        }

        float rotAlpha = 1.0f - (float) Math.exp(-22.0 * dt);
        float dot = smoothQx * goalQx + smoothQy * goalQy + smoothQz * goalQz + smoothQw * goalQw;
        if (dot < 0.0f) {
            goalQx = -goalQx;
            goalQy = -goalQy;
            goalQz = -goalQz;
            goalQw = -goalQw;
        }
        float nx = smoothQx + (goalQx - smoothQx) * rotAlpha;
        float ny = smoothQy + (goalQy - smoothQy) * rotAlpha;
        float nz = smoothQz + (goalQz - smoothQz) * rotAlpha;
        float nw = smoothQw + (goalQw - smoothQw) * rotAlpha;
        float invLen = invSqrt(nx * nx + ny * ny + nz * nz + nw * nw);
        smoothQx = nx * invLen;
        smoothQy = ny * invLen;
        smoothQz = nz * invLen;
        smoothQw = nw * invLen;

        smoothPanX += (targetPanX - smoothPanX) * rotAlpha;
        smoothPanY += (targetPanY - smoothPanY) * rotAlpha;

        // Orthonormal camera basis vectors in world space
        double yawRad = Math.toRadians(camYawDeg);
        double pitchRad = Math.toRadians(camPitchDeg);
        double sinY = Math.sin(yawRad);
        double cosY = Math.cos(yawRad);
        double sinP = Math.sin(pitchRad);
        double cosP = Math.cos(pitchRad);

        double rx = -cosY;
        double ry = 0.0;
        double rz = -sinY;

        double ux = -sinY * sinP;
        double uy = cosP;
        double uz = cosY * sinP;

        double fx = -sinY * cosP;
        double fy = -sinP;
        double fz = cosY * cosP;

        float tx = (float) (fx * INSPECT_DISTANCE + rx * smoothPanX + ux * smoothPanY);
        float ty = (float) (fy * INSPECT_DISTANCE + ry * smoothPanX + uy * smoothPanY);
        float tz = (float) (fz * INSPECT_DISTANCE + rz * smoothPanX + uz * smoothPanY);

        // Camera basis quaternion: M_cam = R_Y(180° - camYaw) * R_X(-camPitch)
        float[] qCamY = axisAngleQuat(0.0, 1.0, 0.0, Math.toRadians(180.0 - camYawDeg));
        float[] qCamX = axisAngleQuat(1.0, 0.0, 0.0, Math.toRadians(-camPitchDeg));
        float[] qCam = mulQuat(qCamY[0], qCamY[1], qCamY[2], qCamY[3],
                qCamX[0], qCamX[1], qCamX[2], qCamX[3]);

        // Final world orientation: q_world = qCam * smoothQ_view
        float[] qWorld = mulQuat(qCam[0], qCam[1], qCam[2], qCam[3],
                smoothQx, smoothQy, smoothQz, smoothQw);
        float invW = invSqrt(qWorld[0] * qWorld[0] + qWorld[1] * qWorld[1]
                + qWorld[2] * qWorld[2] + qWorld[3] * qWorld[3]);

        float finalScale = (BASE_WORLD_SCALE / Math.max(0.75f, autoFitDivisor)) * popScale;

        return new float[] {
            tx, ty, tz,
            qWorld[0] * invW, qWorld[1] * invW, qWorld[2] * invW, qWorld[3] * invW,
            finalScale
        };
    }

    private static float[] evaluateShowcaseViewQuat(double t) {
        double yawDeg;
        double pitchDeg;
        double rollDeg;

        if (t < 0.28) {
            double u = smoothstepD(t / 0.28);
            yawDeg = 30.0 * u;
            pitchDeg = -22.0 * u;
            rollDeg = 12.0 * u;
        } else if (t < 0.58) {
            double u = smoothstepD((t - 0.28) / 0.30);
            yawDeg = 30.0 + (-205.0 - 30.0) * u;
            pitchDeg = -22.0 + (18.0 - (-22.0)) * u;
            rollDeg = 12.0 + (-14.0 - 12.0) * u;
        } else if (t < 0.80) {
            double u = smoothstepD((t - 0.58) / 0.22);
            yawDeg = -205.0 + (-165.0 - (-205.0)) * u;
            pitchDeg = 18.0 + (-12.0 - 18.0) * u;
            rollDeg = -14.0 + (8.0 - (-14.0)) * u;
        } else {
            double u = smoothstepD((t - 0.80) / 0.20);
            yawDeg = -165.0 * (1.0 - u);
            pitchDeg = -12.0 * (1.0 - u);
            rollDeg = 8.0 * (1.0 - u);
        }

        float[] qYaw = axisAngleQuat(0.0, 1.0, 0.0, Math.toRadians(yawDeg));
        float[] qPitch = axisAngleQuat(1.0, 0.0, 0.0, Math.toRadians(pitchDeg));
        float[] qRoll = axisAngleQuat(0.0, 0.0, 1.0, Math.toRadians(rollDeg));
        float[] qp = mulQuat(qYaw[0], qYaw[1], qYaw[2], qYaw[3], qPitch[0], qPitch[1], qPitch[2], qPitch[3]);
        return mulQuat(qp[0], qp[1], qp[2], qp[3], qRoll[0], qRoll[1], qRoll[2], qRoll[3]);
    }

    public static void triggerShowcase() {
        if (showcaseStartNanos != 0L) {
            showcaseStartNanos = 0L;
        } else {
            showcaseStartNanos = System.nanoTime();
        }
    }

    public static void onZoomStep(boolean zoomIn) {
        double zoomSensMult = 0.80;
        try {
            String rawZoomSens = System.getProperty("sao.qol.miscZoomSens");
            if (rawZoomSens == null || rawZoomSens.isEmpty()) {
                rawZoomSens = System.getProperty("sao.qol.forgeZoomSens");
            }
            if (rawZoomSens != null && !rawZoomSens.isEmpty()) {
                double parsed = Integer.parseInt(rawZoomSens) / 100.0;
                zoomSensMult = parsed < 0.10 ? 0.10 : (parsed > 3.0 ? 3.0 : parsed);
            }
        } catch (Throwable ignored) {
        }
        float stepFactor = (float) Math.pow(BASE_ZOOM_STEP, zoomSensMult);
        float z = targetZoom;
        z = zoomIn ? (z / stepFactor) : (z * stepFactor);
        z = clamp(z, MIN_ZOOM, MAX_ZOOM);
        float snapEps = clamp((stepFactor - 1.0f) * 0.25f, 0.004f, 0.03f);
        if (Math.abs(z - 1.0f) < snapEps) {
            z = 1.0f;
        }
        targetZoom = z;
    }

    public static float computeFov(float baseFov) {
        if (!isInspectOpen()) {
            smoothZoom = 1.0f;
            return baseFov;
        }
        long now = System.nanoTime();
        long prev = lastFovNanos;
        lastFovNanos = now;
        float dt = (prev == 0L) ? 0.016f : Math.min(0.1f, Math.max(0.0005f, (now - prev) * 1.0e-9f));
        float alpha = 1.0f - (float) Math.exp(-14.0 * dt);
        smoothZoom += (targetZoom - smoothZoom) * alpha;

        if (Math.abs(smoothZoom - 1.0f) < 0.0015f) {
            smoothZoom = 1.0f;
            return baseFov;
        }
        double halfRad = Math.toRadians(clamp(baseFov, 15.0f, 130.0f) * 0.5);
        double scaledFov = Math.toDegrees(2.0 * Math.atan(Math.tan(halfRad) * smoothZoom));
        return clamp((float) scaledFov, MIN_EFFECTIVE_FOV, MAX_EFFECTIVE_FOV);
    }

    /**
     * Handles mouse press while in Menu Inspect mode.
     * Returns action code:
     * 0 = drag started / consumed silently,
     * 1 = Showcase clicked (play click sound),
     * 2 = Reset clicked (play click sound),
     * 3 = Back clicked (play back sound).
     */
    public static int onInspectMouseClicked(
            int button, double guiX, double guiY, int screenW, int screenH, boolean doubleClick) {
        int btnY = screenH - 24;
        int btnH = 16;
        int btnW = 76;
        int gap = 8;
        int totalW = btnW * 3 + gap * 2;
        int startX = (screenW - totalW) / 2;

        if (button == 0 && guiY >= btnY && guiY <= btnY + btnH) {
            if (guiX >= startX && guiX <= startX + btnW) {
                triggerShowcase();
                return 1;
            }
            int resetX = startX + btnW + gap;
            if (guiX >= resetX && guiX <= resetX + btnW) {
                resetPose();
                return 2;
            }
            int backX = resetX + btnW + gap;
            if (guiX >= backX && guiX <= backX + btnW) {
                closeInspect();
                return 3;
            }
        }

        if (doubleClick && (button == 0 || button == 1)) {
            resetPose();
            return 0;
        }

        if (button == 0 || button == 1) {
            if (showcaseStartNanos != 0L) {
                targetQx = smoothQx;
                targetQy = smoothQy;
                targetQz = smoothQz;
                targetQw = smoothQw;
                showcaseStartNanos = 0L;
            }
            dragging = true;
            dragButton = button;
            pressCursorPending = true;
        }
        return 0;
    }

    public static void onMouseReleased(int button) {
        if (dragging && (dragButton == button || dragButton == -1)) {
            dragging = false;
            dragButton = -1;
            pressCursorPending = false;
        }
    }

    public static void onMouseScrolled(double deltaY) {
        if (deltaY != 0.0 && isInspectOpen()) {
            onZoomStep(deltaY > 0.0);
        }
    }

    /**
     * Handles key press in Menu Inspect mode.
     * Returns true if Esc closed inspect (caller can play SAO close sound).
     */
    public static boolean onInspectKeyPressed(int keyCode, boolean isEscape) {
        if (isEscape || keyCode == 256) {
            closeInspect();
            return true;
        }
        if (keyCode == 70) { // F
            triggerShowcase();
        } else if (keyCode == 82) { // R
            resetPose();
        } else if (keyCode == 61 || keyCode == 334) { // + / =
            onZoomStep(true);
        } else if (keyCode == 45 || keyCode == 333) { // -
            onZoomStep(false);
        }
        return false;
    }

    public static void onFrameInput(boolean lmbDown, boolean rmbDown, boolean shiftDown, int physWinH) {
        if (!isInspectOpen() || !dragging) {
            dragging = false;
            return;
        }
        boolean held = (dragButton == 0) ? lmbDown : ((dragButton == 1) ? rmbDown : (lmbDown || rmbDown));
        if (!held) {
            dragging = false;
            dragButton = -1;
            pressCursorPending = false;
            return;
        }
        double cx = BlacksmithHook.CURSOR_X[0];
        double cy = BlacksmithHook.CURSOR_Y[0];
        if (!Double.isFinite(cx) || !Double.isFinite(cy)) {
            return;
        }
        if (pressCursorPending) {
            lastCursorX = cx;
            lastCursorY = cy;
            pressCursorPending = false;
            return;
        }
        double dx = cx - lastCursorX;
        double dy = cy - lastCursorY;
        lastCursorX = cx;
        lastCursorY = cy;
        if (dx == 0.0 && dy == 0.0) {
            return;
        }

        if (shiftDown) {
            double worldPerPx = (0.32 * smoothZoom) / Math.max(360.0, physWinH);
            targetPanX = clamp(targetPanX + (float) (dx * worldPerPx), -0.22f, 0.22f);
            targetPanY = clamp(targetPanY - (float) (dy * worldPerPx), -0.16f, 0.16f);
        } else {
            double sensMult = 0.45;
            try {
                String rawSens = System.getProperty("sao.qol.miscDragSens");
                if (rawSens == null || rawSens.isEmpty()) {
                    rawSens = System.getProperty("sao.qol.forgeSens");
                }
                if (rawSens != null && !rawSens.isEmpty()) {
                    double parsed = Integer.parseInt(rawSens) / 100.0;
                    sensMult = parsed < 0.05 ? 0.05 : (parsed > 3.0 ? 3.0 : parsed);
                }
            } catch (Throwable ignored) {
            }
            double zoomDamp = clamp(0.35f + 0.65f * smoothZoom, 0.35f, 1.0f);
            double radPerPx = Math.toRadians((155.0 / Math.max(360.0, physWinH)) * sensMult * zoomDamp);
            float[] qYaw = axisAngleQuat(0.0, 1.0, 0.0, dx * radPerPx);
            float[] qPitch = axisAngleQuat(1.0, 0.0, 0.0, dy * radPerPx);
            float[] qDelta = mulQuat(qYaw[0], qYaw[1], qYaw[2], qYaw[3],
                    qPitch[0], qPitch[1], qPitch[2], qPitch[3]);
            float[] next = mulQuat(qDelta[0], qDelta[1], qDelta[2], qDelta[3],
                    targetQx, targetQy, targetQz, targetQw);
            float inv = invSqrt(next[0] * next[0] + next[1] * next[1] + next[2] * next[2] + next[3] * next[3]);
            targetQx = next[0] * inv;
            targetQy = next[1] * inv;
            targetQz = next[2] * inv;
            targetQw = next[3] * inv;
        }
    }

    private static float[] axisAngleQuat(double ax, double ay, double az, double angleRad) {
        double len = Math.sqrt(ax * ax + ay * ay + az * az);
        if (len < 1.0e-7) {
            return new float[] { 0.0f, 0.0f, 0.0f, 1.0f };
        }
        double half = angleRad * 0.5;
        double s = Math.sin(half) / len;
        return new float[] {
            (float) (ax * s),
            (float) (ay * s),
            (float) (az * s),
            (float) Math.cos(half)
        };
    }

    private static float[] mulQuat(
            float ax, float ay, float az, float aw,
            float bx, float by, float bz, float bw) {
        return new float[] {
            aw * bx + ax * bw + ay * bz - az * by,
            aw * by - ax * bz + ay * bw + az * bx,
            aw * bz + ax * by - ay * bx + az * bw,
            aw * bw - ax * bx - ay * by - az * bz
        };
    }

    private static float invSqrt(float x) {
        return (x > 1.0e-12f) ? (1.0f / (float) Math.sqrt(x)) : 1.0f;
    }

    private static float smoothstep(float x) {
        return x * x * (3.0f - 2.0f * x);
    }

    private static double smoothstepD(double x) {
        if (x <= 0.0) return 0.0;
        if (x >= 1.0) return 1.0;
        return x * x * (3.0 - 2.0 * x);
    }

    private static float clamp(float v, float min, float max) {
        return v < min ? min : (v > max ? max : v);
    }
}
