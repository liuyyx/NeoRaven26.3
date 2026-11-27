package xyz.daikirai.mixin;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.daikirai.via.OffhandPlacement;

@Mixin(ClientLevel.class)
public class MixinWorldClient {
    @Inject(method = "invalidateRegionAndSetBlock", at = @At("HEAD"))
    private void onyx$acceptOffhandBlockUpdate(BlockPos position, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        OffhandPlacement.authoritativeUpdate((ClientLevel) (Object) this, position);
    }
}
