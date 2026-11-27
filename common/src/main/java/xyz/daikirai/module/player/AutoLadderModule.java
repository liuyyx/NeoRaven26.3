package xyz.daikirai.module.player;

import xyz.daikirai.compat.LegacyWorld;
import xyz.daikirai.compat.LegacyPlayer;
import xyz.daikirai.compat.LegacyPackets;
import xyz.daikirai.compat.LegacyPotions;

import xyz.daikirai.util.BlockUtils;
import xyz.daikirai.util.ItemUtils;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.util.RotationUtils;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import xyz.daikirai.compat.Blocks;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import xyz.daikirai.compat.Potion;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import xyz.daikirai.compat.MovingObjectPosition;

public class AutoLadderModule extends Module {
    public static AutoLadderModule instance;
    public static SliderSetting minimumFallDistance;
    public static ButtonSetting onlyWhileHoldingLadder;
    private static int previousSlot = -1;
    public static BlockPos target;
    private static Direction direction;
    private static Direction face;
    private static boolean ladderNext;
    private static long placedAt;

    public AutoLadderModule(int key) {
        super("AutoLadder", Category.player, key);
        instance = this;
    }

    public void link() {
        minimumFallDistance = (SliderSetting) ModuleManager.setting(this, "Minimum fall distance");
        onlyWhileHoldingLadder = (ButtonSetting) ModuleManager.setting(this, "Only while holding ladder");
    }

    @Override
    public void onPreUpdate() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused() || mc.player.getAbilities().flying || mc.player.getAbilities().instabuild || AutoBlockinModule.active
                || ScaffoldModule.active) {
            reset();
            return;
        }
        if (xyz.daikirai.compat.LegacyPackets.onGround(mc.player) || mc.player.onClimbable() || (double) mc.player.fallDistance < 1.5) {
            reset();
            return;
        }
        long now = System.currentTimeMillis();
        if (Math.abs(now - placedAt) < 1000L) {
            reset();
            return;
        }
        int most = 0;
        int blockSlot = -1;
        int ladderSlot = -1;
        for (int i = 0; i < 9; ++i) {
            ItemStack s = mc.player.getInventory().getItem(i);
            if (ItemUtils.isScaffoldBlock(s)) {
                int n = s.getCount();
                if (n <= most) continue;
                blockSlot = i;
                most = n;
                continue;
            }
            if (s == null || !(s.getItem() instanceof BlockItem) || ((BlockItem) s.getItem()).getBlock() != Blocks.ladder) continue;
            ladderSlot = i;
        }
        if (blockSlot == -1 || ladderSlot == -1) {
            reset();
            return;
        }
        if (onlyWhileHoldingLadder.enabled && target == null && mc.player.getInventory().getSelectedSlot() != ladderSlot) {
            reset();
            return;
        }
        MovingObjectPosition mop = PlayerUtils.rayTraceBlocks(7.0, mc.player.getYRot(), mc.player.isSprinting() ? 80.0f : 90.0f);
        if (mop == null || mop.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK || mop.sideHit != Direction.UP) {
            reset();
            return;
        }
        int slot;
        if (ladderNext) {
            ladderNext = false;
            slot = ladderSlot;
            target = target.above();
            face = direction.getOpposite();
            if (!BlockUtils.isReplaceable(target.relative(face))) {
                reset();
                return;
            }
        } else {
            previousSlot = mc.player.getInventory().getSelectedSlot();
            slot = blockSlot;
            BlockPos ground = mop.getBlockPos();
            if (!BlockUtils.isReplaceable(ground.above())) {
                reset();
                return;
            }
            Direction facing = xyz.daikirai.compat.LegacyPackets.direction(mc.player);
            Direction[] order = new Direction[]{facing.getClockWise(), facing.getCounterClockWise(), facing, facing.getOpposite()};
            for (Direction f : order) {
                BlockPos wall = ground.relative(f).above();
                if (BlockUtils.isReplaceable(wall) || !xyz.daikirai.compat.LegacyWorld.isFullBlock(mc.level.getBlockState(wall))) continue;
                slot = ladderSlot;
                target = wall;
                direction = f;
                face = direction.getOpposite();
                break;
            }
            if (target == null) {
                double x = mc.player.getX();
                double z = mc.player.getZ();
                double m = 0.415;
                double m1 = m + 1.0;
                for (Direction f : order) {
                    BlockPos beside = ground.relative(f);
                    BlockPos above = beside.above();
                    if (x > (double) above.getX() - m && x < (double) above.getX() + m1 && z > (double) above.getZ() - m && z < (double) above.getZ() + m1) continue;
                    if (BlockUtils.isReplaceable(beside) || !BlockUtils.isReplaceable(above)) continue;
                    target = beside;
                    direction = f;
                    face = Direction.UP;
                    break;
                }
            }
        }
        if (target == null) {
            reset();
            return;
        }
        if ((double) mc.player.fallDistance < minFall()) {
            return;
        }
        mop = xyz.daikirai.compat.LegacyPlayer.reach(PlayerUtils.rayTraceBlocks(mc.player), mc.player.getYRot(), 90.0f);
        if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            mc.player.getInventory().setSelectedSlot(slot);
            place(new MovingObjectPosition(BlockUtils.hitVec(target, face), face, target));
            if (slot == blockSlot) {
                ladderNext = true;
            } else {
                placedAt = now;
            }
        }
    }

    @Override
    public void onDisable() {
        reset();
    }

    public static void reset() {
        if (previousSlot != -1) {
            Minecraft.getInstance().player.getInventory().setSelectedSlot(previousSlot);
            previousSlot = -1;
        }
        ladderNext = false;
        target = null;
        direction = null;
        face = null;
        placedAt = 0L;
    }

    private static double minFall() {
        MobEffectInstance e = xyz.daikirai.compat.LegacyPotions.get(Minecraft.getInstance().player, Potion.jump);
        return minimumFallDistance.getInput() - 1.5 + (double) (e == null ? 0 : e.getAmplifier() + 1);
    }

    @Override
    public float[] getRotations(float lastYaw, float lastPitch) {
        if (target != null) {
            return RotationUtils.toBlockFixed(target, face, lastYaw, lastPitch);
        }
        return null;
    }

    private static void place(MovingObjectPosition m) {
        Minecraft mc = Minecraft.getInstance();
        if (xyz.daikirai.compat.LegacyPlayer.rightClick(mc.gameMode, mc.player, mc.level, mc.player.getMainHandItem(), m.getBlockPos(), m.sideHit, m.hitVec)) {
            PlayerUtils.swing(false, true);
        }
    }
}
