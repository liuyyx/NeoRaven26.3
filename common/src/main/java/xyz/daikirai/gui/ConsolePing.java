package xyz.daikirai.gui;

import net.minecraft.network.protocol.Packet;

import xyz.daikirai.client.Chat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import xyz.daikirai.compat.ClientChatReceivedEvent;
import xyz.daikirai.compat.SubscribeEvent;

public class ConsolePing {
    private static final String PROBE = "///";
    private static final String REPLY = "Unknown";

    public static boolean pending;
    public static ConsolePing listener;
    public static long sentAt;

    public static void start() {
        Console.print("&eChecking...", 1);
        if (pending) {
            Console.print("&cPlease wait.", 0);
            return;
        }
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) {
            Console.print("&cNot connected.", 0);
            return;
        }
        listener = new ConsolePing();
        xyz.daikirai.NeoRaven.EVENT_BUS.register(listener);
        pending = true;
        sentAt = System.currentTimeMillis();
        connection.sendChat(PROBE);
    }

    public void finish() {
        pending = false;
        if (listener != null) {
            xyz.daikirai.NeoRaven.EVENT_BUS.unregister(listener);
            listener = null;
        }
        int n = (int) (System.currentTimeMillis() - sentAt) - 20;
        if (n < 0) {
            n = 0;
        }
        Console.print("Your ping: " + n + "ms", 0);
        reset();
    }

    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent event) {
        if (!pending || event.type == 2 || !Chat.inWorld()) {
            return;
        }
        String s = Chat.strip(event.message.getString());
        if (s.isEmpty()) {
            return;
        }
        if (s.startsWith(REPLY)) {
            event.setCanceled(true);
            this.finish();
        }
    }

    public static void reset() {
        pending = false;
        sentAt = 0L;
        listener = null;
    }
}
