package xyz.daikirai.compat;

public final class MouseButtons {
    private MouseButtons() {
    }

    /** LWJGL2 buttons 0–7 to SDL buttons 1–8, with the middle and right buttons reordered. */
    public static int toSdl(int lwjglButton) {
        return switch (lwjglButton) {
            case 0 -> 1;
            case 1 -> 3;
            case 2 -> 2;
            default -> lwjglButton >= 3 && lwjglButton <= 7 ? lwjglButton + 1 : -1;
        };
    }

    public static int toLwjgl2(int sdlButton) {
        return switch (sdlButton) {
            case 1 -> 0;
            case 2 -> 2;
            case 3 -> 1;
            default -> sdlButton >= 4 && sdlButton <= 8 ? sdlButton - 1 : -1;
        };
    }
}
