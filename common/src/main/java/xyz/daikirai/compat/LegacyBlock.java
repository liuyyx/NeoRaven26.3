package xyz.daikirai.compat;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class LegacyBlock {
    private LegacyBlock() {
    }

    /** 1.8 metadata is not representable; state-based callers should read properties directly. */
    public static int meta(BlockState state) {
        return 0;
    }

    public static <T extends Comparable<T>> BlockState setValue(BlockState state,
                                                               net.minecraft.world.level.block.state.properties.Property<T> property,
                                                               Comparable<?> value) {
        return state.setValue(property, property.getValueClass().cast(value));
    }

    public static boolean isSolid(Block block) {
        return block != null && block.defaultBlockState().isSolid();
    }

    public static boolean isFullBlock(Object value) {
        if (value instanceof BlockState state) return state.isSolid();
        if (value instanceof Block block) return block.defaultBlockState().isSolid();
        return false;
    }
}
