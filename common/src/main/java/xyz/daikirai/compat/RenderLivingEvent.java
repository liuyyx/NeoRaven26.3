package xyz.daikirai.compat;

import net.minecraft.world.entity.LivingEntity;

public abstract class RenderLivingEvent extends Event {
    public final LivingEntity entity;

    protected RenderLivingEvent(LivingEntity entity, boolean cancellable) {
        super(cancellable);
        this.entity = entity;
    }

    public abstract static class Specials<T extends LivingEntity> extends RenderLivingEvent {
        public final double x;
        public final double y;
        public final double z;

        protected Specials(T entity, double x, double y, double z, boolean cancellable) {
            super(entity, cancellable);
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public static final class Pre<T extends LivingEntity> extends Specials<T> {
            public Pre(T entity, double x, double y, double z) {
                super(entity, x, y, z, true);
            }
        }
    }
}
