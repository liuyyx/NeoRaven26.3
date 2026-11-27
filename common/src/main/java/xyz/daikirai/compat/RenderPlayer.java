package xyz.daikirai.compat;

import net.minecraft.client.player.AbstractClientPlayer;

public class RenderPlayer extends RendererLivingEntity<AbstractClientPlayer> {
    public RenderPlayer() {
        this.mainModel = new ModelPlayer(0.0F, false);
    }

    @Override
    public ModelPlayer getMainModel() {
        return (ModelPlayer) super.getMainModel();
    }
}
