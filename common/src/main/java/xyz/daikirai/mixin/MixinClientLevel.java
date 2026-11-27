package xyz.daikirai.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.compat.EntityJoinWorldEvent;

@Mixin(ClientLevel.class)
abstract class MixinClientLevel {
    @Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
    private void neoraven$addEntity(Entity entity, CallbackInfo ci) {
        if (NeoRaven.mc != null && NeoRaven.EVENT_BUS.post(
                new EntityJoinWorldEvent(entity, (ClientLevel) (Object) this)).isCanceled()) {
            ci.cancel();
        }
    }
}
