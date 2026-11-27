package xyz.daikirai.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.TransferState;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

import java.util.Map;

/** Starts a 26.3 connect screen while keeping the 1.8 constructor shape. */
public final class GuiConnecting extends NeoRavenScreen {
    private final net.minecraft.client.gui.screens.Screen parent;
    private final Minecraft minecraft;
    private final ServerData data;

    public GuiConnecting(net.minecraft.client.gui.screens.Screen parent, Minecraft minecraft, ServerData data) {
        this.parent = parent;
        this.minecraft = minecraft;
        this.data = data;
    }

    @Override
    protected void init() {
        super.init();
        ConnectScreen.startConnecting(parent, minecraft, ServerAddress.parseString(data.ip), data, false,
                new TransferState(Map.of(), Map.of(), false));
    }
}
