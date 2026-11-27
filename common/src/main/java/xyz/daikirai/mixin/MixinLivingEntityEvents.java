package xyz.daikirai.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.compat.LivingEvent;
import xyz.daikirai.compat.PlayerUseItemEvent;

@Mixin(LivingEntity.class)
abstract class MixinLivingEntityEvents {
    @Inject(method = "aiStep", at = @At("HEAD"))
    private void neoraven$beforeAiStep(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (NeoRaven.mc != null && entity.level().isClientSide()) {
            NeoRaven.EVENT_BUS.post(new LivingEvent.LivingUpdateEvent(entity));
        }
    }

    @Inject(method = "jumpFromGround", at = @At("RETURN"))
    private void neoraven$afterJump(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (NeoRaven.mc != null && entity.level().isClientSide()) {
            NeoRaven.EVENT_BUS.post(new LivingEvent.LivingJumpEvent(entity));
        }
    }

    @WrapMethod(method = "completeUsingItem")
    private void neoraven$completeUsingItem(Operation<Void> original) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (NeoRaven.mc == null || entity != NeoRaven.mc.player || !entity.isUsingItem()) {
            original.call();
            return;
        }
        InteractionHand hand = entity.getUsedItemHand();
        ItemStack item = entity.getUseItem().copy();
        int remainingTicks = entity.getUseItemRemainingTicks();
        original.call();
        if (!entity.isUsingItem()) {
            NeoRaven.EVENT_BUS.post(new PlayerUseItemEvent.Finish(entity, item, remainingTicks, entity.getItemInHand(hand)));
        }
    }
}
