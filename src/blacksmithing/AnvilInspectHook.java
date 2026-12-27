package blacksmithing;

/**
 * Bootstrap-loaded CS:GO-style full-detail 3D anvil weapon inspect state for Sword Art Offline
 * blacksmithing ("The hilt" stage).
 *
 * Replaces the pixelated 2D GUI item preview workflow by rendering the live-hilted 3D weapon
 * (blade + fuller + wire + glow + temper + engravings + live Guard/Grip/Pommel) floating above
 * the anvil at full native 3D resolution, with camera-aligned 360-degree drag rotation,
 * Shift+Left-Drag 3D positioning, and an 'F' key CS:GO inspect showcase animation.
 *
 * MUST ONLY depend on java.base classes so NeoForge's ModuleClassLoader can invoke it safely.
 */
public final class AnvilInspectHook {

    private static final float HOVER_LIFT_BLOCKS = 0.48f;
    private static final double SHOWCASE_DURATION_SEC = 4.8;

    private static volatile boolean inHiltStage = false;
    private static volatile long lastHiltFrameMillis = 0L;
    private static volatile boolean capturingPreview = false;
    private static volatile Object liveHiltedComponent = null;
    private static volatile boolean submittingInspectedWeapon = false;

    // Latest active camera angles (degrees) from BlacksmithCamera
    private static volatile float camYawDeg = 0.0f;
    private static volatile float camPitchDeg = 65.0f;

    // Target and smoothed unit quaternions (x, y, z, w) in world space
    private static volatile float targetQx = 0.0f;
    private static volatile float targetQy = 0.0f;
    private static volatile float targetQz = 0.0f;
    private static volatile float targetQw = 1.0f;

    private static volatile float smoothQx = 0.0f;
    private static volatile float smoothQy = 0.0f;
    private static volatile float smoothQz = 0.0f;
    private static volatile float smoothQw = 1.0f;

    // Optional Shift + Left-Drag 3D world offset from anvil hover center
    private static volatile float targetOffX = 0.0f;
    private static volatile float targetOffY = 0.0f;
    private static volatile float targetOffZ = 0.0f;
    private static volatile float smoothOffX = 0.0f;
    private static volatile float smoothOffY = 0.0f;
    private static volatile float smoothOffZ = 0.0f;

    private static volatile float liftProgress = 0.0f;
    private static volatile long lastAnimNanos = 0L;
    private static volatile long showcaseStartNanos = 0L;

    // Left-mouse drag state in HILT stage
    private static volatile boolean leftDragging = false;
    private static volatile boolean pressCursorPending = false;
    private static volatile double lastCursorX = 0.0;
    private static volatile double lastCursorY = 0.0;

    // Per-frame camera-relative quad bounding box accumulator
    private static float minX;
    private static float minY;
    private static float minZ;
    private static float maxX;
    private static float maxY;
    private static float maxZ;
    private static int vertCount;

    private AnvilInspectHook() {}

    public static boolean isEnabled() {
        return !"false".equals(System.getProperty("sao.qol.active"))
                && !"false".equals(System.getProperty("sao.qol.hiltSpin"));
    }

    public static boolean isInspectActive() {
        return isEnabled()
                && inHiltStage
                && (System.currentTimeMillis() - lastHiltFrameMillis) < 400L;
    }

    public static void reset() {
        inHiltStage = false;
        lastHiltFrameMillis = 0L;
        capturingPreview = false;
        liveHiltedComponent = null;
        submittingInspectedWeapon = false;
        liftProgress = 0.0f;
        lastAnimNanos = 0L;
        resetInspectPose();
    }

    public static void resetInspectPose() {
        targetQx = 0.0f;
        targetQy = 0.0f;
        targetQz = 0.0f;
        targetQw = 1.0f;
        smoothQx = 0.0f;
        smoothQy = 0.0f;
        smoothQz = 0.0f;
        smoothQw = 1.0f;
        targetOffX = 0.0f;
        targetOffY = 0.0f;
        targetOffZ = 0.0f;
        smoothOffX = 0.0f;
        smoothOffY = 0.0f;
        smoothOffZ = 0.0f;
        showcaseStartNanos = 0L;
        leftDragging = false;
        pressCursorPending = false;
    }

    public static void recordCameraAngles(float yawDeg, float pitchDeg) {
        if (Float.isFinite(yawDeg) && Float.isFinite(pitchDeg)) {
            camYawDeg = yawDeg;
            camPitchDeg = pitchDeg;
        }
    }

    public static void onScreenFrame(int stageOrdinal) {
        boolean nowHilt = (stageOrdinal == 3);
        if (nowHilt) {
            lastHiltFrameMillis = System.currentTimeMillis();
            if (!inHiltStage) {
                inHiltStage = true;
                lastAnimNanos = System.nanoTime();
            }
        } else if (inHiltStage) {
            inHiltStage = false;
            leftDragging = false;
            pressCursorPending = false;
            liveHiltedComponent = null;
            liftProgress = 0.0f;
            showcaseStartNanos = 0L;
        }
    }

    /**
     * Removes the 0.5f dark background tint during "The hilt" stage when 3D Weapon Inspect
     * is enabled so the 3D weapon on the anvil is bright, vivid, and crystal clear.
     */
    public static float adjustHiltBackdropAlpha(float vanillaAlpha) {
        return isEnabled() ? 0.0f : vanillaAlpha;
    }

    public static void beginPreviewCapture() {
        capturingPreview = true;
    }

    public static void endPreviewCapture() {
        capturingPreview = false;
    }

    public static void onExtractArgument(Object component) {
        if (capturingPreview && component != null) {
            liveHiltedComponent = component;
        }
    }

    public static void beginAnvilWeaponSubmit(boolean isLocalFinishOrHilt) {
        submittingInspectedWeapon = isLocalFinishOrHilt && isInspectActive();
        if (submittingInspectedWeapon) {
            minX = Float.POSITIVE_INFINITY;
            minY = Float.POSITIVE_INFINITY;
            minZ = Float.POSITIVE_INFINITY;
            maxX = Float.NEGATIVE_INFINITY;
            maxY = Float.NEGATIVE_INFINITY;
            maxZ = Float.NEGATIVE_INFINITY;
            vertCount = 0;
        }
    }

    public static void endAnvilWeaponSubmit() {
        submittingInspectedWeapon = false;
    }

    public static boolean isSubmittingInspectedWeapon() {
        return submittingInspectedWeapon;
    }

    public static Object selectAnvilComponent(Object vanillaComp, boolean isLocalFinishOrHilt) {
        if (isLocalFinishOrHilt && isInspectActive()) {
            Object live = liveHiltedComponent;
            if (live != null) {
                return live;
            }
        }
        return vanillaComp;
    }

    public static boolean shouldUseDirectMesh(boolean isLocalFinishOrHilt) {
        return isLocalFinishOrHilt && isInspectActive() && liveHiltedComponent != null;
    }

    public static void accumulateQuadXyz(float[] xyz) {
        if (xyz == null || xyz.length < 12) {
            return;
        }
        for (int i = 0; i < 12; i += 3) {
            float x = xyz[i];
            float y = xyz[i + 1];
            float z = xyz[i + 2];
            if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z)) {
                continue;
            }
            if (x < minX) minX = x;
            if (y < minY) minY = y;
            if (z < minZ) minZ = z;
            if (x > maxX) maxX = x;
            if (y > maxY) maxY = y;
            if (z > maxZ) maxZ = z;
            vertCount++;
        }
    }

    /**
     * Advances smooth levitation, drag quaternion slerp, and optional 'F' CS:GO showcase
     * animation, returning float[10]:
     * { destX, destY, destZ, qx, qy, qz, qw, -cx, -cy, -cz }.
     */
    public static float[] computeInspectTransform() {
        float cx = (vertCount > 0) ? (minX + maxX) * 0.5f : 0.0f;
        float cy = (vertCount > 0) ? (minY + maxY) * 0.5f : 0.0f;
        float cz = (vertCount > 0) ? (minZ + maxZ) * 0.5f : 0.0f;

        long now = System.nanoTime();
        long prev = lastAnimNanos;
        lastAnimNanos = now;
        float dt = (prev == 0L) ? 0.016f : Math.min(0.1f, Math.max(0.0005f, (now - prev) * 1.0e-9f));

        float liftAlpha = 1.0f - (float) Math.exp(-10.0 * dt);
        liftProgress += (1.0f - liftProgress) * liftAlpha;
        float smoothLift = smoothstep(clamp(liftProgress, 0.0f, 1.0f)) * HOVER_LIFT_BLOCKS;

        float goalQx = targetQx;
        float goalQy = targetQy;
        float goalQz = targetQz;
        float goalQw = targetQw;
        float extraLift = 0.0f;

        long scStart = showcaseStartNanos;
        if (scStart != 0L) {
            double elapsed = (now - scStart) * 1.0e-9;
            if (elapsed >= SHOWCASE_DURATION_SEC) {
                showcaseStartNanos = 0L;
            } else {
                float[] sc = evaluateShowcaseQuat(elapsed / SHOWCASE_DURATION_SEC);
                // Compose showcase delta over current user base orientation: sc * targetQ
                float[] composed = mulQuat(sc[0], sc[1], sc[2], sc[3], goalQx, goalQy, goalQz, goalQw);
                goalQx = composed[0];
                goalQy = composed[1];
                goalQz = composed[2];
                goalQw = composed[3];
                extraLift = sc[4];
            }
        }

        float rotAlpha = 1.0f - (float) Math.exp(-22.0 * dt);
        // Shortest-arc nlerp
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

        smoothOffX += (targetOffX - smoothOffX) * rotAlpha;
        smoothOffY += (targetOffY - smoothOffY) * rotAlpha;
        smoothOffZ += (targetOffZ - smoothOffZ) * rotAlpha;

        return new float[] {
            cx + smoothOffX,
            cy + smoothLift + extraLift + smoothOffY,
            cz + smoothOffZ,
            smoothQx,
            smoothQy,
            smoothQz,
            smoothQw,
            -cx,
            -cy,
            -cz
        };
    }

    /**
     * Evaluates a smooth CS:GO-style weapon inspect showcase curve over t in [0..1]:
     * Phase 1 (0.00..0.28): Tilts play-side toward camera & sweeps angle to catch bevel light.
     * Phase 2 (0.28..0.58): Smoothly flips 180° around screen-up to reveal back-side & hilt fittings.
     * Phase 3 (0.58..0.82): Tilts slightly to inspect pommel/guard underside.
     * Phase 4 (0.82..1.00): Settles smoothly back to resting showcase pose.
     * Returns { qx, qy, qz, qw, extraLift }.
     */
    private static float[] evaluateShowcaseQuat(double t) {
        double yawDeg;
        double pitchDeg;
        double rollDeg;
        float lift;

        if (t < 0.28) {
            double u = smoothstepD(t / 0.28);
            yawDeg = 28.0 * u;
            pitchDeg = -24.0 * u;
            rollDeg = 10.0 * u;
            lift = (float) (0.14 * u);
        } else if (t < 0.58) {
            double u = smoothstepD((t - 0.28) / 0.30);
            yawDeg = 28.0 + (-208.0 - 28.0) * u; // sweeps 180+ deg to show back side
            pitchDeg = -24.0 + (18.0 - (-24.0)) * u;
            rollDeg = 10.0 + (-12.0 - 10.0) * u;
            lift = 0.14f;
        } else if (t < 0.80) {
            double u = smoothstepD((t - 0.58) / 0.22);
            yawDeg = -208.0 + (-165.0 - (-208.0)) * u;
            pitchDeg = 18.0 + (-14.0 - 18.0) * u;
            rollDeg = -12.0 + (8.0 - (-12.0)) * u;
            lift = 0.14f;
        } else {
            double u = smoothstepD((t - 0.80) / 0.20);
            yawDeg = -165.0 * (1.0 - u);
            pitchDeg = -14.0 * (1.0 - u);
            rollDeg = 8.0 * (1.0 - u);
            lift = (float) (0.14 * (1.0 - u));
        }

        double[] basis = computeCameraBasis();
        float[] qYaw = axisAngleQuat(basis[3], basis[4], basis[5], Math.toRadians(yawDeg));
        float[] qPitch = axisAngleQuat(basis[0], basis[1], basis[2], Math.toRadians(pitchDeg));
        float[] qRoll = axisAngleQuat(basis[6], basis[7], basis[8], Math.toRadians(rollDeg));
        float[] qp = mulQuat(qYaw[0], qYaw[1], qYaw[2], qYaw[3], qPitch[0], qPitch[1], qPitch[2], qPitch[3]);
        float[] qpr = mulQuat(qp[0], qp[1], qp[2], qp[3], qRoll[0], qRoll[1], qRoll[2], qRoll[3]);
        return new float[] { qpr[0], qpr[1], qpr[2], qpr[3], lift };
    }

    public static boolean onKeyPressed(int keyCode, boolean isNaming) {
        if (isNaming || !isInspectActive()) {
            return false;
        }
        // 'F' (GLFW_KEY_F == 70): trigger/toggle CS:GO weapon inspect animation in HILT stage
        if (keyCode == 70) {
            if (showcaseStartNanos != 0L) {
                showcaseStartNanos = 0L;
            } else {
                showcaseStartNanos = System.nanoTime();
            }
            return true;
        }
        return false;
    }

    public static boolean onMouseClicked(int button, boolean doubleClick) {
        if (button != 0 || !isInspectActive()) {
            return false;
        }
        if (doubleClick) {
            resetInspectPose();
            return true;
        }
        // Freeze current smoothed pose if interrupting a running 'F' showcase animation
        if (showcaseStartNanos != 0L) {
            targetQx = smoothQx;
            targetQy = smoothQy;
            targetQz = smoothQz;
            targetQw = smoothQw;
            showcaseStartNanos = 0L;
        }
        leftDragging = true;
        pressCursorPending = true;
        return true;
    }

    public static void onMouseReleased(int button) {
        if (button == 0) {
            leftDragging = false;
            pressCursorPending = false;
        }
    }

    public static void onFrameInput(boolean lmbDown, boolean shiftDown, int physWinH) {
        if (!isInspectActive()) {
            leftDragging = false;
            pressCursorPending = false;
            return;
        }
        if (!leftDragging) {
            return;
        }
        if (!lmbDown) {
            leftDragging = false;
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

        double[] basis = computeCameraBasis();
        double rx = basis[0], ry = basis[1], rz = basis[2];
        double ux = basis[3], uy = basis[4], uz = basis[5];

        if (shiftDown) {
            double step = 1.6 / Math.max(360.0, physWinH);
            double moveR = dx * step;
            double moveU = -dy * step;
            targetOffX = clamp((float) (targetOffX + rx * moveR + ux * moveU), -2.5f, 2.5f);
            targetOffY = clamp((float) (targetOffY + ry * moveR + uy * moveU), -0.42f, 2.0f);
            targetOffZ = clamp((float) (targetOffZ + rz * moveR + uz * moveU), -2.5f, 2.5f);
        } else {
            double sensMult = 0.45;
            try {
                String rawSens = System.getProperty("sao.qol.forgeSens");
                if (rawSens != null && !rawSens.isEmpty()) {
                    double parsed = Integer.parseInt(rawSens) / 100.0;
                    sensMult = parsed < 0.05 ? 0.05 : (parsed > 3.0 ? 3.0 : parsed);
                }
            } catch (Throwable ignored) {
            }
            double radPerPx = Math.toRadians((150.0 / Math.max(360.0, physWinH)) * sensMult);
            float[] qYaw = axisAngleQuat(ux, uy, uz, dx * radPerPx);
            float[] qPitch = axisAngleQuat(rx, ry, rz, dy * radPerPx);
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

    /**
     * Returns orthonormal camera basis in Minecraft world space:
     * [0..2] = Screen Right, [3..5] = Screen Up, [6..8] = Camera Forward.
     */
    private static double[] computeCameraBasis() {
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

        return new double[] { rx, ry, rz, ux, uy, uz, fx, fy, fz };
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
