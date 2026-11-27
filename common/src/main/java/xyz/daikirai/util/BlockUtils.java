package xyz.daikirai.util;

import xyz.daikirai.compat.LegacyWorld;
import xyz.daikirai.compat.LegacyRegistry;
import xyz.daikirai.compat.LegacyPotions;
import xyz.daikirai.compat.LegacyPos;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import xyz.daikirai.compat.Material;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.entity.player.Player;
import xyz.daikirai.compat.Blocks;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import xyz.daikirai.compat.Potion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import xyz.daikirai.compat.MathHelper;
import xyz.daikirai.compat.MovingObjectPosition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Vec3i;

import java.util.List;
import java.util.Set;

public final class BlockUtils {
    private static final Minecraft mc = Minecraft.getInstance();

    private BlockUtils() {
    }

    public static float breakSpeed(Block block, ItemStack stack, boolean ignoreSlowdowns) {
        if (block == null) {
            return 0.0f;
        }
        float hardness = block.defaultBlockState().getDestroySpeed(mc.level, mc.player.blockPosition());
        if (hardness < 0.0f) {
            return 0.0f;
        }
        boolean harvest = true || stack != null && stack.isCorrectToolForDrops(block.defaultBlockState());
        if (harvest) {
            return digSpeed(stack, block, ignoreSlowdowns) / hardness / 30.0f;
        }
        return digSpeed(stack, block, ignoreSlowdowns) / hardness / 100.0f;
    }

    public static float digSpeed(ItemStack stack, Block block, boolean ignoreSlowdowns) {
        int n;
        float f = stack == null ? 1.0f : stack.getDestroySpeed(block.defaultBlockState());
        if (f > 1.0f && (n = xyz.daikirai.compat.LegacyEnchants.efficiency(stack)) > 0) {
            f += (float) (n * n + 1);
        }
        if (xyz.daikirai.compat.LegacyPotions.has(mc.player, Potion.digSpeed)) {
            f *= 1.0f + (float) (xyz.daikirai.compat.LegacyPotions.get(mc.player, Potion.digSpeed).getAmplifier() + 1) * 0.2f;
        }
        if (!ignoreSlowdowns) {
            if (xyz.daikirai.compat.LegacyPotions.has(mc.player, Potion.digSlowdown)) {
                float f3;
                switch (xyz.daikirai.compat.LegacyPotions.get(mc.player, Potion.digSlowdown).getAmplifier()) {
                    case 0:
                        f3 = 0.3f;
                        break;
                    case 1:
                        f3 = 0.09f;
                        break;
                    case 2:
                        f3 = 0.0027f;
                        break;
                    default:
                        f3 = 8.1E-4f;
                }
                f *= f3;
            }
            if (xyz.daikirai.compat.LegacyMaterials.isInside(mc.player, Material.water) && !false) {
                f /= 5.0f;
            }
            if (!xyz.daikirai.compat.LegacyPackets.onGround(mc.player)) {
                f /= 5.0f;
            }
        }
        return f;
    }

    public static net.minecraft.core.BlockPos offset(int n, net.minecraft.core.BlockPos pos) {
        if (n == 0) {
            return pos.above();
        }
        if (n == 1) {
            return pos.below();
        }
        if (n == 2) {
            return pos.north();
        }
        if (n == 3) {
            return pos.south();
        }
        if (n == 4) {
            return pos.east();
        }
        return pos.west();
    }

    public static boolean exposed(net.minecraft.core.BlockPos pos) {
        boolean bed = pos != null && mc.level.getBlockState(pos).getBlock() == xyz.daikirai.compat.Blocks.bed;
        for (int i = 0; i < 6; ++i) {
            Block b = mc.level.getBlockState(offset(i, pos)).getBlock();
            if (b == xyz.daikirai.compat.Blocks.air || b instanceof net.minecraft.world.level.block.LiquidBlock || b == xyz.daikirai.compat.Blocks.fire
                    || b == xyz.daikirai.compat.Blocks.ladder || b == xyz.daikirai.compat.Blocks.iron_bars || b == xyz.daikirai.compat.Blocks.ender_chest
                    || b == xyz.daikirai.compat.Blocks.enchanting_table || b == xyz.daikirai.compat.Blocks.skull || b == xyz.daikirai.compat.Blocks.anvil
                    || b == xyz.daikirai.compat.Blocks.tripwire || b == xyz.daikirai.compat.Blocks.vine || b == xyz.daikirai.compat.Blocks.flower_pot
                    || b instanceof net.minecraft.world.level.block.ChestBlock || b instanceof net.minecraft.world.level.block.DoorBlock || b instanceof net.minecraft.world.level.block.TrapDoorBlock
                    || b instanceof net.minecraft.world.level.block.FenceBlock || b instanceof net.minecraft.world.level.block.FenceGateBlock || b instanceof net.minecraft.world.level.block.WallBlock
                    || b instanceof net.minecraft.world.level.block.StairBlock) {
                return true;
            }
            if (i != 1 && b instanceof net.minecraft.world.level.block.SlabBlock) {
                return true;
            }
            if (i < 2 || (bed || b != xyz.daikirai.compat.Blocks.bed) && b != xyz.daikirai.compat.Blocks.end_portal_frame) continue;
            return true;
        }
        return false;
    }

    public static ItemStack itemOf(net.minecraft.world.level.block.state.BlockState state) {
        Block block = state.getBlock();
        if (block == xyz.daikirai.compat.Blocks.air) {
            return null;
        }
        net.minecraft.world.item.Item item = block.asItem();
        if (item == null) {
            return null;
        }
        int n = 0;
        return new ItemStack(item, 1);
    }
    private static final BlockPos.MutableBlockPos scratch = new BlockPos.MutableBlockPos();

    public static BlockState getState(BlockPos pos) {
        return mc.level.getBlockState(pos);
    }

    public static Block getBlock(BlockPos pos) {
        return getState(pos).getBlock();
    }

    public static BlockPos pos(double x, double y, double z) {
        return xyz.daikirai.compat.LegacyPos.of(x, y, z);
    }

    public static Block getBlock(double x, double y, double z) {
        return getBlock(pos(x, y, z));
    }

    public static boolean is(BlockPos pos, Block block) {
        return pos != null && getBlock(pos) == block;
    }

    public static boolean opensOnClick(BlockPos pos) {
        return !mc.player.isShiftKeyDown() && isContainer(getBlock(pos));
    }

    public static BlockPos center(BlockPos pos) {
        return pos;
    }

    public static BlockPos fastestAround(BlockPos[] positions, double range) {
        BlockPos best = null;
        float f = -1.0f;
        for (BlockPos p : positions) {
            for (int i = 0; i < 6; ++i) {
                if (i == 1) continue;
                BlockPos side = offset(i, p);
                Block block = getBlock(side);
                if (block == Blocks.bed || !PlayerUtils.canReach(side, range)) continue;
                int n = ItemUtils.bestToolSlot(block);
                float f2 = breakSpeed(block, mc.player.getInventory().getItem(n == -1 ? PlayerUtils.currentSlot() : n), true);
                if (f2 > f) {
                    f = f2;
                    best = side;
                    continue;
                }
                if (f2 != f) continue;
                best = PlayerUtils.closer(best, side);
            }
        }
        return best;
    }

    public static BlockPos below(double d) {
        return xyz.daikirai.compat.LegacyPos.of(mc.player.getX(), mc.player.getY() - d, mc.player.getZ());
    }

    public static boolean isReplaceable(BlockPos pos) {
        Block block = getBlock(pos);
        return block == Blocks.air || block == Blocks.fire || block instanceof LiquidBlock || xyz.daikirai.compat.Material.from(block).isReplaceable();
    }

    public static Block singleSlab(Block block) {
        if (block == Blocks.double_stone_slab) {
            return Blocks.stone_slab;
        }
        if (block == Blocks.double_stone_slab2) {
            return Blocks.stone_slab2;
        }
        return Blocks.wooden_slab;
    }

    public static boolean isSolid(int x, int y, int z) {
        return xyz.daikirai.compat.Material.from(getState(xyz.daikirai.compat.LegacyPos.of(x, y, z)).getBlock()).isSolid();
    }

    public static boolean isVisible(BlockPos pos) {
        Vec3 eyes = new Vec3(mc.player.getX(), mc.player.getY() + (double) xyz.daikirai.compat.LegacyEntity.eyeHeight(mc.player), mc.player.getZ());
        for (double d = 0.0; d <= 0.5; d += 0.5) {
            double y = (double) pos.getY() + d;
            if (sees(pos, eyes, new Vec3((double) (pos.getX() + 1), y, (double) pos.getZ() + 0.5))) {
                return true;
            }
            if (sees(pos, eyes, new Vec3((double) pos.getX(), y, (double) pos.getZ() + 0.5))) {
                return true;
            }
            if (sees(pos, eyes, new Vec3((double) pos.getX() + 0.5, y, (double) (pos.getZ() + 1)))) {
                return true;
            }
            if (sees(pos, eyes, new Vec3((double) pos.getX() + 0.5, y, (double) pos.getZ()))) {
                return true;
            }
        }
        return false;
    }

    public static boolean sees(BlockPos pos, Vec3 from, Vec3 to) {
        MovingObjectPosition hit = xyz.daikirai.compat.LegacyWorld.rayTraceBlocks(mc.level, from, to, false, false, false);
        if (hit == null) {
            return true;
        }
        BlockPos p;
        return hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK && (p = hit.getBlockPos()).getX() == pos.getX() && p.getY() == pos.getY() && p.getZ() == pos.getZ();
    }

    public static boolean isPlaceable(Block block) {
        return block == Blocks.glass || xyz.daikirai.compat.LegacyBlock.isSolid(block) && block != Blocks.gravel && block != Blocks.sand && block != Blocks.soul_sand && block != Blocks.tnt && block != Blocks.crafting_table && block != Blocks.furnace && block != Blocks.dispenser && block != Blocks.dropper && block != Blocks.noteblock && block != Blocks.command_block;
    }

    public static boolean isBlockItem(ItemStack itemStack) {
        return itemStack != null && itemStack.getItem() instanceof BlockItem;
    }

    public static boolean isContainer(Block block) {
        return block instanceof BaseEntityBlock || block == Blocks.crafting_table || block == Blocks.anvil;
    }

    public static boolean isInteractable(Block block) {
        if (isContainer(block) || block == Blocks.bed || block == Blocks.lever) {
            return true;
        }
        if (block instanceof TrapDoorBlock || block instanceof FenceBlock || block instanceof FenceGateBlock) {
            return true;
        }
        if (!(block instanceof DoorBlock)) {
            return false;
        }
        return block != Blocks.iron_door;
    }

    public static Block blockOf(ItemStack itemStack) {
        return isBlockItem(itemStack) ? ((BlockItem) itemStack.getItem()).getBlock() : null;
    }

    public static DyeColor color(BlockState state) {
        return DyeColor.WHITE;
    }

    public static boolean nextToBed(BlockPos pos) {
        for (int i = 0; i < 6; ++i) {
            if (!is(offset(i, pos), Blocks.bed)) continue;
            return true;
        }
        return false;
    }

    public static boolean isOpenStair(BlockPos pos) {
        BlockState state = getState(pos);
        if (state.getBlock() instanceof StairBlock) {
            if (state.getValue(StairBlock.HALF) == net.minecraft.world.level.block.state.properties.Half.TOP) {
                return false;
            }
            for (int i = -1; i <= 1; i += 2) {
                if (getBlock(pos.offset(i, 0, 0)) == Blocks.air) {
                    return true;
                }
                if (getBlock(pos.offset(0, 0, i)) != Blocks.air) continue;
                return true;
            }
        }
        return false;
    }

    public static BlockPos placedPos(MovingObjectPosition hit) {
        return hit.getBlockPos().relative(hit.sideHit);
    }

    public static BlockState placedState(MovingObjectPosition hit) {
        return getState(placedPos(hit));
    }

    public static boolean canPlace(MovingObjectPosition hit, ItemStack itemStack) {
        return true;
    }

    public static BlockPos otherBedHalf(BlockPos pos) {
        BlockState state = getState(pos);
        Direction facing = state.getValue(BedBlock.FACING);
        if (state.getValue(BedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.HEAD) {
            facing = facing.getOpposite();
        }
        return pos.relative(facing);
    }

    public static float breakTicks(Block block, ItemStack itemStack, boolean ignoreSlowdowns) {
        float f = breakSpeed(block, itemStack, ignoreSlowdowns);
        if (f <= 0.0f) {
            return 0.0f;
        }
        return 1.0f / f;
    }

    public static boolean isPassable(BlockPos pos) {
        if (isReplaceable(pos)) {
            return true;
        }
        Block block = getBlock(pos);
        if (!xyz.daikirai.compat.LegacyBlock.isSolid(block)) {
            return block instanceof SlabBlock || block == Blocks.snow_layer;
        }
        return false;
    }

    public static boolean blocksNearby(int n) {
        for (int i = -n; i <= n; ++i) {
            for (int j = -n; j <= n; ++j) {
                for (int k = -n; k <= n; ++k) {
                    BlockPos pos = xyz.daikirai.compat.LegacyPos.of(mc.player.getX() + (double) i, mc.player.getY() + (double) j, mc.player.getZ() + (double) k);
                    if (getBlock(pos) instanceof AirBlock) continue;
                    return true;
                }
            }
        }
        return false;
    }

    public static String name(Block block) {
        return block == null ? "null" : xyz.daikirai.compat.LegacyRegistry.name(block).replaceFirst("minecraft:", "");
    }

    public static boolean samePos(BlockPos a, BlockPos b) {
        return a == b || a.getX() == b.getX() && a.getY() == b.getY() && a.getZ() == b.getZ();
    }

    public static int horizontalDistance(BlockPos a, BlockPos b) {
        return Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getZ() - b.getZ()));
    }

    public static boolean bedAdjacent(BlockPos pos) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        return getBlock(scratch.set(x + 1, y, z)) == Blocks.bed || getBlock(scratch.set(x - 1, y, z)) == Blocks.bed || getBlock(scratch.set(x, y, z + 1)) == Blocks.bed || getBlock(scratch.set(x, y, z - 1)) == Blocks.bed || getBlock(scratch.set(x, y - 1, z)) == Blocks.bed;
    }

    public static boolean hasSupport(BlockPos pos) {
        for (Direction facing : Direction.values()) {
            if (!isSupport(getBlock(pos.relative(facing.getOpposite())))) continue;
            return true;
        }
        return false;
    }

    public static void touching(List<BlockPos> out, Set<BlockPos> solids, Set<BlockPos> candidates, BlockPos center) {
        block0:
        for (BlockPos p : candidates) {
            if (horizontalDistance(p, center) > 3) continue;
            for (Direction facing : Direction.values()) {
                if (!solids.contains(p.relative(facing))) continue;
                out.add(p);
                continue block0;
            }
        }
    }

    public static void scan(Set<BlockPos> solids, Set<BlockPos> open, Set<BlockPos> exclude, BlockPos center, int r, int minY, int maxY) {
        int x = center.getX();
        int y = center.getY();
        int z = center.getZ();
        for (int i = -r; i <= r; ++i) {
            int ai = Math.abs(i);
            for (int j = -r; j <= r; ++j) {
                if (Math.max(ai, Math.abs(j)) > r) continue;
                for (int k = minY - 1; k <= maxY + 1; ++k) {
                    BlockPos p;
                    scratch.set(x + i, y + k, z + j);
                    if (isPlayerBlock(scratch)) continue;
                    if (isSupport(getBlock(scratch))) {
                        solids.add(xyz.daikirai.compat.LegacyPos.of((Vec3i) scratch));
                        continue;
                    }
                    if (k < minY || k > maxY || !isPassable(scratch) || exclude.contains(p = xyz.daikirai.compat.LegacyPos.of((Vec3i) scratch))) continue;
                    open.add(p);
                }
            }
        }
    }

    public static boolean isSupport(Block block) {
        if (block == null || block == Blocks.air) {
            return false;
        }
        if (block instanceof LiquidBlock) {
            return false;
        }
        if (xyz.daikirai.compat.Material.from(block).isReplaceable()) {
            return false;
        }
        return !isInteractable(block);
    }

    public static BlockPos playerPos() {
        return xyz.daikirai.compat.LegacyPos.of(MathHelper.floor_double(mc.player.getX()), MathHelper.floor_double(mc.player.getY()), MathHelper.floor_double(mc.player.getZ()));
    }

    public static boolean isPlayerBlock(BlockPos pos) {
        BlockPos p = playerPos();
        return pos.equals(p) || pos.equals(p.above());
    }

    public static int nearestDistance(BlockPos pos, Set<BlockPos> set) {
        int n = Integer.MAX_VALUE;
        for (BlockPos p : set) {
            int dx = Math.abs(pos.getX() - p.getX());
            int dz = Math.abs(pos.getZ() - p.getZ());
            int dy = Math.abs(pos.getY() - p.getY());
            int d = Math.max(dx, dz) + dy * 2;
            if (d >= n) continue;
            n = d;
        }
        return n == Integer.MAX_VALUE ? 0 : n;
    }

    public static Vec3 hitVec(BlockPos pos, net.minecraft.core.Direction facing) {
        double lo = 0.1, hi = 0.9, ylo = 0.05, yhi = 0.95, top = 1.0;
        double x = (double) pos.getX() + MathUtils.randomBetween(lo, hi);
        double y = (double) pos.getY() + MathUtils.randomBetween(ylo, yhi);
        double z = (double) pos.getZ() + MathUtils.randomBetween(lo, hi);
        BlockState state = getState(pos);
        Block block = state.getBlock();
        if (!xyz.daikirai.compat.LegacyBlock.isSolid(block) && block instanceof net.minecraft.world.level.block.SlabBlock) {
            if (state.getValue(SlabBlock.TYPE) == net.minecraft.world.level.block.state.properties.SlabType.TOP) {
                ylo = 0.505;
            } else if (facing == net.minecraft.core.Direction.UP) {
                top = 0.5;
            } else {
                yhi = 0.495;
            }
            y = (double) pos.getY() + MathUtils.randomBetween(ylo, yhi);
        }
        switch (facing) {
            case EAST: x = pos.getX() + 1; break;
            case WEST: x = pos.getX(); break;
            case NORTH: z = pos.getZ(); break;
            case SOUTH: z = pos.getZ() + 1; break;
            case UP: y = (double) pos.getY() + top; break;
            case DOWN: y = pos.getY(); break;
        }
        return new Vec3(x, y, z);
    }
}
