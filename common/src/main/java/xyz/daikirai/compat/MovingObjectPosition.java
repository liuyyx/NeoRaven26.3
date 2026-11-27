package xyz.daikirai.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Mutable 1.8 hit result for modules that inspect or replace a trace result. */
public final class MovingObjectPosition {
    public MovingObjectType typeOfHit = MovingObjectType.MISS;
    public BlockPos blockPos;
    public Direction sideHit;
    public Vec3 hitVec;
    public Entity entityHit;

    public MovingObjectPosition(Vec3 hitVec) {
        this(MovingObjectType.MISS, hitVec, null, null);
    }

    public MovingObjectPosition(Vec3 hitVec, Direction sideHit, BlockPos blockPos) {
        this(MovingObjectType.BLOCK, hitVec, blockPos, sideHit);
    }

    public MovingObjectPosition(Entity entityHit, Vec3 hitVec) {
        this(MovingObjectType.ENTITY, hitVec, null, null);
        this.entityHit = entityHit;
    }

    private MovingObjectPosition(MovingObjectType type, Vec3 hitVec, BlockPos blockPos, Direction sideHit) {
        this.typeOfHit = type;
        this.hitVec = hitVec;
        this.blockPos = blockPos;
        this.sideHit = sideHit;
    }

    public static MovingObjectPosition from(HitResult result) {
        if (result instanceof BlockHitResult block) {
            return new MovingObjectPosition(block.getLocation(), xyz.daikirai.compat.LegacyPackets.direction(block), block.getBlockPos());
        }
        if (result instanceof EntityHitResult entity) {
            return new MovingObjectPosition(entity.getEntity(), entity.getLocation());
        }
        return result == null ? null : new MovingObjectPosition(result.getLocation());
    }

    public HitResult toHitResult() {
        return switch (typeOfHit) {
            case BLOCK -> new BlockHitResult(hitVec, sideHit, blockPos, false);
            case ENTITY -> new EntityHitResult(entityHit, hitVec);
            case MISS -> BlockHitResult.miss(hitVec, sideHit, blockPos);
        };
    }

    public MovingObjectPosition calculateIntercept(Vec3 from, Vec3 to) {
        AxisAlignedBB box = entityHit != null
                ? AxisAlignedBB.from(entityHit.getBoundingBox())
                : new AxisAlignedBB(blockPos == null ? Vec3.ZERO : new Vec3(blockPos.getX(), blockPos.getY(), blockPos.getZ()),
                        hitVec == null ? Vec3.ZERO : hitVec);
        return LegacyHit.intercept(box, from, to);
    }

    public BlockPos getBlockPos() { return blockPos; }
    public BlockPos blockPosition() { return blockPos; }
    public Vec3 getHitVec() { return hitVec; }
    public Entity getEntity() { return entityHit; }

    public enum MovingObjectType {
        MISS,
        BLOCK,
        ENTITY
    }
}
