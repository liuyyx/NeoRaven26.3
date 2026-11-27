package xyz.daikirai.compat;

import net.minecraft.world.level.Level;

public abstract class WorldEvent extends Event {
    public final Level world;

    protected WorldEvent(Level world) {
        this.world = world;
    }

    public static final class Unload extends WorldEvent {
        public Unload(Level world) {
            super(world);
        }
    }
}
