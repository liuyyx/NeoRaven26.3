package xyz.daikirai.module.movement;

import xyz.daikirai.compat.LegacyPos;

import net.minecraft.core.Direction;

import xyz.daikirai.util.MoveDirection;
import xyz.daikirai.event.MotionEvent;
import xyz.daikirai.util.MoveUtils;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.client.Hypixel;
import xyz.daikirai.client.Overlay;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.player.NoRotateModule;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import xyz.daikirai.compat.Blocks;
import net.minecraft.core.BlockPos;

public class SpeedModule extends Module {
    public static SpeedModule instance;
    public static SliderSetting mode, multiplier;
    public static ButtonSetting disableInInventory, onlyForward, onlyStrafe, setbackRecovery;

    public enum Mode {
        VANILLA, FLOAT
    }

    public static Mode current = Mode.VANILLA;
    private static boolean waiting;

    public SpeedModule(int key) {
        super("Speed", Category.movement, key);
        instance = this;
    }

    public void link() {
        mode = (SliderSetting) ModuleManager.setting(this, "Speed");
        multiplier = (SliderSetting) ModuleManager.setting(this, "Multiplier");
        disableInInventory = (ButtonSetting) ModuleManager.setting(this, "Disable in inventory");
        onlyForward = (ButtonSetting) ModuleManager.setting(this, "Only forward");
        onlyStrafe = (ButtonSetting) ModuleManager.setting(this, "Only strafe");
        setbackRecovery = (ButtonSetting) ModuleManager.setting(this, "Setback recovery");
    }

    @Override
    public void onEnable() {
        waiting = true;
    }

    @Override
    public void guiUpdate() {
        current = Mode.values()[(int) mode.getInput()];
    }

    private static void boost(MotionEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (!xyz.daikirai.compat.LegacyPackets.onGround(mc.player) || mc.player.isShiftKeyDown() || mc.player.getAbilities().flying) {
            return;
        }
        if (!PlayerUtils.isMoving() || mc.options.keyJump.isDown()) {
            return;
        }
        if (disableInInventory.enabled && Overlay.screenOpen()) {
            return;
        }
        if (setbackRecovery.enabled && NoRotateModule.sinceSetback(3000L)) {
            return;
        }
        double current = MoveUtils.speed();
        if (current == 0.0) {
            return;
        }
        TargetStrafeModule orbit = TargetStrafeModule.activeOrbit();
        MoveDirection dir = orbit == null ? PlayerUtils.direction(e.yaw) : orbit.inputDirection();
        if (onlyForward.enabled && !dir.forward || onlyStrafe.enabled && !dir.diagonal) {
            return;
        }
        double d = 0.153 * multiplier.getInput() + (double) PlayerUtils.speedLevel() * 0.04;
        double speed = Math.max(d, current);
        if (orbit == null) MoveUtils.strafe(speed);
        else MoveUtils.setSpeed(speed, orbit.orbitDirection());
    }

    private static boolean edgeStairs(BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        BlockState st = mc.level.getBlockState(pos);
        if (st.getBlock() instanceof StairBlock) {
            if (st.getValue(StairBlock.HALF) == net.minecraft.world.level.block.state.properties.Half.TOP) {
                return false;
            }
            for (int i = -1; i <= 1; i += 2) {
                if (mc.level.getBlockState(pos.offset(i, 0, 0)).getBlock() == Blocks.air) {
                    return true;
                }
                if (mc.level.getBlockState(pos.offset(0, 0, i)).getBlock() != Blocks.air) continue;
                return true;
            }
        }
        return false;
    }

    @Override
    public void onPreMotion(MotionEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (current == Mode.VANILLA) {
            boost(e);
        } else if (current == Mode.FLOAT) {
            if (xyz.daikirai.module.player.ScaffoldModule.active) {
                waiting = true;
                return;
            }
            BlockPos pos = xyz.daikirai.compat.LegacyPos.of(mc.player.getX(), mc.player.getY() - 0.5, mc.player.getZ());
            Block block = mc.level.getBlockState(pos).getBlock();
            if (edgeStairs(pos) || block instanceof SlabBlock && block.getClass().getSimpleName().contains("Half")) {
                waiting = true;
            } else {
                if (waiting && PlayerUtils.airTicks >= 3L) {
                    waiting = false;
                }
                if (!waiting && xyz.daikirai.compat.LegacyPackets.onGround(mc.player) && e.y % 1.0 == 0.0) {
                    if (Hypixel.onHypixel()) {
                        e.y += 1.0E-13;
                    }
                    boost(e);
                }
            }
        }
    }
}
