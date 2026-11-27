package xyz.daikirai.compat;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

/** 1.8 block material categories, used by older module collision and effects code. */
public enum Material {
    air(false, false),
    grass(true, false),
    ground(true, false),
    wood(true, false),
    rock(true, false),
    iron(true, false),
    anvil(true, false),
    water(false, true),
    lava(false, true),
    leaves(true, false),
    plants(false, false),
    vine(false, false),
    sponge(true, false),
    cloth(true, false),
    fire(false, false),
    sand(true, false),
    circuits(false, false),
    carpet(true, false),
    glass(true, false),
    tnt(true, false),
    coral(false, false),
    ice(true, false),
    packed_ice(true, false),
    snow(true, false),
    crafted_snow(true, false),
    cactus(true, false),
    clay(true, false),
    gourd(true, false),
    dragon_egg(true, false),
    portal(false, false),
    cake(true, false),
    web(false, false),
    piston(true, false),
    barrier(false, false);

    private final boolean solid;
    private final boolean liquid;

    Material(boolean solid, boolean liquid) {
        this.solid = solid;
        this.liquid = liquid;
    }

    public boolean isSolid() {
        return solid;
    }

    public boolean isLiquid() {
        return liquid;
    }

    public boolean blocksMovement() { return solid; }

    public boolean isToolNotRequired() { return true; }

    public boolean isReplaceable() {
        return !solid || liquid || this == fire;
    }

    public MapColor getMaterialMapColor() {
        return MapColor.NONE;
    }

    public static Material from(BlockState state) {
        if (state == null) return air;
        var fluid = state.getFluidState();
        if (!fluid.isEmpty()) {
            return fluid.getType() == net.minecraft.world.level.material.Fluids.LAVA ? lava : water;
        }
        String path = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        if (path.contains("water")) return water;
        if (path.contains("lava")) return lava;
        if (path.contains("leaves")) return leaves;
        if (path.contains("vine")) return vine;
        if (path.contains("glass")) return glass;
        if (path.contains("snow")) return snow;
        if (path.contains("ice")) return ice;
        if (path.contains("fire")) return fire;
        if (path.contains("cactus")) return cactus;
        if (path.contains("web")) return web;
        if (path.contains("piston")) return piston;
        if (path.contains("flower") || path.contains("sapling") || path.contains("grass")
                || path.contains("fern") || path.contains("bush")) return plants;
        if (state.isAir()) return air;
        if (state.liquid()) return water;
        if (state.getBlock() instanceof net.minecraft.world.level.block.BaseEntityBlock) return wood;
        if (!state.canOcclude()) return plants;
        return rock;
    }

    public static Material from(net.minecraft.world.level.block.Block block) {
        return block == null ? air : from(block.defaultBlockState());
    }
}
