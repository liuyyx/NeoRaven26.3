package xyz.daikirai.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mixin;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.compat.GuiOpenEvent;

@Mixin(Gui.class)
abstract class MixinGui {
    @WrapMethod(method = "setScreen")
    private void neoraven$setScreen(Screen screen, Operation<Void> original) {
        if (NeoRaven.mc == null) {
            original.call(screen);
            return;
        }
        GuiOpenEvent event = NeoRaven.EVENT_BUS.post(new GuiOpenEvent(screen));
        if (!event.isCanceled()) {
            original.call(event.gui);
        }
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void neoraven$fontScopeBegin(DeltaTracker delta, boolean renderHud, boolean renderGui, CallbackInfo ci) {
        xyz.daikirai.gui.onyx.render.GuiFont.begin();
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void neoraven$fontScopeEnd(DeltaTracker delta, boolean renderHud, boolean renderGui, CallbackInfo ci) {
        xyz.daikirai.gui.onyx.render.GuiFont.end();
    }
}
