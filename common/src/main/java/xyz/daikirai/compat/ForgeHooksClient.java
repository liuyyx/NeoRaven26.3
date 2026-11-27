package xyz.daikirai.compat;

import net.minecraft.client.gui.screens.Screen;

public final class ForgeHooksClient {
    private ForgeHooksClient() {
    }

    public static void handleCameraTransforms(Object model, net.minecraft.world.item.ItemDisplayContext context) {
    }

    public static void drawScreen(Screen screen, int mouseX, int mouseY, float partialTicks) {
        if (screen instanceof NeoRavenScreen legacy) {
            legacy.drawScreen(mouseX, mouseY, partialTicks);
        }
    }
}
