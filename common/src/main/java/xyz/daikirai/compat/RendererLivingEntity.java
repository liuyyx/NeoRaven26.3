package xyz.daikirai.compat;

import net.minecraft.world.entity.LivingEntity;

public class RendererLivingEntity<T extends LivingEntity> extends Render<T> {
    protected ModelBase mainModel;

    public ModelBase getMainModel() {
        return mainModel;
    }

    protected void preRenderCallback(T entity, float partialTicks) {
    }

    protected boolean bindEntityTexture(T entity) {
        return false;
    }
}
