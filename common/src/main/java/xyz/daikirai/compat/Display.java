package xyz.daikirai.compat;

import net.minecraft.client.Minecraft;

public final class Display {
    private Display() {
    }

    public static int getWidth() {
        return Minecraft.getInstance().getWindow().getWidth();
    }

    public static int getHeight() {
        return Minecraft.getInstance().getWindow().getHeight();
    }

    public static boolean isActive() {
        return Minecraft.getInstance().getWindow() != null;
    }

    public static boolean isCreated() {
        return net.minecraft.client.Minecraft.getInstance() != null;
    }

    public static void update() {
    }
}
