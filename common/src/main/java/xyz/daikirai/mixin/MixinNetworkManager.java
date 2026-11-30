package xyz.daikirai.mixin;

import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.hook.Hooks;

@Mixin(Connection.class)
public abstract class MixinNetworkManager {
    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"), cancellable = true)
    private void clickgui$send(Packet<?> packet, CallbackInfo ci) {
        if (!Hooks.onSend(packet)) {
            ci.cancel();
        }
    }
}
