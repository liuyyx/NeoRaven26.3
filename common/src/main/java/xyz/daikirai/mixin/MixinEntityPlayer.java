package xyz.daikirai.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemUseAnimation;
import xyz.daikirai.hook.Hooks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.daikirai.via.ViaSwimming;
import xyz.daikirai.via.ViaOffhand;
import xyz.daikirai.via.ViaCompatibility;

@Mixin(Player.class)
public abstract class MixinEntityPlayer {
    @Shadow private ItemStack itemInUse;
    @Shadow protected abstract void updateItemUse(ItemStack stack, int particles);
    @Unique private boolean onyx$consumingOffhand;
    @Unique private int onyx$consumingHotbarSlot;

    @Inject(method = "setItemInUse", at = @At("RETURN"))
    private void onyx$rememberConsumptionHand(ItemStack stack, int duration, CallbackInfo ci) {
        Player player = (Player) (Object) this;
        if (itemInUse == stack && onyx$serverOwnsConsumption(player)) {
            onyx$consumingOffhand = stack == ViaOffhand.stack(player);
            onyx$consumingHotbarSlot = player.getInventory().getSelectedSlot();
        }
    }

    @Redirect(method = "onUpdate", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/Inventory;getCurrentItem()Lnet/minecraft/item/ItemStack;"))
    private ItemStack onyx$keepOffhandInUse(Inventory inventory) {
        Player player = (Player) (Object) this;
        ItemStack offhand = ViaOffhand.stack(player);
        if (onyx$serverOwnsConsumption(player)) {
            if (!onyx$consumingOffhand && inventory.getSelectedSlot() != onyx$consumingHotbarSlot) {
                return null;
            }
            ItemStack current = onyx$consumingOffhand ? offhand : inventory.getSelectedItem();
            // The modern client keeps using the same item in that hand when the server updates its count.
            if (current != null && current != itemInUse && ItemStack.isSameItemSameComponents(current, itemInUse)) {
                itemInUse = current;
            }
            return current;
        }
        return itemInUse != null && itemInUse == offhand ? offhand : inventory.getSelectedItem();
    }

    @Redirect(method = "onUpdate", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/Player;onItemUseFinish()V"))
    private void onyx$waitForServerConsumption(Player player) {
        if (!onyx$serverOwnsConsumption(player)) {
            onItemUseFinish();
        }
    }

    @Shadow protected abstract void onItemUseFinish();

    @Inject(method = "onItemUseFinish", at = @At("HEAD"), cancellable = true)
    private void onyx$finishOffhandUse(CallbackInfo ci) {
        Player player = (Player) (Object) this;
        if (onyx$serverOwnsConsumption(player)) {
            // Status 9 confirms the animation. The inventory update owns the stack and hunger.
            updateItemUse(itemInUse, 16);
            player.stopUsingItem();
            ci.cancel();
            return;
        }
        if (itemInUse != null && itemInUse == ViaOffhand.stack(player)) {
            player.stopUsingItem();
            ci.cancel();
        }
    }

    @Unique
    private boolean onyx$serverOwnsConsumption(Player player) {
        if (itemInUse == null || !(player instanceof LocalPlayer)) {
            return false;
        }
        LocalPlayer local = (LocalPlayer) player;
        ItemUseAnimation action = itemInUse.getUseAnimation();
        return (action == ItemUseAnimation.EAT || action == ItemUseAnimation.DRINK)
                && ViaCompatibility.usesMovement1206(local.connection.getConnection());
    }

    @Inject(method = "getEyeHeight", at = @At("HEAD"), cancellable = true)
    private void onyx$swimmingEyeHeight(CallbackInfoReturnable<Float> cir) {
        Player player = (Player) (Object) this;
        if (!player.isSleeping() && ViaSwimming.forPlayer(player) != null) {
            if (player.getBbHeight() == 0.6F) {
                cir.setReturnValue(0.4F);
            } else if (player.getBbHeight() == 1.5F) {
                cir.setReturnValue(1.27F);
            }
        }
    }

    @Shadow
    private int itemInUseCount;

    private static Entity clickgui$attackTarget;

    @Inject(method = "isBlocking", at = @At("HEAD"), cancellable = true)
    private void clickgui$isBlocking(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(Hooks.isBlocking((Player) (Object) this));
    }

    @Inject(method = "getItemInUseCount", at = @At("HEAD"), cancellable = true)
    private void clickgui$getItemInUseCount(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(Hooks.getItemInUseCount((Player) (Object) this, this.itemInUseCount));
    }

    @Inject(method = "attackTargetEntityWithCurrentItem", at = @At("HEAD"))
    private void clickgui$captureTarget(Entity target, CallbackInfo ci) {
        clickgui$attackTarget = target;
        Hooks.onAttackTarget(target);
    }

    @Redirect(method = "attackTargetEntityWithCurrentItem", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/Player;motionX:D", opcode = 181, ordinal = 0))
    private void clickgui$slowdownX(Player player, double d) {
    }

    @Redirect(method = "attackTargetEntityWithCurrentItem", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/Player;motionZ:D", opcode = 181, ordinal = 0))
    private void clickgui$slowdownZ(Player player, double d) {
    }

    @Redirect(method = "attackTargetEntityWithCurrentItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/Player;setSprinting(Z)V"))
    private void clickgui$slowdownSprint(Player player, boolean sprint) {
        Hooks.onAttackSlowdown(clickgui$attackTarget);
    }
}
