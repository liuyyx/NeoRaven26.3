package xyz.daikirai.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.compat.GuiScreenEvent;

@Mixin(Screen.class)
abstract class MixinScreenDraw {
    @WrapOperation(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private void neoraven$draw(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                              float partialTicks, Operation<Void> original) {
        if (NeoRaven.mc == null) {
            original.call(screen, graphics, mouseX, mouseY, partialTicks);
            return;
        }
        var event = NeoRaven.EVENT_BUS.post(new GuiScreenEvent.DrawScreenEvent.Pre(screen, mouseX, mouseY, partialTicks));
        if (!event.isCanceled()) {
            original.call(screen, graphics, mouseX, mouseY, partialTicks);
            NeoRaven.EVENT_BUS.post(new GuiScreenEvent.DrawScreenEvent.Post(screen, mouseX, mouseY, partialTicks));
        }
    }
}
