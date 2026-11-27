package xyz.daikirai.compat;

public final class LegacyRegistry {
    private LegacyRegistry() {
    }

    public static String name(Object value) {
        if (value instanceof net.minecraft.world.item.Item item) {
            return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();
        }
        if (value instanceof net.minecraft.world.level.block.Block block) {
            return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).toString();
        }
        if (value instanceof net.minecraft.world.level.block.state.BlockState state) {
            return name(state.getBlock());
        }
        if (value instanceof net.minecraft.world.entity.EntityType<?> type) {
            return net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
        }
        return "null";
    }

    public static String namespaceStripped(Object value) {
        return name(value).replaceFirst("minecraft:", "");
    }
}
