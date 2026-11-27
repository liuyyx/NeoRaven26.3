package xyz.daikirai.compat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;

public abstract class EntityViewRenderEvent extends Event {
    public final Entity entity;
    public final float partialTicks;

    protected EntityViewRenderEvent(Entity entity, float partialTicks) {
        this.entity = entity;
        this.partialTicks = partialTicks;
    }

    public static final class FogColors extends EntityViewRenderEvent {
        public final FogType medium;
        public float red;
        public float green;
        public float blue;

        public FogColors(Entity entity, FogType medium, float red, float green, float blue, float partialTicks) {
            super(entity, partialTicks);
            this.medium = medium;
            this.red = red;
            this.green = green;
            this.blue = blue;
        }
    }

    public static final class RenderFogEvent extends EntityViewRenderEvent {
        public final int fogMode;
        public final float farPlaneDistance;
        public float start;
        public float end;

        public RenderFogEvent(Entity entity, int fogMode, float farPlaneDistance, float partialTicks,
                              float start, float end) {
            super(entity, partialTicks);
            this.fogMode = fogMode;
            this.farPlaneDistance = farPlaneDistance;
            this.start = start;
            this.end = end;
        }
    }
}
