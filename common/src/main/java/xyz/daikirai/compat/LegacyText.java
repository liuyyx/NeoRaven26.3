package xyz.daikirai.compat;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/** The 1.8 FontRenderer drawing contract, translated into deferred 26.3 text extraction. */
public final class LegacyText {
    private LegacyText() {
    }

    public static int drawString(Font font, String text, int x, int y, int color) {
        return drawString(font, text, (float) x, (float) y, color, false);
    }

    public static int drawString(Font font, String text, int x, int y, int color, boolean shadow) {
        return drawString(font, text, (float) x, (float) y, color, shadow);
    }

    public static int drawString(Font font, String text, float x, float y, int color, boolean shadow) {
        Render2DQueue.text(font, text, Math.round(x), Math.round(y), color, shadow);
        return Math.round(x) + font.width(text);
    }

    public static int drawString(Font font, String text, float x, float y, int color) {
        return drawString(font, text, x, y, color, false);
    }

    public static int drawString(Font font, Component text, int x, int y, int color) {
        return drawString(font, text.getString(), x, y, color, false);
    }

    public static int drawString(Font font, Component text, int x, int y, int color, boolean shadow) {
        return drawString(font, text.getString(), x, y, color, shadow);
    }

    public static int drawStringWithShadow(Font font, String text, float x, float y, int color) {
        return drawString(font, text, x, y, color, true);
    }

    public static int drawStringWithShadow(Font font, String text, int x, int y, int color) {
        return drawString(font, text, x, y, color, true);
    }

    public static int getStringWidth(Font font, String text) {
        return font.width(text);
    }

    public static int getCharWidth(Font font, char character) {
        return font.width(String.valueOf(character));
    }

    public static int getColorCode(Font font, char character) {
        int code = "0123456789abcdef".indexOf(Character.toLowerCase(character));
        return code < 0 ? -1 : code;
    }

    public static void drawSplitString(Font font, String text, int x, int y, int wrapWidth, int color) {
        int lineY = y;
        for (FormattedCharSequence line : font.split(Component.literal(text), wrapWidth)) {
            Render2DQueue.text(font, line, x, lineY, color, false);
            lineY += font.lineHeight;
        }
    }

    public static List<String> listFormattedStringToWidth(Font font, String text, int wrapWidth) {
        List<String> result = new ArrayList<>();
        for (FormattedCharSequence line : font.split(Component.literal(text), wrapWidth)) {
            StringBuilder builder = new StringBuilder();
            line.accept((index, style, codePoint) -> {
                builder.appendCodePoint(codePoint);
                return true;
            });
            result.add(builder.toString());
        }
        return result;
    }

    public static int getWordWrappedHeight(Font font, String text, int maxWidth) {
        return font.split(Component.literal(text), maxWidth).size() * font.lineHeight;
    }
}
