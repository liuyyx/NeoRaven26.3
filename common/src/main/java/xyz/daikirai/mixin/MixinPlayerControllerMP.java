package xyz.daikirai.mixin;

import net.minecraft.network.protocol.Packet;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;
import xyz.daikirai.via.ViaOffhand;

@Mixin(MultiPlayerGameMode.class)
public abstract class MixinPlayerControllerMP {
    @Inject(method = "onPlayerRightClick", at = @At(value = "NEW",
            target = "net/minecraft/network/play/client/ServerboundUseItemOnPacket"),
            locals = LocalCapture.CAPTURE_FAILHARD, cancellable = true)
    private void onyx$skipSwordUseOnInactiveBlock(LocalPlayer player, ClientLevel world, ItemStack held,
                                                  BlockPos pos, Direction face, Vec3 hit,
                                                  CallbackInfoReturnable<Boolean> cir,
                                                  float hitX, float hitY, float hitZ, boolean activated) {
        MultiPlayerGameMode controller = (MultiPlayerGameMode) (Object) this;
        if (!activated && !controller.isSpectator() && ViaOffhand.hasLocalSwordPose(player, held)) {
            // Vanilla 1.8 would still send a sword use on stone before falling back to blocking.
            cir.setReturnValue(false);
        }
    }
}
