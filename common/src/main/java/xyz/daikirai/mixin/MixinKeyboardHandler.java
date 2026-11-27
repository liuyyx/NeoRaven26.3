package xyz.daikirai.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.compat.GuiScreenEvent;
import xyz.daikirai.compat.InputEvent;
import xyz.daikirai.compat.KeyCodes;
import xyz.daikirai.compat.lwjgl.Keyboard;

@Mixin(KeyboardHandler.class)
abstract class MixinKeyboardHandler {
    @Shadow @Final private Minecraft minecraft;

    @WrapMethod(method = "keyPress")
    private void neoraven$keyPress(long window, int action, KeyEvent key, Operation<Void> original) {
        if (NeoRaven.mc == null || window != minecraft.getWindow().handle()) {
            original.call(window, action, key);
            return;
        }
        int legacyKey = KeyCodes.toLwjgl2(key.key());
        Keyboard.setEventState(legacyKey, action != 0, (char) 0, action == 2, 0);
        Screen screen = minecraft.gui.screen();
        if (screen == null) {
            original.call(window, action, key);
            NeoRaven.EVENT_BUS.post(new InputEvent.KeyInputEvent(legacyKey, key.key(), action, key.modifiers()));
            return;
        }
        GuiScreenEvent.KeyboardInputEvent.Pre event = NeoRaven.EVENT_BUS.post(
                new GuiScreenEvent.KeyboardInputEvent.Pre(screen, legacyKey, key.key(), key.modifiers(), action));
        if (!event.isCanceled()) {
            original.call(window, action, key);
            NeoRaven.EVENT_BUS.post(new GuiScreenEvent.KeyboardInputEvent.Post(screen, legacyKey, key.key(), key.modifiers(), action));
        }
    }
}
