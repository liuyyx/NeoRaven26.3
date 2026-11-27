package xyz.daikirai.via;

import io.netty.channel.Channel;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.Connection;

/** Placeholder for the removed 1.8 protocol translator. */
public final class ViaCompatibility {
    private ViaCompatibility() {
    }

    public static boolean usesMovement1206(Connection connection) { return false; }
    public static void attach(Channel channel) { }
    public static void reorderAfterCompression(Channel channel) { }
    public static Packet<?> restorePositionCorrection(Channel channel, Packet<?> packet) { return packet; }
    public static void flushAttackSwing(Connection connection) { }
}
