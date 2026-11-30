package xyz.daikirai.mixin;

import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.renderer.CloudRenderer;
import net.minecraft.client.renderer.oit.OitRenderPassProvider;
import net.minecraft.client.renderer.oit.OitStage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.render.SkyboxRenderer;

/** The custom sky already draws its own cloud field; do not composite vanilla clouds over it. */
@Mixin(CloudRenderer.class)
abstract class MixinCloudRenderer {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void neoraven$hideClouds(CloudStatus status, RenderPass pass, CallbackInfo ci) {
        if (SkyboxRenderer.active()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderOit", at = @At("HEAD"), cancellable = true)
    private void neoraven$hideOitClouds(CloudStatus status, OitStage stage, GpuTextureView view,
                                        OitRenderPassProvider.Parameters parameters, CallbackInfo ci) {
        if (SkyboxRenderer.active()) {
            ci.cancel();
        }
    }
}
