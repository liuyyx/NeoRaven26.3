package xyz.daikirai.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.compat.AttackEntityEvent;

@Mixin(MultiPlayerGameMode.class)
abstract class MixinMultiPlayerGameMode {
    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void neoraven$beforeAttack(Player player, Entity target, CallbackInfo ci) {
        if (NeoRaven.mc != null && NeoRaven.EVENT_BUS.post(new AttackEntityEvent(player, target)).isCanceled()) {
            ci.cancel();
        }
    }
}
