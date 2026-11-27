package xyz.daikirai.util;

import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.network.protocol.Packet;

import java.util.ArrayList;
import java.util.List;

public final class PacketQueue {
    private static final Minecraft mc = Minecraft.getInstance();

    public static boolean active;
    private static int holders;
    private static final List<Packet<?>> held = new ArrayList<Packet<?>>();
    public static int ticks;

    private PacketQueue() {
    }

    public static void flush() {
        if (!held.isEmpty()) {
            for (Packet<?> p : held) {
                PacketUtils.receive(p);
            }
            held.clear();
        }
    }

    /** Throw away everything that is currently held without sending it (Rise's {@code cQ.clear()}). */
    public static void drop() {
        held.clear();
    }

    public static void open() {
        if (!active) {
            active = true;
            ticks = 0;
        }
        ++holders;
    }

    public static void close() {
        if (!active) {
            return;
        }
        if (--holders > 0) {
            return;
        }
        if (blinking()) {
            holders = 1;
            return;
        }
        active = false;
        flush();
    }

    public static void closeAll() {
        if (!active) {
            return;
        }
        holders = 1;
        close();
        Module blink = ModuleManager.get("Blink");
        if (blinking()) {
            blink.disable();
        }
    }

    public static void onJoinWorld() {
        held.clear();
        closeAll();
    }

    public static void tick() {
        if (mc.player == null || mc.level == null || mc.gui.screen() instanceof DeathScreen) {
            held.clear();
            closeAll();
            return;
        }
        ++ticks;
        Module blink = ModuleManager.get("Blink");
        if (blinking()) {
            blink.onPacketQueueTick();
        }
    }

    public static boolean hold(Packet<?> packet) {
        if (mc.player == null || mc.level == null || mc.isLocalServer()) {
            return true;
        }
        if (!xyz.daikirai.hook.Hooks.finalSendCheck(packet)) {
            return false;
        }
        held.add(packet);
        Module blink = ModuleManager.get("Blink");
        if (blinking()) {
            blink.onPacketHeld(packet);
        }
        return false;
    }

    private static boolean blinking() {
        Module blink = ModuleManager.get("Blink");
        return blink != null && blink.isBlinking();
    }
}
