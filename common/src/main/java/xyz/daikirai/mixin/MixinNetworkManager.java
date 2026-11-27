package xyz.daikirai.mixin;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.protocol.PacketFlow;
import xyz.daikirai.hook.Hooks;
import xyz.daikirai.via.ViaCompatibility;
import net.minecraft.network.PacketListener;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Connection.class)
public class MixinNetworkManager {
    @Shadow private Channel channel;
    @Shadow @Final private PacketFlow receiving;

    @Inject(method = "channelActive", at = @At("RETURN"))
    private void onyx$attachVia(ChannelHandlerContext context, CallbackInfo ci) {
        if (receiving == PacketFlow.CLIENTBOUND) {
            ViaCompatibility.attach(context.channel());
        }
    }

    @Inject(method = "setCompressionTreshold", at = @At("RETURN"))
    private void onyx$reorderVia(int threshold, boolean validate, CallbackInfo ci) {
        ViaCompatibility.reorderAfterCompression(channel);
    }

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"), cancellable = true)
    private void clickgui$send(Packet packet, CallbackInfo ci) {
        if (!Hooks.onSend(packet)) {
            ci.cancel();
        }
    }

}
