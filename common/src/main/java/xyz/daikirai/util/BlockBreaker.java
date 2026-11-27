package xyz.daikirai.util;

import net.minecraft.network.protocol.Packet;

import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.world.level.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import xyz.daikirai.compat.MovingObjectPosition;

public final class BlockBreaker {
    private static final Minecraft mc = Minecraft.getInstance();

    public static boolean sending;
    public static ServerboundPlayerActionPacket.Action lastAction;

    private BlockBreaker() {
    }

    private static Module bedAura() {
        return ModuleManager.get("BedAura");
    }

    private static double range() {
        return ((SliderSetting) ModuleManager.setting(bedAura(), "Range")).getInput();
    }

    public static void swing() {
        PlayerUtils.swing(((ButtonSetting) ModuleManager.setting(bedAura(), "Silent swing")).isToggled(), false);
    }

    public static void abort(BlockPos pos) {
        mc.level.destroyBlockProgress(mc.player.getId(), pos, -1);
        if (mc.player.getAbilities().instabuild) {
            return;
        }
        sending = true;
        lastAction = ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK;
        PacketUtils.send(new ServerboundPlayerActionPacket(lastAction, pos, Direction.DOWN));
        sending = false;
    }

    public static void stop(BlockPos pos) {
        mc.level.destroyBlockProgress(mc.player.getId(), pos, -1);
        Direction facing = Direction.UP;
        float[] r = RotationUtils.toBlock(pos, null);
        MovingObjectPosition hit = PlayerUtils.rayTraceBlocks(range(), r[0], r[1]);
        if (hit != null) {
            facing = hit.sideHit;
        }
        sending = true;
        lastAction = ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK;
        PacketUtils.send(new ServerboundPlayerActionPacket(lastAction, pos, facing));
        sending = false;
        if (!((ButtonSetting) ModuleManager.setting(bedAura(), "Disable break effects")).isToggled()) {
            mc.level.levelEvent(2001, pos, Block.getId(BlockUtils.getState(pos)));
        }
        swing();
    }

    public static void start(BlockPos pos) {
        if (!PacketUtils.sentSwing) {
            swing();
        }
        Direction facing = Direction.UP;
        float[] r = RotationUtils.toBlock(pos, null);
        MovingObjectPosition hit = PlayerUtils.rayTraceBlocks(range(), r[0], r[1]);
        if (hit != null) {
            facing = hit.sideHit;
        }
        sending = true;
        lastAction = ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK;
        PacketUtils.send(new ServerboundPlayerActionPacket(lastAction, pos, facing));
        sending = false;
        if (!mc.player.getAbilities().instabuild) {
            swing();
        }
    }
}
