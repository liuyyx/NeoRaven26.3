package xyz.daikirai.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.compat.GuiScreenEvent;
import xyz.daikirai.compat.MouseButtons;
import xyz.daikirai.compat.MouseEvent;
import xyz.daikirai.compat.lwjgl.Mouse;

@Mixin(MouseHandler.class)
abstract class MixinMouseHandler {
    @Shadow @Final private Minecraft minecraft;
    @Shadow public abstract double xpos();
    @Shadow public abstract double ypos();
    @Shadow public abstract double getScaledXPos(Window window);
    @Shadow public abstract double getScaledYPos(Window window);

    @WrapMethod(method = "onButton")
    private void neoraven$onButton(long handle, MouseButtonInfo info, int action, Operation<Void> original) {
        if (NeoRaven.mc == null || handle != minecraft.getWindow().handle()) {
            original.call(handle, info, action);
            return;
        }
        int button = MouseButtons.toLwjgl2(info.button());
        boolean pressed = action == InputConstants.PRESS;
        Mouse.setEventState(button, pressed, 0, (int) xpos(), (int) ypos(), 0, 0);
        Screen screen = minecraft.gui.screen();
        if (screen == null) {
            if (!neoraven$postMouse(button, pressed, 0)) {
                original.call(handle, info, action);
            }
            return;
        }
        Window window = minecraft.getWindow();
        double x = getScaledXPos(window);
        double y = getScaledYPos(window);
        if (!NeoRaven.EVENT_BUS.post(new GuiScreenEvent.MouseInputEvent.Pre(screen, button, pressed, x, y)).isCanceled()) {
            original.call(handle, info, action);
            NeoRaven.EVENT_BUS.post(new GuiScreenEvent.MouseInputEvent.Post(screen, button, pressed, x, y));
        }
    }

    @WrapMethod(method = "onScroll")
    private void neoraven$onScroll(long handle, double horizontal, double vertical, Operation<Void> original) {
        if (NeoRaven.mc == null || handle != minecraft.getWindow().handle()) {
            original.call(handle, horizontal, vertical);
            return;
        }
        Screen screen = minecraft.gui.screen();
        int wheel = (int) Math.round(vertical * 120.0);
        Mouse.setEventState(-1, false, wheel, (int) xpos(), (int) ypos(), 0, 0);
        if (screen == null) {
            if (!neoraven$postMouse(-1, false, wheel)) {
                original.call(handle, horizontal, vertical);
            }
            return;
        }
        Window window = minecraft.getWindow();
        double x = getScaledXPos(window);
        double y = getScaledYPos(window);
        if (!NeoRaven.EVENT_BUS.post(new GuiScreenEvent.MouseInputEvent.Pre(screen, -1, false, x, y, wheel)).isCanceled()) {
            original.call(handle, horizontal, vertical);
            NeoRaven.EVENT_BUS.post(new GuiScreenEvent.MouseInputEvent.Post(screen, -1, false, x, y, wheel));
        }
    }

    @WrapOperation(method = "handleAccumulatedMovement", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;mouseMoved(DD)V"))
    private void neoraven$onGuiMouseMoved(Screen screen, double x, double y, Operation<Void> original) {
        if (NeoRaven.mc == null) {
            original.call(screen, x, y);
            return;
        }
        var event = NeoRaven.EVENT_BUS.post(new GuiScreenEvent.MouseInputEvent.Pre(screen, -1, false, x, y));
        if (!event.isCanceled()) {
            original.call(screen, x, y);
            NeoRaven.EVENT_BUS.post(new GuiScreenEvent.MouseInputEvent.Post(screen, -1, false, x, y));
        }
    }

    @Unique
    private boolean neoraven$postMouse(int button, boolean pressed, int wheel) {
        return NeoRaven.EVENT_BUS.post(new MouseEvent(button, pressed, 0, 0, wheel,
                (int) xpos(), minecraft.getWindow().getScreenHeight() - (int) ypos() - 1)).isCanceled();
    }
}
