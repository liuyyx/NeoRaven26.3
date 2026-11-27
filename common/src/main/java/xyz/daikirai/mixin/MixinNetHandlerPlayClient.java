package xyz.daikirai.mixin;

import net.minecraft.network.protocol.Packet;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.module.player.ChestAuraModule;
import xyz.daikirai.module.player.ChestStealerModule;
import xyz.daikirai.via.ViaOffhand;

@Mixin(ClientPacketListener.class)
public final class MixinNetHandlerPlayClient {
    @Inject(method = {"handleLogin", "handleRespawn"}, at = @At("RETURN"))
    private void onyx$enableOffhand(CallbackInfo ci) {
        ViaOffhand.enableInventory(Minecraft.getInstance().player);
    }

    @Inject(method = "handleContainerContent", at = @At("RETURN"))
    private void onyx$chestContents(ClientboundContainerSetContentPacket packet, CallbackInfo ci) {
        ChestAuraModule.contentsReceived(packet.containerId());
        ChestStealerModule.contentsReceived(packet.containerId());
    }

    @Inject(method = "handleContainerSetSlot", at = @At("RETURN"))
    private void onyx$chestSlot(ClientboundContainerSetSlotPacket packet, CallbackInfo ci) {
        ChestStealerModule.slotReceived(packet.getContainerId(), packet.getSlot(), packet.getItem());
    }
}
