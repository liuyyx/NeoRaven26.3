package xyz.daikirai.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.module.render.BetterChatModule;

import java.util.function.Consumer;

/**
 * Better Chat for the 26.3 chat extractor.
 *
 * <p>26.3 no longer has {@code GuiNewChat.drawChat}; the chat is drawn by
 * {@link ChatComponent#extractRenderState(GuiGraphicsExtractor, Font, int, int, int,
 * ChatComponent.DisplayMode, boolean)}. The background pass is a separate {@code DisplayMode}, so
 * clearing it does not suppress the text. The offset is applied after the extractor pushes its
 * matrix, and the alpha wrapper keeps the original time-based fade for old lines while adding the
 * 250 ms arrival fade.</p>
 */
@Mixin(ChatComponent.class)
abstract class MixinChatComponent {
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
            at = @At("HEAD"), cancellable = true)
    private void neoraven$clearChatBackground(GuiGraphicsExtractor graphics, Font font, int updateCounter,
                                              int mouseX, int mouseY, ChatComponent.DisplayMode mode,
                                              boolean focused, CallbackInfo ci) {
        if (mode == ChatComponent.DisplayMode.BACKGROUND && BetterChatModule.clear()) {
            ci.cancel();
        }
    }

    @ModifyVariable(method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
            at = @At("HEAD"), argsOnly = true, index = 1)
    private ChatComponent.ChatGraphicsAccess neoraven$fadeChat(ChatComponent.ChatGraphicsAccess original) {
        if (!BetterChatModule.smooth()
                && BetterChatModule.appliedXOffset() == 0.0F
                && BetterChatModule.appliedYOffset() == 0.0F) {
            return original;
        }
        return new FadingAccess(original);
    }

    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
            at = @At("HEAD"))
    private void neoraven$newMessage(CallbackInfo ci) {
        BetterChatModule.noteMessage();
    }

    private static final class FadingAccess implements ChatComponent.ChatGraphicsAccess {
        private final ChatComponent.ChatGraphicsAccess delegate;
        private boolean firstMessage = true;

        private FadingAccess(ChatComponent.ChatGraphicsAccess delegate) {
            this.delegate = delegate;
        }

        @Override
        public void updatePose(Consumer<Matrix3x2f> consumer) {
            float x = BetterChatModule.appliedXOffset();
            float y = BetterChatModule.appliedYOffset();
            if (BetterChatModule.smooth()) {
                y += 9.0F * (1.0F - BetterChatModule.fadeFactor());
            }
            if (x == 0.0F && y == 0.0F) {
                delegate.updatePose(consumer);
            } else {
                float tx = x;
                float ty = y;
                delegate.updatePose(matrix -> {
                    consumer.accept(matrix);
                    matrix.translate(tx, ty);
                });
            }
        }

        @Override
        public void fill(int left, int top, int right, int bottom, int color) {
            if (BetterChatModule.clear()) {
                return;
            }
            delegate.fill(left, top, right, bottom, color);
        }

        @Override
        public boolean handleMessage(int x, float alpha, FormattedCharSequence sequence) {
            float fade = 1.0F;
            if (firstMessage) {
                firstMessage = false;
                fade = BetterChatModule.fadeFactor();
            }
            return delegate.handleMessage(x, alpha * fade, sequence);
        }

        @Override
        public void handleTag(int x, int y, int width, int height, float alpha, GuiMessageTag tag) {
            delegate.handleTag(x, y, width, height, alpha, tag);
        }

        @Override
        public void handleTagIcon(int x, int y, boolean left, GuiMessageTag tag, GuiMessageTag.Icon icon) {
            delegate.handleTagIcon(x, y, left, tag, icon);
        }
    }
}
