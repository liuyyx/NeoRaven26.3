package xyz.daikirai.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Predicate;

public final class LegacyWorld {
    private LegacyWorld() {
    }

    /** 1.8 rayTraceBlocks parameter set. */
    public static MovingObjectPosition rayTraceBlocks(Level level, Vec3 from, Vec3 to,
                                           boolean stopOnLiquid, boolean ignoreBlockWithoutBoundingBox,
                                           boolean returnLastUncollidableBlock) {
        if (level == null || from == null || to == null) return null;
        ClipContext.Fluid fluid = stopOnLiquid ? ClipContext.Fluid.ANY : ClipContext.Fluid.NONE;
        ClipContext.Block block = ignoreBlockWithoutBoundingBox ? ClipContext.Block.COLLIDER : ClipContext.Block.OUTLINE;
        HitResult result = level.clip(new net.minecraft.world.level.ClipContext(from, to, block, fluid, net.minecraft.world.phys.shapes.CollisionContext.empty()));
        return result != null && result.getType() != HitResult.Type.MISS ? MovingObjectPosition.from(result) : null;
    }

    public static java.util.List<AxisAlignedBB> getCollidingBoundingBoxes(Level level, net.minecraft.world.entity.Entity entity, Object box) {
        if (level == null || box == null) return java.util.List.of();
        AABB aabb = box instanceof AxisAlignedBB legacy ? legacy.toAABB() : (AABB) box;
        java.util.List<AxisAlignedBB> result = new java.util.ArrayList<>();
        for (net.minecraft.world.phys.shapes.VoxelShape shape : level.getEntityCollisions(entity, aabb)) {
            for (AABB collision : shape.toAabbs()) result.add(AxisAlignedBB.from(collision));
        }
        return result;
    }

    public static java.util.List<net.minecraft.world.entity.Entity> getEntitiesWithinAABBExcludingEntity(
            Level level, net.minecraft.world.entity.Entity except, Object box) {
        if (level == null || box == null) return java.util.List.of();
        AABB aabb = box instanceof AxisAlignedBB legacy ? legacy.toAABB() : (AABB) box;
        return level.getEntities(except, aabb);
    }

    public static boolean isAir(Level level, BlockPos pos) {
        return level == null || level.getBlockState(pos).isAir();
    }

    public static int dimensionId(Level level) {
        if (level == null) return 0;
        String path = level.dimension().identifier().getPath();
        if (path.equals("the_nether")) return -1;
        if (path.equals("the_end")) return 1;
        return 0;
    }

    public static String dimensionName(Level level) {
        return level == null ? "" : level.dimension().identifier().toString();
    }

    public static boolean isFullBlock(BlockState state) {
        return state != null && state.isSolid();
    }

    public static <T extends net.minecraft.world.entity.Entity> List<T> entities(Level level, Class<T> type, AABB box,
                                                                                 Predicate<? super T> predicate) {
        return level.getEntitiesOfClass(type, box, predicate);
    }
}
