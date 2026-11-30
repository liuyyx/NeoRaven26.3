package xyz.daikirai.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.compat.TickEvent;
import xyz.daikirai.module.render.CameraModules;

@Mixin(GameRenderer.class)
abstract class MixinRenderTick {
    @Inject(method = "render", at = @At("HEAD"))
    private void neoraven$beforeRender(CallbackInfo ci) {
        xyz.daikirai.gui.onyx.render.GuiFont.begin();
        neoraven$postRenderTick(TickEvent.Phase.START);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void neoraven$afterRender(CallbackInfo ci) {
        neoraven$postRenderTick(TickEvent.Phase.END);
        xyz.daikirai.graphics.LuminRenderSystem.endDynamicUniformFrame();
        xyz.daikirai.gui.onyx.render.GuiFont.end();
    }

    @ModifyConstant(method = "bobHurt", constant = @Constant(floatValue = 14.0F))
    private float neoraven$hurtCam(float value) {
        return CameraModules.hurtCam();
    }

    @Unique
    private static void neoraven$postRenderTick(TickEvent.Phase phase) {
        Minecraft mc = NeoRaven.mc;
        if (mc != null) {
            float partialTicks = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            NeoRaven.EVENT_BUS.post(new TickEvent.RenderTickEvent(phase, partialTicks));
        }
    }
}
