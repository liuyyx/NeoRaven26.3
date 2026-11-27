package xyz.daikirai.compat;

import net.minecraft.client.Minecraft;

public final class CursorCompat {
    private CursorCompat() {
    }

    public static boolean isGrabbed() {
        return Minecraft.getInstance() != null && Minecraft.getInstance().mouseHandler.isMouseGrabbed();
    }

    public static double x() {
        return Minecraft.getInstance() == null ? 0.0 : Minecraft.getInstance().mouseHandler.getScaledXPos(Minecraft.getInstance().getWindow());
    }

    public static double y() {
        return Minecraft.getInstance() == null ? 0.0 : Minecraft.getInstance().mouseHandler.getScaledYPos(Minecraft.getInstance().getWindow());
    }

    public static void grab() {
        if (Minecraft.getInstance() != null) {
            Minecraft.getInstance().mouseHandler.grabMouse();
        }
    }

    public static void release() {
        if (Minecraft.getInstance() != null) {
            Minecraft.getInstance().mouseHandler.releaseMouse();
        }
    }
}
