package xyz.daikirai.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.render.SkyboxRenderer;
import xyz.daikirai.render.furiah.module.ambience.FuriahAmbienceModule;

/**
 * Hooks the head of {@code LevelRenderer.renderSky} so the Skybox module can replace the vanilla
 * sky before it is built. Onyx patched the same entry point ({@code Util6.isEnabled43()} returning
 * {@code true} makes {@code renderSky} return immediately).
 *
 * <p>At this point the projection is a perspective matrix with the world FOV and the modelview
 * holds the camera transform, which is exactly what the dome needs; the renderer strips the
 * translation so the dome is centred on the camera instead of the world origin.</p>
 */
@Mixin(LevelRenderer.class)
public class MixinRenderGlobal {

    @Redirect(method = "renderSky(FI)V", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/multiplayer/ClientLevel;getSkyColor(Lnet/minecraft/entity/Entity;F)Lnet/minecraft/util/Vec3;"),
            require = 0)
    private Vec3 clickgui$ambienceSky(ClientLevel world, Entity view, float partialTicks) {
        return FuriahAmbienceModule.tintSky(new Vec3(0.5, 0.7, 1.0));
    }

    @Redirect(method = {"renderClouds(FI)V", "renderCloudsFancy(FI)V"}, at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/multiplayer/ClientLevel;getCloudColour(F)Lnet/minecraft/util/Vec3;"),
            require = 0)
    private Vec3 clickgui$ambienceClouds(ClientLevel world, float partialTicks) {
        return FuriahAmbienceModule.tintClouds(new Vec3(1.0, 1.0, 1.0));
    }

    // The descriptor is pinned because LevelRenderer has more than one renderSky overload and the
    // annotation processor otherwise resolves the wrong one.
    @Inject(method = "renderSky(FI)V", at = @At("HEAD"), cancellable = true)
    private void clickgui$skybox(float partialTicks, int pass, CallbackInfo ci) {
        if (SkyboxRenderer.render(partialTicks)) {
            ci.cancel();
        }
    }
}
