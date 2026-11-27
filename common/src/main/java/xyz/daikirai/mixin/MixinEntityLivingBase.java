package xyz.daikirai.mixin;

import xyz.daikirai.hook.Hooks;
import xyz.daikirai.via.ViaCompatibility;
import xyz.daikirai.via.ViaSwimming;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class MixinEntityLivingBase {
    @Inject(method = "moveEntityWithHeading", at = @At("HEAD"), cancellable = true)
    private void onyx$modernWaterTravel(float strafe, float forward, CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        ViaSwimming swimming = ViaSwimming.forPlayer(entity);
        if (swimming != null && entity.isInWater()) {
            LocalPlayer player = (LocalPlayer) entity;
            if (!player.getAbilities().flying && !player.isPassenger()) {
                swimming.travel(player, strafe, forward);
                ci.cancel();
            }
        }
    }

    @Redirect(method = "onLivingUpdate", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/LivingEntity;isInWater()Z"))
    private boolean onyx$modernWaterJump(LivingEntity entity) {
        ViaSwimming swimming = ViaSwimming.forPlayer(entity);
        return entity.isInWater() && (swimming == null || !xyz.daikirai.compat.LegacyPackets.onGround(entity) || swimming.waterDepth() > 0.4);
    }

    @ModifyConstant(method = "onLivingUpdate", constant = @Constant(doubleValue = 0.005D), require = 3)
    private double onyx$minimumMotion(double legacyMinimum) {
        LocalPlayer player = Minecraft.getInstance().player;
        // Match the modern client's velocity cutoff when coming to a stop.
        return player == (Object) this && ViaCompatibility.usesMovement1206(player.connection.getConnection())
                ? 0.003D : legacyMinimum;
    }

    @Redirect(method = "moveEntityWithHeading", at = @At(value = "FIELD",
            target = "Lnet/minecraft/entity/LivingEntity;jumpMovementFactor:F", opcode = 180))
    private float onyx$airMovementSpeed(LivingEntity entity) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == entity && !player.getAbilities().flying && !player.isPassenger()
                && ViaCompatibility.usesMovement1206(player.connection.getConnection())) {
            // The legacy player updates its air speed after travel. Modern travel uses this tick's sprint state.
            return player.isSprinting() ? 0.025999999F : 0.02F;
        }
        return 0.02F;
    }

    @Inject(method = "jump", at = @At("HEAD"), cancellable = true)
    private void clickgui$onJump(CallbackInfo ci) {
        if (Hooks.onJump((LivingEntity) (Object) this)) {
            ci.cancel();
        }
    }
}
