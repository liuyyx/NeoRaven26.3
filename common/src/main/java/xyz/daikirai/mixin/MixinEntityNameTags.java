package xyz.daikirai.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.compat.RenderLivingEvent;

@Mixin(GameRenderer.class)
abstract class MixinEntityNameTags {
    @Inject(method = "extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V",
            at = @At("RETURN"))
    private void neoraven$afterNameExtraction(Entity entity, EntityRenderState state, float partialTicks,
                                              double firstDistance, double secondDistance, CallbackInfo ci) {
        Minecraft mc = NeoRaven.mc;
        if (mc == null || state.nameTag == null || !(entity instanceof LivingEntity living)) {
            return;
        }
        Camera camera = mc.gameRenderer.mainCamera();
        Vec3 eye = camera.position();
        var event = NeoRaven.EVENT_BUS.post(new RenderLivingEvent.Specials.Pre<>(living,
                state.x - eye.x, state.y - eye.y, state.z - eye.z));
        if (event.isCanceled()) {
            state.nameTag = null;
        }
    }
}
