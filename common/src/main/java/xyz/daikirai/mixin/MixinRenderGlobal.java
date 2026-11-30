package xyz.daikirai.mixin;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.render.SkyboxRenderer;
import xyz.daikirai.render.furiah.module.ambience.FuriahAmbienceModule;

/**
 * Sky material hooks.
 *
 * <p>26.3 builds the sky in {@link SkyRenderer}: the vanilla sky disc reads
 * {@link SkyRenderState#skyColor}, and the whole pass can be replaced by the Skybox module. The
 * old 1.8 renderSky/renderClouds targets no longer exist.</p>
 */
@Mixin(SkyRenderer.class)
public class MixinRenderGlobal {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void clickgui$skybox(GpuBufferSlice fog, SkyRenderState state, CallbackInfo ci) {
        Minecraft mc = NeoRaven.mc;
        if (mc == null || state == null) {
            return;
        }
        float partialTicks = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        if (SkyboxRenderer.render(partialTicks)) {
            ci.cancel();
        }
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void clickgui$ambienceSky(GpuBufferSlice fog, SkyRenderState state, CallbackInfo ci) {
        if (state == null || state.skyColor == null) {
            return;
        }
        Vec3 tinted = FuriahAmbienceModule.tintSky(new Vec3(
                state.skyColor.x(), state.skyColor.y(), state.skyColor.z()));
        state.skyColor = new Vector3f((float) tinted.x, (float) tinted.y, (float) tinted.z);
    }
}
