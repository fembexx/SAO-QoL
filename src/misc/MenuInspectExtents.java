package misc;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Bootstrap-loaded whole-item 3D extent scanner for MenuInspectHook.
 *
 * Scans ALL layers of an ItemStackRenderState together (including vanilla/Blockbench quads,
 * ShapedBladeExtentsMixin forged blade vertices, and SAO custom 3D hilt/weapon meshes)
 * once per inspected item so multi-layer custom weapons stay 100% welded together and
 * spin around their true combined 3D center at an auto-fitted scale.
 *
 * MUST ONLY depend on java.base classes.
 */
public final class MenuInspectExtents implements Consumer<Object> {

    public static final MenuInspectExtents INSTANCE = new MenuInspectExtents();
    private static final float INV_SQRT2 = 0.70710677f;
    private static final float PIXEL_TO_UNIT = 0.0625f;

    private static volatile Object lastScannedStack = null;

    private static volatile Class<?> cachedVecClass = null;
    private static volatile Method cachedVecX = null;
    private static volatile Method cachedVecY = null;
    private static volatile Method cachedVecZ = null;

    private MenuInspectExtents() {}

    public static void reset() {
        lastScannedStack = null;
    }

    public static void updateForInspect(Object itemStack, Object renderState) {
        if (itemStack == null || renderState == null) {
            return;
        }
        if (itemStack == lastScannedStack) {
            return;
        }
        lastScannedStack = itemStack;

        MenuInspectHook.beginBladeExtentScan();
        boolean hadCustomMesh = false;
        try {
            hadCustomMesh = scanSaoSpecialMeshLayers(renderState);
        } catch (Throwable ignored) {
        }
        try {
            Method visit = renderState.getClass().getMethod("visitExtents", Consumer.class);
            scanningCustomOnly = hadCustomMesh && isPureSpecialLayers(renderState);
            visit.invoke(renderState, INSTANCE);
        } catch (Throwable ignored) {
        } finally {
            scanningCustomOnly = false;
        }
        MenuInspectHook.finishBladeExtentScan();
    }

    private static volatile boolean scanningCustomOnly = false;

    @Override
    public void accept(Object vec) {
        if (vec == null) {
            return;
        }
        try {
            Class<?> vc = vec.getClass();
            Method mx = cachedVecX;
            Method my = cachedVecY;
            Method mz = cachedVecZ;
            if (vc != cachedVecClass || mx == null || my == null || mz == null) {
                mx = vc.getMethod("x");
                my = vc.getMethod("y");
                mz = vc.getMethod("z");
                mx.setAccessible(true);
                my.setAccessible(true);
                mz.setAccessible(true);
                cachedVecX = mx;
                cachedVecY = my;
                cachedVecZ = mz;
                cachedVecClass = vc;
            }
            float x = ((Number) mx.invoke(vec)).floatValue();
            float y = ((Number) my.invoke(vec)).floatValue();
            float z = ((Number) mz.invoke(vec)).floatValue();

            // Ignore dummy (-0.5,-0.5,-0.5)..(+0.5,+0.5,+0.5) placeholder corners from hbquxnwpgcmdtnnq
            // when we already scanned its true 3D weapon/hilt mesh vertices directly.
            if (scanningCustomOnly
                    && (Math.abs(Math.abs(x) - 0.5f) < 1.0e-4f)
                    && (Math.abs(Math.abs(y) - 0.5f) < 1.0e-4f)
                    && (Math.abs(Math.abs(z) - 0.5f) < 1.0e-4f)) {
                return;
            }
            MenuInspectHook.accumulateBladeExtent(x, y, z);
        } catch (Throwable ignored) {
        }
    }

    private static boolean isPureSpecialLayers(Object renderState) {
        Object[] layers = extractActiveLayers(renderState);
        if (layers == null || layers.length == 0) {
            return false;
        }
        for (Object layer : layers) {
            if (layer == null || findSpecialRenderer(layer) == null) {
                return false;
            }
        }
        return true;
    }

    private static boolean scanSaoSpecialMeshLayers(Object renderState) {
        Object[] layers = extractActiveLayers(renderState);
        if (layers == null || layers.length == 0) {
            return false;
        }
        boolean scannedAny = false;
        for (Object layer : layers) {
            if (layer == null) {
                continue;
            }
            Object special = findSpecialRenderer(layer);
            if (special == null) {
                continue;
            }
            String clsName = special.getClass().getName();
            if (!clsName.startsWith("com.cxrpss.saomod.")) {
                continue;
            }
            if (scanSaoDiagonalMeshRenderer(special)) {
                scannedAny = true;
            }
        }
        return scannedAny;
    }

    private static Object[] extractActiveLayers(Object renderState) {
        Class<?> cls = renderState.getClass();
        Object[] allLayers = null;
        int activeCount = -1;
        for (Field f : cls.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers())) {
                continue;
            }
            Class<?> ft = f.getType();
            if (ft.isArray() && ft.getComponentType().getName().contains("LayerRenderState")) {
                f.setAccessible(true);
                try {
                    allLayers = (Object[]) f.get(renderState);
                } catch (Throwable ignored) {
                }
            } else if (ft == int.class) {
                f.setAccessible(true);
                try {
                    int val = f.getInt(renderState);
                    if ("layerCount".equals(f.getName())) {
                        activeCount = val;
                    } else if (activeCount < 0 && val > 0 && (allLayers == null || val <= allLayers.length)) {
                        activeCount = val;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        if (allLayers == null) {
            return null;
        }
        int limit = (activeCount >= 0 && activeCount <= allLayers.length) ? activeCount : allLayers.length;
        Object[] out = new Object[limit];
        System.arraycopy(allLayers, 0, out, 0, limit);
        return out;
    }

    private static Object findSpecialRenderer(Object layer) {
        for (Field f : layer.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers())) {
                continue;
            }
            if (f.getType().getName().contains("SpecialModelRenderer")) {
                f.setAccessible(true);
                try {
                    return f.get(layer);
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    /**
     * Scans SAO's custom 3D weapon/hilt SpecialModelRenderer (hbquxnwpgcmdtnnq),
     * whose getExtents() hardcodes (0,0,0)..(1,1,1) even for oversized greatswords and spears.
     */
    private static boolean scanSaoDiagonalMeshRenderer(Object special) {
        Method meshGetter = null;
        for (Method m : special.getClass().getDeclaredMethods()) {
            if (Modifier.isStatic(m.getModifiers()) || m.getParameterCount() != 0) {
                continue;
            }
            Class<?> rt = m.getReturnType();
            if (!rt.isPrimitive() && rt != Object.class && rt != String.class
                    && rt.getName().startsWith("com.cxrpss.saomod.")) {
                meshGetter = m;
                break;
            }
        }
        if (meshGetter == null) {
            return false;
        }
        meshGetter.setAccessible(true);
        Object mesh;
        try {
            mesh = meshGetter.invoke(special);
        } catch (Throwable t) {
            return false;
        }
        if (mesh == null) {
            return false;
        }

        List<float[]> floatArrays = new ArrayList<>();
        for (Field f : mesh.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers()) || f.getType() != float[].class) {
                continue;
            }
            f.setAccessible(true);
            try {
                float[] arr = (float[]) f.get(mesh);
                if (arr != null && arr.length > 0) {
                    floatArrays.add(arr);
                }
            } catch (Throwable ignored) {
            }
        }
        if (floatArrays.isEmpty()) {
            return false;
        }

        // Variant 1 (kpvytoqdnrlfpxqu): 8 parallel float[] arrays of equal length N
        // (x0, y0, x1, y1, x2, y2, zHalf, along)
        if (floatArrays.size() >= 7) {
            int n = floatArrays.get(0).length;
            boolean sameLen = n >= 2;
            for (int i = 1; i < 7 && sameLen; i++) {
                if (floatArrays.get(i).length != n) {
                    sameLen = false;
                }
            }
            if (sameLen) {
                float[] x0 = floatArrays.get(0);
                float[] y0 = floatArrays.get(1);
                float[] x1 = floatArrays.get(2);
                float[] y1 = floatArrays.get(3);
                float[] x2 = floatArrays.get(4);
                float[] y2 = floatArrays.get(5);
                float[] zh = floatArrays.get(6);
                for (int i = 0; i < n; i++) {
                    float zOff = Math.abs(zh[i]);
                    accumulatePixelDiagonalPoint(x0[i], y0[i], 8.0f + zOff);
                    accumulatePixelDiagonalPoint(x0[i], y0[i], 8.0f - zOff);
                    accumulatePixelDiagonalPoint(x1[i], y1[i], 8.0f + zOff);
                    accumulatePixelDiagonalPoint(x2[i], y2[i], 8.0f + zOff);
                }
                return true;
            }
        }

        // Variant 2 (cinhoiusrfvlxuxh): 3 float[] arrays of lengths (12*Q xyz, 8*Q uv, 3*Q normal)
        float[] longest = null;
        for (float[] arr : floatArrays) {
            if (longest == null || arr.length > longest.length) {
                longest = arr;
            }
        }
        if (longest != null && longest.length >= 12 && (longest.length % 12) == 0) {
            for (int i = 0; i + 2 < longest.length; i += 3) {
                accumulatePixelDiagonalPoint(longest[i], longest[i + 1], longest[i + 2]);
            }
            return true;
        }
        return false;
    }

    /**
     * Transforms a [0..16+] pixel-space vertex by SAO's diagonal weapon matrix:
     * translate(-0.5) * scale(1/16) * translate(8,8,8) * Rz(-45°) * translate(-8,-8,-8).
     */
    private static void accumulatePixelDiagonalPoint(float px, float py, float pz) {
        float dx = px - 8.0f;
        float dy = py - 8.0f;
        float dz = pz - 8.0f;
        float rx = (dx + dy) * INV_SQRT2;
        float ry = (dy - dx) * INV_SQRT2;
        MenuInspectHook.accumulateBladeExtent(
                rx * PIXEL_TO_UNIT,
                ry * PIXEL_TO_UNIT,
                dz * PIXEL_TO_UNIT);
    }
}
