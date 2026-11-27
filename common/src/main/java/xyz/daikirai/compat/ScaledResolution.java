package xyz.daikirai.compat;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;

public final class ScaledResolution {
    private final int scaledWidth;
    private final int scaledHeight;
    private final double scaleFactor;

    public ScaledResolution(Minecraft minecraft) {
        Window window = minecraft.getWindow();
        this.scaledWidth = window.getGuiScaledWidth();
        this.scaledHeight = window.getGuiScaledHeight();
        this.scaleFactor = window.getGuiScale();
    }

    public int getScaledWidth() { return scaledWidth; }
    public int getScaledHeight() { return scaledHeight; }
    public double getScaledWidth_double() { return scaledWidth; }
    public double getScaledHeight_double() { return scaledHeight; }
    public int getScaleFactor() { return (int) scaleFactor; }
}
