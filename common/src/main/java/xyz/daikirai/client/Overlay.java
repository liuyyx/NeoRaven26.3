package xyz.daikirai.client;

import xyz.daikirai.gui.ClickGui;
import xyz.daikirai.gui.HudEditor;
import xyz.daikirai.module.SettingsModule;
import xyz.daikirai.module.render.WatermarkModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;

public final class Overlay {
    private static final Minecraft mc = Minecraft.getInstance();

    private Overlay() {
    }

    public static boolean canRender() {
        return Chat.inWorld() && !mc.getDebugOverlay().showDebugScreen() && true
                // Island replaces this container with a HUD card; keep the other HUDs visible too.
                && (mc.gui.screen() == null || WatermarkModule.replacesChestScreen()
                || !SettingsModule.chatAsInventory.isToggled() && mc.gui.screen() instanceof ChatScreen);
    }

    public static boolean screenOpen() {
        return !(mc.gui.screen() == null || ownScreen() || !SettingsModule.chatAsInventory.isToggled() && mc.gui.screen() instanceof ChatScreen);
    }

    public static boolean ownScreen() {
        return mc.gui.screen() instanceof ClickGui || mc.gui.screen() instanceof HudEditor;
    }
}
