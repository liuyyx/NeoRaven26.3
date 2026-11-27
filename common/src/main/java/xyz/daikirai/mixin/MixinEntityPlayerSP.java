package xyz.daikirai.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.hook.Hooks;

@Mixin(LocalPlayer.class)
public class MixinEntityPlayerSP {
    @Unique private boolean onyx$lastReportedGround;

    @Inject(method = "tick", at = @At("HEAD"))
    private void clickgui$onUpdate(CallbackInfo ci) {
        Hooks.onUpdate();
    }

    @Inject(method = "sendPosition", at = @At("HEAD"), cancellable = true)
    private void clickgui$onUpdateWalkingPlayer(CallbackInfo ci) {
        onyx$lastReportedGround = Hooks.onUpdateWalkingPlayer(onyx$lastReportedGround);
        ci.cancel();
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void clickgui$updateEntityActionState(CallbackInfo ci) {
        Hooks.onUpdateEntityActionState();
    }
}
