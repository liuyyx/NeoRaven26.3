package xyz.daikirai.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.compat.ClientChatReceivedEvent;

@Mixin(ChatListener.class)
abstract class MixinChatListener {
    @WrapOperation(method = "handleSystemMessage", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/ChatComponent;addServerSystemMessage(Lnet/minecraft/network/chat/Component;)V"))
    private void neoraven$systemChat(ChatComponent chat, Component text, Operation<Void> original) {
        if (NeoRaven.mc == null) {
            original.call(chat, text);
            return;
        }
        var event = NeoRaven.EVENT_BUS.post(new ClientChatReceivedEvent(text, (byte) 1));
        if (!event.isCanceled()) {
            original.call(chat, event.message);
        }
    }

    @WrapOperation(method = "showMessageToPlayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/ChatComponent;addPlayerMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V"))
    private void neoraven$playerChat(ChatComponent chat, Component text, MessageSignature signature,
                                    GuiMessageTag tag, Operation<Void> original) {
        if (NeoRaven.mc == null || !NeoRaven.EVENT_BUS.post(new ClientChatReceivedEvent(text)).isCanceled()) {
            // Keep vanilla's filtered text, signed identity, acknowledgements and report log intact.
            original.call(chat, text, signature, tag);
        }
    }

    @WrapOperation(method = "handleOverlay", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Hud;setOverlayMessage(Lnet/minecraft/network/chat/Component;Z)V"))
    private void neoraven$overlayChat(Hud hud, Component text, boolean animateColor, Operation<Void> original) {
        if (NeoRaven.mc == null) {
            original.call(hud, text, animateColor);
            return;
        }
        var event = NeoRaven.EVENT_BUS.post(new ClientChatReceivedEvent(text, (byte) 2));
        if (!event.isCanceled()) {
            original.call(hud, event.message, animateColor);
        }
    }
}
