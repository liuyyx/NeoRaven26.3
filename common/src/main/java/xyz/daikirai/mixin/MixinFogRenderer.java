package xyz.daikirai.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.entity.Entity;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.compat.EntityViewRenderEvent;

@Mixin(FogRenderer.class)
abstract class MixinFogRenderer {
    @Inject(method = "setupFog", at = @At("RETURN"))
    private void neoraven$terrainFog(Camera camera, int renderDistance, DeltaTracker delta, float darkenWorldAmount,
                                     ClientLevel level, CallbackInfoReturnable<FogData> callback) {
        if (NeoRaven.mc == null) {
            return;
        }
        FogData fog = callback.getReturnValue();
        Vector4f color = fog.color;
        Entity entity = camera.entity();
        float partialTicks = delta.getGameTimeDeltaPartialTick(false);
        var colors = NeoRaven.EVENT_BUS.post(new EntityViewRenderEvent.FogColors(entity,
                camera.getFluidInCamera(), color.x, color.y, color.z, partialTicks));
        color.set(colors.red, colors.green, colors.blue, color.w);
        var distance = NeoRaven.EVENT_BUS.post(new EntityViewRenderEvent.RenderFogEvent(entity, 0,
                fog.renderDistanceEnd, partialTicks, fog.environmentalStart, fog.environmentalEnd));
        fog.environmentalStart = distance.start;
        fog.environmentalEnd = distance.end;
    }
}
