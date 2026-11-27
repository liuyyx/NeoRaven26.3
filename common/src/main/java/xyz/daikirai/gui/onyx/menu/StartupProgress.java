package xyz.daikirai.gui.onyx.menu;

/** Startup overlay progress may briefly decrease as resource reload work is discovered. */
public final class StartupProgress {
    private static float progress;

    private StartupProgress() {
    }

    public static void update(float reloadProgress) {
        if (Float.isFinite(reloadProgress)) {
            progress = Math.max(progress, Math.min(1.0F, reloadProgress));
        }
    }

    public static float value() {
        return progress;
    }
}
