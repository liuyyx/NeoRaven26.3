package xyz.daikirai.mixin;

import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.graphics.shaders.BlurShader;

/** Captures the world-only backdrop before the GUI renderer records any HUD or screen. */
@Mixin(GuiRenderer.class)
abstract class MixinGuiRenderer {
    @Inject(method = "render", at = @At("HEAD"))
    private void neoraven$captureBlurScene(CallbackInfo ci) {
        BlurShader.INSTANCE.captureScene();
    }
}
