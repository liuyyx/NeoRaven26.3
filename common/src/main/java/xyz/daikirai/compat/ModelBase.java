package xyz.daikirai.compat;

import net.minecraft.world.entity.Entity;

/** Placeholder for the removed fixed-function entity model hierarchy. */
public class ModelBase {
    public float swingProgress;
    public boolean isRiding;
    public boolean isChild;

    public void render(Entity entity, float limbSwing, float limbSwingAmount, float age,
                       float headYaw, float pitch, float scale) {
    }
}
