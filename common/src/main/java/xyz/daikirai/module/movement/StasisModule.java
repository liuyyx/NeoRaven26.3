package xyz.daikirai.module.movement;

import xyz.daikirai.compat.LegacyInput;

import net.minecraft.world.phys.Vec3;

import net.minecraft.network.protocol.Packet;

import xyz.daikirai.util.PacketUtils;
import xyz.daikirai.client.Hypixel;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

public class StasisModule extends Module {
    public static StasisModule instance;
    public static SliderSetting pulse;
    public static boolean frozen;
    private static double savedX, savedY, savedZ;
    private static int frozenAt;
    private static int delay;

    public StasisModule(int key) {
        super("Stasis", Category.movement, key);
        instance = this;
    }

    public void link() {
        pulse = (SliderSetting) ModuleManager.setting(this, "Pulse");
    }

    @Override
    public void onPreUpdate() {
        Minecraft mc = Minecraft.getInstance();
        if (delay > 0 && --delay == 0) {
            freeze(true);
        }
        if (frozen) {
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(0.0, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, 0.0, mc.player.getDeltaMovement().z));
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, 0.0));
            if (!pulse.isAtMin() && mc.player.tickCount - frozenAt >= (int) pulse.getInput()) {
                freeze(false);
                delay = 1;
            }
        }
    }

    public static void freeze(boolean b) {
        Minecraft mc = Minecraft.getInstance();
        if (b) {
            savedX = mc.player.getDeltaMovement().x;
            savedY = mc.player.getDeltaMovement().y;
            savedZ = mc.player.getDeltaMovement().z;
            frozenAt = mc.player.tickCount;
        } else {
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(savedX, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, savedY, mc.player.getDeltaMovement().z));
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, savedZ));
        }
        frozen = b;
    }

    @Override
    public boolean onSendPacketAlways(net.minecraft.network.protocol.Packet<?> packet) {
        Minecraft mc = Minecraft.getInstance();
        if (!frozen) {
            return true;
        }
        ServerboundMovePlayerPacket p = (ServerboundMovePlayerPacket) packet;
        if (Hypixel.onHypixel() && !(p instanceof ServerboundMovePlayerPacket.Rot)) {
            PacketUtils.send(xyz.daikirai.compat.LegacyPackets.moveRot(mc.player.getYRot(), mc.player.getXRot(), xyz.daikirai.compat.LegacyPackets.onGround(mc.player)));
            return false;
        }
        return true;
    }

    public static void onS08() {
        freeze(false);
        delay = 3;
    }

    @Override
    public void onVelocityAlways() {
        if (!frozen) {
            return;
        }
        freeze(false);
        delay = 4;
    }

    @Override
    public void onDisable() {
        freeze(false);
        delay = 0;
    }

    @Override
    public void onPostPlayerInput() {
        Minecraft mc = Minecraft.getInstance();
        if (frozen || delay == 1) {
            xyz.daikirai.compat.LegacyInput.setForward(mc.player, 0.0f);
            xyz.daikirai.compat.LegacyInput.setStrafe(mc.player, 0.0f);
        }
    }

    @Override
    public void onEnable() {
        delay = 2;
    }
}
