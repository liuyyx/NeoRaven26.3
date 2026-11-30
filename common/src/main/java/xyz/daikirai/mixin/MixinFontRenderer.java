package xyz.daikirai.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.daikirai.gui.onyx.render.GuiFont;
import xyz.daikirai.gui.onyx.render.TtfBakedGlyph;
import xyz.daikirai.hook.Hooks;

/**
 * Replaces vanilla Font glyphs and measurements with the ported Onyx typeface while the GUI scope
 * is active. 26.3 builds PreparedText through getGlyph/width, so the old drawString/renderString
 * hooks no longer exist; TtfBakedGlyph supplies the atlas-backed glyphs here, and the width hooks
 * keep layout in step with those advances.
 */
@Mixin(Font.class)
public class MixinFontRenderer {
    @Inject(method = "getGlyph", at = @At("HEAD"), cancellable = true)
    private void onyx$getGlyph(int codepoint, Style style, CallbackInfoReturnable<BakedGlyph> cir) {
        if (!GuiFont.active()) {
            return;
        }
        BakedGlyph glyph = TtfBakedGlyph.create(GuiFont.fontFor(style.isBold()), codepoint);
        if (glyph != null) {
            cir.setReturnValue(glyph);
        }
    }

    @Inject(method = "width(Ljava/lang/String;)I", at = @At("HEAD"), cancellable = true)
    private void onyx$widthString(String text, CallbackInfoReturnable<Integer> cir) {
        if (!GuiFont.active()) {
            return;
        }
        Integer width = GuiFont.width((Font) (Object) this, Hooks.renderString(text));
        if (width != null) {
            cir.setReturnValue(width);
        }
    }

    @Inject(method = "width(Lnet/minecraft/network/chat/FormattedText;)I", at = @At("HEAD"), cancellable = true)
    private void onyx$widthFormatted(FormattedText text, CallbackInfoReturnable<Integer> cir) {
        if (!GuiFont.active()) {
            return;
        }
        Integer width = GuiFont.width((Font) (Object) this, Hooks.renderString(text.getString()));
        if (width != null) {
            cir.setReturnValue(width);
        }
    }

    @Inject(method = "width(Lnet/minecraft/util/FormattedCharSequence;)I", at = @At("HEAD"), cancellable = true)
    private void onyx$widthSequence(FormattedCharSequence text, CallbackInfoReturnable<Integer> cir) {
        if (!GuiFont.active()) {
            return;
        }
        StringBuilder plain = new StringBuilder();
        text.accept((position, style, codepoint) -> {
            plain.appendCodePoint(codepoint);
            return true;
        });
        Integer width = GuiFont.width((Font) (Object) this, Hooks.renderString(plain.toString()));
        if (width != null) {
            cir.setReturnValue(width);
        }
    }
}
