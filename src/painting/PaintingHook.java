package painting;

/**
 * Bootstrap-loaded grid toggle called by the transformed painting screen.
 * MUST ONLY depend on java.base classes so NeoForge's ModuleClassLoader can invoke it safely.
 */
public final class PaintingHook {

    private static volatile boolean gridEnabled = false;

    private PaintingHook() {}

    public static boolean isGridEnabled() {
        if ("false".equals(System.getProperty("sao.qol.active"))
                || "false".equals(System.getProperty("sao.qol.paintGrid"))) {
            return false;
        }
        return gridEnabled;
    }

    public static void toggleGrid() {
        if ("false".equals(System.getProperty("sao.qol.active"))
                || "false".equals(System.getProperty("sao.qol.paintGrid"))) {
            gridEnabled = false;
            return;
        }
        gridEnabled = !gridEnabled;
    }

    public static String gridLabel() {
        return isGridEnabled() ? "Grid: ON" : "Grid: OFF";
    }

    public static Runnable gridToggleRunnable() {
        return PaintingHook::toggleGrid;
    }

    public static boolean isOverGridButton(double vx, double vy) {
        if ("false".equals(System.getProperty("sao.qol.active"))
                || "false".equals(System.getProperty("sao.qol.paintGrid"))) {
            return false;
        }
        return vx >= 514.0 && vx <= 586.0 && vy >= 30.0 && vy <= 50.0;
    }
}
