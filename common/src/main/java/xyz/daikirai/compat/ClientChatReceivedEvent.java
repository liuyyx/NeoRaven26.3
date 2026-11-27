package xyz.daikirai.compat;

import net.minecraft.network.chat.Component;

public final class ClientChatReceivedEvent extends Event {
    public Component message;
    public final byte type;

    public ClientChatReceivedEvent(Component message, byte type) {
        super(true);
        this.message = message;
        this.type = type;
    }

    public ClientChatReceivedEvent(Component message) {
        this(message, (byte) 0);
    }
}
