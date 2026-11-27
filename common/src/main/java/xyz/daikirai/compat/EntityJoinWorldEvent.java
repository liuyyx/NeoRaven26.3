package xyz.daikirai.compat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public final class EntityJoinWorldEvent extends Event {
    public final Entity entity;
    public final Level level;
    public final Level world;

    public EntityJoinWorldEvent(Entity entity, Level level) {
        super(true);
        this.entity = entity;
        this.level = level;
        this.world = level;
    }
}
