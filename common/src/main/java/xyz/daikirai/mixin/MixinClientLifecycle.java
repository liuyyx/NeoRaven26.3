package xyz.daikirai.mixin;

import net.minecraft.client.GameLoadCookie;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.client.WindowTitle;
import xyz.daikirai.hook.Hooks;
import xyz.daikirai.compat.TickEvent;
import xyz.daikirai.compat.WorldEvent;

@Mixin(Minecraft.class)
abstract class MixinClientLifecycle {
    @Shadow public ClientLevel level;

    @Inject(method = "onGameLoadFinished", at = @At("TAIL"))
    private void neoraven$onGameLoadFinished(GameLoadCookie cookie, CallbackInfo ci) {
        NeoRaven.onGameLoadFinished();
    }

    @Inject(method = "pick", at = @At("RETURN"))
    private void neoraven$mouseOver(float partialTicks, CallbackInfo ci) {
        Hooks.getMouseOver();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void neoraven$beforeTick(CallbackInfo ci) {
        if (NeoRaven.mc != null) {
            NeoRaven.EVENT_BUS.post(new TickEvent.ClientTickEvent(TickEvent.Phase.START));
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void neoraven$afterTick(CallbackInfo ci) {
        if (NeoRaven.mc != null) {
            NeoRaven.EVENT_BUS.post(new TickEvent.ClientTickEvent(TickEvent.Phase.END));
        }
    }

    @ModifyArg(method = "updateTitle", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/platform/Window;setTitle(Ljava/lang/String;)V"))
    private String neoraven$keepAnimatedTitle(String title) {
        return WindowTitle.forWindowUpdate(title);
    }

    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At("HEAD"))
    private void neoraven$beforeDisconnect(Screen screen, boolean keepResourcePacks, boolean stopSound, CallbackInfo ci) {
        if (NeoRaven.mc != null && level != null) {
            NeoRaven.EVENT_BUS.post(new WorldEvent.Unload(level));
        }
    }
}
