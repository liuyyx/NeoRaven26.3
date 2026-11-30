package xyz.daikirai.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.compat.GuiScreenEvent;
import xyz.daikirai.compat.KeyCodes;
import xyz.daikirai.gui.onyx.menu.MenuStyleSwitch;
import xyz.daikirai.gui.onyx.menu.SettingsStyle;

@Mixin(Screen.class)
abstract class MixinScreenDraw {
    @WrapOperation(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private void neoraven$draw(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                              float partialTicks, Operation<Void> original) {
        if (NeoRaven.mc == null) {
            screen.extractRenderState(graphics, mouseX, mouseY, partialTicks);
            return;
        }
        var event = NeoRaven.EVENT_BUS.post(new GuiScreenEvent.DrawScreenEvent.Pre(screen, mouseX, mouseY, partialTicks));
        if (!event.isCanceled()) {
            screen.extractRenderState(graphics, mouseX, mouseY, partialTicks);
            NeoRaven.EVENT_BUS.post(new GuiScreenEvent.DrawScreenEvent.Post(screen, mouseX, mouseY, partialTicks));
        }
    }

    /** Draws the style switchers on the untouched vanilla title/options screens. */
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"))
    private void neoraven$styleOverlay(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                       float partialTicks, CallbackInfo ci) {
        Screen screen = (Screen) (Object) this;
        if (screen instanceof TitleScreen) {
            MenuStyleSwitch.drawOverVanilla(screen, mouseX, mouseY);
        } else if (screen instanceof OptionsScreen) {
            SettingsStyle.drawOverVanilla(screen, mouseX, mouseY);
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void neoraven$styleKey(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof TitleScreen
                && MenuStyleSwitch.keyTyped(KeyCodes.toLwjgl2(event.key()))) {
            cir.setReturnValue(Boolean.TRUE);
        }
    }
}
