package xyz.daikirai.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.server.packs.resources.ReloadInstance;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.gui.onyx.menu.StartupProgress;

@Mixin(LoadingOverlay.class)
abstract class MixinLoadingOverlay {
    @Shadow @Final private ReloadInstance reload;

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void neoraven$captureProgress(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                           float partialTicks, CallbackInfo ci) {
        StartupProgress.update(reload.getActualProgress());
    }
}
