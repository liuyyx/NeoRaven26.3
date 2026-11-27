package xyz.daikirai.compat;

import net.minecraft.world.entity.LivingEntity;

public abstract class LivingEvent extends Event {
    public final LivingEntity entity;

    protected LivingEvent(LivingEntity entity) {
        this.entity = entity;
    }

    public static final class LivingUpdateEvent extends LivingEvent {
        public LivingUpdateEvent(LivingEntity entity) {
            super(entity);
        }
    }

    public static final class LivingJumpEvent extends LivingEvent {
        public LivingJumpEvent(LivingEntity entity) {
            super(entity);
        }
    }
}
