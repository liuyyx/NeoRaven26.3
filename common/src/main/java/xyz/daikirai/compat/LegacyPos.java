package xyz.daikirai.compat;

import net.minecraft.core.BlockPos;

public final class LegacyPos {
    private LegacyPos() {
    }

    public static BlockPos of(double x, double y, double z) {
        return BlockPos.containing(x, y, z);
    }

    public static BlockPos of(Object value) {
        if (value instanceof BlockPos pos) return new BlockPos(pos.getX(), pos.getY(), pos.getZ());
        if (value instanceof net.minecraft.world.phys.Vec3 vec) return BlockPos.containing(vec);
        if (value instanceof net.minecraft.core.Vec3i vec) return new BlockPos(vec.getX(), vec.getY(), vec.getZ());
        if (value instanceof net.minecraft.world.entity.Entity entity) return entity.blockPosition();
        return BlockPos.ZERO;
    }
}
