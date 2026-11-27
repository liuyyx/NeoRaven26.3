package xyz.daikirai.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.compat.GuiScreenEvent;

@Mixin(AbstractButton.class)
abstract class MixinAbstractButton {
    @WrapOperation(method = {"onClick", "keyPressed"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/AbstractButton;onPress(Lnet/minecraft/client/input/InputWithModifiers;)V"))
    private void neoraven$onPress(AbstractButton button, InputWithModifiers input, Operation<Void> original) {
        Screen screen = NeoRaven.mc == null ? null : NeoRaven.mc.gui.screen();
        if (screen == null) {
            original.call(button, input);
            return;
        }
        var event = NeoRaven.EVENT_BUS.post(new GuiScreenEvent.ActionPerformedEvent.Pre(screen, button));
        if (!event.isCanceled()) {
            original.call(button, input);
            NeoRaven.EVENT_BUS.post(new GuiScreenEvent.ActionPerformedEvent.Post(screen, button));
        }
    }
}
