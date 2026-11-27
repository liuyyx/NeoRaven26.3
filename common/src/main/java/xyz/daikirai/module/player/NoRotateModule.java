package xyz.daikirai.module.player;

import net.minecraft.world.phys.Vec3;

import net.minecraft.network.protocol.Packet;

import xyz.daikirai.util.PacketUtils;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import xyz.daikirai.compat.ReflectionHelper;

public class NoRotateModule extends Module {
    public static NoRotateModule instance;
    public static long lastS08;
    public static long lastSetback;

    public NoRotateModule(int key) {
        super("NoRotate", Category.player, key);
        instance = this;
    }

    public static boolean sinceS08(long ms) {
        return System.currentTimeMillis() - lastS08 < ms;
    }

    public static boolean sinceSetback(long ms) {
        return System.currentTimeMillis() - lastSetback < ms;
    }

    private static void onS08(ClientboundPlayerPositionPacket p) {
        lastS08 = System.currentTimeMillis();
        if (xyz.daikirai.module.movement.StasisModule.frozen) {
            xyz.daikirai.module.movement.StasisModule.onS08();
        }
        if (xyz.daikirai.module.movement.TimerModule.instance != null) {
            xyz.daikirai.module.movement.TimerModule.onS08();
        }
        if (xyz.daikirai.module.minigames.SkyWarsModule.pearlAt > 0L) {
            xyz.daikirai.module.minigames.SkyWarsModule.onSetback();
        }
    }

    private static void onSetback(ClientboundPlayerPositionPacket p) {
        lastSetback = lastS08;
        xyz.daikirai.module.Module longJump = xyz.daikirai.module.ModuleManager.enabled("Long Jump");
        if (longJump != null) {
            xyz.daikirai.client.Chat.moduleMessage(longJump, "&cReceived setback, disabling.");
            longJump.disable();
        }
    }

    @Override
    public boolean onReceivePacketAlways(net.minecraft.network.protocol.Packet packet, net.minecraft.network.PacketListener handler) {
        Minecraft mc = Minecraft.getInstance();
        ClientboundPlayerPositionPacket p = (ClientboundPlayerPositionPacket) packet;
        if (mc.player == null) {
            return true;
        }
        onS08(p);
        if (xyz.daikirai.compat.LegacyPackets.pitch(p) == 0.0f) {
            return true;
        }
        onSetback(p);
        if (instance == null || !instance.isEnabled()) {
            return true;
        }
        double x = p.change().position().x;
        double y = p.change().position().y;
        double z = p.change().position().z;
        float yaw = xyz.daikirai.compat.LegacyPackets.yaw(p);
        float pitch = xyz.daikirai.compat.LegacyPackets.pitch(p);
        if (p.relatives().contains(net.minecraft.world.entity.Relative.X)) {
            x += mc.player.getX();
        } else {
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(0.0, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
        }
        if (p.relatives().contains(net.minecraft.world.entity.Relative.Y)) {
            y += mc.player.getY();
        } else {
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, 0.0, mc.player.getDeltaMovement().z));
        }
        if (p.relatives().contains(net.minecraft.world.entity.Relative.Z)) {
            z += mc.player.getZ();
        } else {
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, 0.0));
        }
        if (p.relatives().contains(net.minecraft.world.entity.Relative.X_ROT)) {
            pitch += mc.player.getXRot();
        }
        if (p.relatives().contains(net.minecraft.world.entity.Relative.Y_ROT)) {
            yaw += mc.player.getYRot();
        }
        mc.player.xOld = x;
        mc.player.yOld = y;
        mc.player.zOld = z;
        mc.player.setPos(x, y, z);
        PacketUtils.send(xyz.daikirai.compat.LegacyPackets.movePosRot(mc.player.getX(), mc.player.getBoundingBox().minY, mc.player.getZ(), yaw % 360.0f, pitch % 360.0f, false));
        try {
            boolean done = ReflectionHelper.getPrivateValue(ClientPacketListener.class, mc.getConnection(), "doneLoadingTerrain", "field_147309_h");
            if (!done) {
                mc.player.xOld = mc.player.getX();
                mc.player.yOld = mc.player.getY();
                mc.player.zOld = mc.player.getZ();
                ReflectionHelper.setPrivateValue(ClientPacketListener.class, mc.getConnection(), true, "doneLoadingTerrain", "field_147309_h");
                mc.execute(() -> mc.gui.setScreen(null));
            }
        } catch (Exception ignored) {
        }
        return false;
    }
}
