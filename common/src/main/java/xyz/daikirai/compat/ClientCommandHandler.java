package xyz.daikirai.compat;

import net.minecraft.client.Minecraft;

public final class ClientCommandHandler {
    public static final ClientCommandHandler instance = new ClientCommandHandler();

    private ClientCommandHandler() {
    }

    public int executeCommand(Object sender, String command) {
        if (Minecraft.getInstance().getConnection() == null || command.length() < 2) return 0;
        Minecraft.getInstance().getConnection().sendCommand(command.substring(1));
        return 1;
    }
}
