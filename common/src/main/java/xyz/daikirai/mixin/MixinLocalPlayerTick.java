package xyz.daikirai.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.compat.TickEvent;

@Mixin(LocalPlayer.class)
abstract class MixinLocalPlayerTick {
    @Inject(method = "tick", at = @At("HEAD"))
    private void neoraven$beforeTick(CallbackInfo ci) {
        neoraven$postTick(TickEvent.Phase.START);
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void neoraven$afterTick(CallbackInfo ci) {
        neoraven$postTick(TickEvent.Phase.END);
    }

    @Unique
    private void neoraven$postTick(TickEvent.Phase phase) {
        if (NeoRaven.mc != null && (Object) this == NeoRaven.mc.player) {
            NeoRaven.EVENT_BUS.post(new TickEvent.PlayerTickEvent(phase, (LocalPlayer) (Object) this));
        }
    }
}
