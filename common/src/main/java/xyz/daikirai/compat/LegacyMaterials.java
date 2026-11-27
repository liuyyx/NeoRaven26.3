package xyz.daikirai.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;

public final class LegacyMaterials {
    private LegacyMaterials() {
    }

    public static boolean isInside(Entity entity, Material material) {
        if (entity == null || entity.level() == null) return false;
        return Material.from(entity.level().getBlockState(BlockPos.containing(entity.getEyePosition()))) == material;
    }
}
