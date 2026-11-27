package xyz.daikirai.compat;

import net.minecraft.world.entity.Entity;

public interface LayerRenderer<T extends Entity> {
    void doRenderLayer(T entity, float limbSwing, float limbSwingAmount, float partialTicks,
                       float ageInTicks, float netHeadYaw, float headPitch, float scale);
}
