package xyz.daikirai.compat;

import net.minecraft.world.entity.Entity;

public class Render<T extends Entity> {
    public void doRender(T entity, double x, double y, double z, float yaw, float partialTicks) {
    }

    public void doRenderLayer(T entity, float limbSwing, float limbSwingAmount, float partialTicks,
                              float ageInTicks, float netHeadYaw, float headPitch, float scale) {
    }
}
