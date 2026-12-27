package blacksmithing;

import java.util.function.Supplier;

/**
 * Bootstrap-loaded perspective homography rasterizer and GPU texture state for the
 * in-game Blacksmithing Blade Overlay (rendered directly via GuiGraphicsExtractor.blit).
 * MUST ONLY depend on java.base classes.
 */
public final class BlacksmithQuad {

    private static final Supplier<String> LABEL = () -> "blacksmith_blade_overlay";

    private static volatile int boxX = 0;
    private static volatile int boxY = 0;
    private static volatile int boxW = 0;
    private static volatile int boxH = 0;
    private static volatile int texW = 0;
    private static volatile int texH = 0;
    private static volatile int[] pixels = null;
    private static volatile int warpVersion = 0;

    private static int lastRenderVer = -1;
    private static long lastKey1 = Long.MIN_VALUE;
    private static long lastKey2 = Long.MIN_VALUE;

    private static volatile int uploadedVersion = -1;
    private static volatile Object textureId = null;
    private static volatile Object pendingReleaseId = null;

    private BlacksmithQuad() {}

    public static Supplier<String> labelSupplier() {
        return LABEL;
    }

    public static int getBoxX() {
        return boxX;
    }

    public static int getBoxY() {
        return boxY;
    }

    public static int getBoxW() {
        return boxW;
    }

    public static int getBoxH() {
        return boxH;
    }

    public static int getTexW() {
        return texW;
    }

    public static int getTexH() {
        return texH;
    }

    public static int[] getPixels() {
        return pixels;
    }

    public static int getWarpVersion() {
        return warpVersion;
    }

    public static int getUploadedVersion() {
        return uploadedVersion;
    }

    public static Object getTextureId() {
        return textureId;
    }

    public static void markUploaded(int version, Object id) {
        uploadedVersion = version;
        textureId = id;
    }

    public static Object consumePendingReleaseId() {
        Object id = pendingReleaseId;
        if (id != null) {
            pendingReleaseId = null;
        }
        return id;
    }

    public static void clearCache() {
        if (textureId != null) {
            pendingReleaseId = textureId;
        }
        uploadedVersion = -1;
        textureId = null;
        lastRenderVer = -1;
        lastKey1 = Long.MIN_VALUE;
        lastKey2 = Long.MIN_VALUE;
    }

    /**
     * Warps active blade blueprint pixels (tw x th) into a clipped 2x-supersampled GUI quad texture
     * matching the 4 projected 3D blade surface corners (p0=(0,0), p1=(1,0), p2=(1,1), p3=(0,1)),
     * with crisp 1px contrasting voxel block borders so every 0.25px cell stands out clearly.
     */
    public static boolean prepare(
            int renderVer,
            int tw,
            int th,
            int[] src,
            int screenW,
            int screenH,
            double x0, double y0,
            double x1, double y1,
            double x2, double y2,
            double x3, double y3) {
        if (src == null || tw <= 0 || th <= 0 || src.length < tw * th || screenW <= 1 || screenH <= 1) {
            return false;
        }
        if (!Double.isFinite(x0) || !Double.isFinite(y0)
                || !Double.isFinite(x1) || !Double.isFinite(y1)
                || !Double.isFinite(x2) || !Double.isFinite(y2)
                || !Double.isFinite(x3) || !Double.isFinite(y3)) {
            return false;
        }

        int minX = (int) Math.floor(Math.min(Math.min(x0, x1), Math.min(x2, x3)));
        int minY = (int) Math.floor(Math.min(Math.min(y0, y1), Math.min(y2, y3)));
        int maxX = (int) Math.ceil(Math.max(Math.max(x0, x1), Math.max(x2, x3)));
        int maxY = (int) Math.ceil(Math.max(Math.max(y0, y1), Math.max(y2, y3)));

        int bx = Math.max(0, minX);
        int by = Math.max(0, minY);
        int bx1 = Math.min(screenW, maxX);
        int by1 = Math.min(screenH, maxY);
        int bw = bx1 - bx;
        int bh = by1 - by;
        if (bw <= 1 || bh <= 1 || bw > 8192 || bh > 8192) {
            return false;
        }

        double scale = Math.min(2.0, 960.0 / Math.max(bw, bh));
        int rw = Math.max(2, (int) Math.round(bw * scale));
        int rh = Math.max(2, (int) Math.round(bh * scale));

        long k1 = 1469598103934665603L;
        k1 = (k1 ^ tw) * 1099511628211L;
        k1 = (k1 ^ th) * 1099511628211L;
        k1 = (k1 ^ bx) * 1099511628211L;
        k1 = (k1 ^ by) * 1099511628211L;
        k1 = (k1 ^ bw) * 1099511628211L;
        k1 = (k1 ^ bh) * 1099511628211L;
        k1 = (k1 ^ rw) * 1099511628211L;
        k1 = (k1 ^ rh) * 1099511628211L;
        k1 = (k1 ^ Math.round(x0 * 8.0)) * 1099511628211L;
        k1 = (k1 ^ Math.round(y0 * 8.0)) * 1099511628211L;

        long k2 = 1469598103934665603L;
        k2 = (k2 ^ Math.round(x1 * 8.0)) * 1099511628211L;
        k2 = (k2 ^ Math.round(y1 * 8.0)) * 1099511628211L;
        k2 = (k2 ^ Math.round(x2 * 8.0)) * 1099511628211L;
        k2 = (k2 ^ Math.round(y2 * 8.0)) * 1099511628211L;
        k2 = (k2 ^ Math.round(x3 * 8.0)) * 1099511628211L;
        k2 = (k2 ^ Math.round(y3 * 8.0)) * 1099511628211L;

        int[] dst = pixels;
        if (renderVer == lastRenderVer
                && k1 == lastKey1
                && k2 == lastKey2
                && dst != null
                && dst.length == rw * rh) {
            boxX = bx;
            boxY = by;
            boxW = bw;
            boxH = bh;
            texW = rw;
            texH = rh;
            return true;
        }

        double scaleX = rw / (double) bw;
        double scaleY = rh / (double) bh;
        double sx0 = (x0 - bx) * scaleX, sy0 = (y0 - by) * scaleY;
        double sx1 = (x1 - bx) * scaleX, sy1 = (y1 - by) * scaleY;
        double sx2 = (x2 - bx) * scaleX, sy2 = (y2 - by) * scaleY;
        double sx3 = (x3 - bx) * scaleX, sy3 = (y3 - by) * scaleY;

        double dx1 = sx1 - sx2;
        double dx2 = sx3 - sx2;
        double dy1 = sy1 - sy2;
        double dy2 = sy3 - sy2;
        double sumX = sx0 - sx1 + sx2 - sx3;
        double sumY = sy0 - sy1 + sy2 - sy3;
        double det = dx1 * dy2 - dx2 * dy1;
        if (Math.abs(det) < 1.0e-7) {
            return false;
        }
        double hg = (sumX * dy2 - dx2 * sumY) / det;
        double hh = (dx1 * sumY - sumX * dy1) / det;
        double ha = sx1 - sx0 + hg * sx1;
        double hb = sx3 - sx0 + hh * sx3;
        double hc = sx0;
        double hd = sy1 - sy0 + hg * sy1;
        double he = sy3 - sy0 + hh * sy3;
        double hf = sy0;

        double i00 = he - hf * hh;
        double i01 = hc * hh - hb;
        double i02 = hb * hf - hc * he;
        double i10 = hf * hg - hd;
        double i11 = ha - hc * hg;
        double i12 = hc * hd - ha * hf;
        double i20 = hd * hh - he * hg;
        double i21 = hb * hg - ha * hh;
        double i22 = ha * he - hb * hd;

        if (dst == null || dst.length != rw * rh) {
            dst = new int[rw * rh];
        }

        double cellTexU = 0.5 * (Math.hypot(sx1 - sx0, sy1 - sy0) + Math.hypot(sx2 - sx3, sy2 - sy3)) / tw;
        double cellTexV = 0.5 * (Math.hypot(sx3 - sx0, sy3 - sy0) + Math.hypot(sx2 - sx1, sy2 - sy1)) / th;
        boolean drawOutline = (cellTexU >= 3.2 && cellTexV >= 3.2);
        double bwU = drawOutline ? Math.min(0.22, 1.05 / cellTexU) : 0.0;
        double bwV = drawOutline ? Math.min(0.22, 1.05 / cellTexV) : 0.0;
        double hiU = 1.0 - bwU;
        double hiV = 1.0 - bwV;

        for (int py = 0; py < rh; py++) {
            double cy = py + 0.5;
            int rowOff = py * rw;
            double baseU = i01 * cy + i02;
            double baseV = i11 * cy + i12;
            double baseW = i21 * cy + i22;
            for (int px = 0; px < rw; px++) {
                double cx = px + 0.5;
                double w = i20 * cx + baseW;
                if (Math.abs(w) < 1.0e-8) {
                    dst[rowOff + px] = 0;
                    continue;
                }
                double u = (i00 * cx + baseU) / w;
                double v = (i10 * cx + baseV) / w;
                if (u < 0.0 || u >= 1.0 || v < 0.0 || v >= 1.0) {
                    dst[rowOff + px] = 0;
                    continue;
                }
                double su = u * tw;
                double sv = v * th;
                int tx = Math.min(tw - 1, (int) su);
                int ty = Math.min(th - 1, (int) sv);
                int argb = src[ty * tw + tx];
                if (argb == 0) {
                    dst[rowOff + px] = 0;
                    continue;
                }
                if (drawOutline) {
                    double fu = su - tx;
                    double fv = sv - ty;
                    if (fu < bwU || fu > hiU || fv < bwV || fv > hiV) {
                        argb = styleVoxelBorder(argb);
                    }
                }
                dst[rowOff + px] = argb;
            }
        }

        pixels = dst;
        boxX = bx;
        boxY = by;
        boxW = bw;
        boxH = bh;
        texW = rw;
        texH = rh;
        lastRenderVer = renderVer;
        lastKey1 = k1;
        lastKey2 = k2;
        warpVersion++;
        return true;
    }

    public static int styleVoxelBorder(int argb) {
        int a = argb & 0xFF000000;
        int rgb = argb & 0x00FFFFFF;
        int r = (rgb >>> 16) & 0xFF;
        int g = (rgb >>> 8) & 0xFF;
        int b = rgb & 0xFF;
        int lum = (r * 77 + g * 150 + b * 29) >> 8;
        int target = (lum < 85) ? 0xF8FAFC : 0x0F172A;
        float t = (lum < 85) ? 0.56f : 0.64f;
        int tr = (target >>> 16) & 0xFF;
        int tg = (target >>> 8) & 0xFF;
        int tb = target & 0xFF;
        int nr = Math.round(r + (tr - r) * t);
        int ng = Math.round(g + (tg - g) * t);
        int nb = Math.round(b + (tb - b) * t);
        return a | ((nr & 0xFF) << 16) | ((ng & 0xFF) << 8) | (nb & 0xFF);
    }
}
