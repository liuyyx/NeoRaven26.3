package xyz.daikirai.compat;

import net.minecraft.client.gui.Font;
import xyz.daikirai.compat.gl.GL11;
import xyz.daikirai.compat.gl.LegacyGL;

/** Legacy immediate GUI primitives used by HUD and editor screens. */
public final class Gui {
    private Gui() {
    }

    public static void drawRect(int left, int top, int right, int bottom, int color) {
        if (left == right || top == bottom) return;
        float a = (color >> 24 & 255) / 255.0F;
        float r = (color >> 16 & 255) / 255.0F;
        float g = (color >> 8 & 255) / 255.0F;
        float b = (color & 255) / 255.0F;
        LegacyGL.disableTexture2D();
        LegacyGL.enableBlend();
        LegacyGL.color4(r, g, b, a);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(left, bottom);
        GL11.glVertex2f(right, bottom);
        GL11.glVertex2f(right, top);
        GL11.glVertex2f(left, top);
        GL11.glEnd();
        LegacyGL.enableTexture2D();
    }

    public static void drawGradientRect(int left, int top, int right, int bottom, int startColor, int endColor) {
        float sa = (startColor >> 24 & 255) / 255.0F, sr = (startColor >> 16 & 255) / 255.0F;
        float sg = (startColor >> 8 & 255) / 255.0F, sb = (startColor & 255) / 255.0F;
        float ea = (endColor >> 24 & 255) / 255.0F, er = (endColor >> 16 & 255) / 255.0F;
        float eg = (endColor >> 8 & 255) / 255.0F, eb = (endColor & 255) / 255.0F;
        LegacyGL.disableTexture2D();
        LegacyGL.enableBlend();
        LegacyGL.disableAlpha();
        GL11.glBegin(GL11.GL_QUADS);
        LegacyGL.color4(sr, sg, sb, sa);
        GL11.glVertex2f(right, top);
        GL11.glVertex2f(left, top);
        LegacyGL.color4(er, eg, eb, ea);
        GL11.glVertex2f(left, bottom);
        GL11.glVertex2f(right, bottom);
        GL11.glEnd();
        LegacyGL.enableAlpha();
        LegacyGL.enableTexture2D();
    }

    public static void drawTexturedModalRect(int x, int y, int textureX, int textureY, int width, int height) {
        drawModalRectWithCustomSizedTexture(x, y, textureX, textureY, width, height, 256, 256);
    }

    public static void drawModalRectWithCustomSizedTexture(float x, float y, float u, float v,
                                                           float width, float height, float textureWidth,
                                                           float textureHeight) {
        float u0 = u / textureWidth;
        float u1 = (u + width) / textureWidth;
        float v0 = v / textureHeight;
        float v1 = (v + height) / textureHeight;
        LegacyGL.enableTexture2D();
        LegacyGL.color4(1, 1, 1, 1);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(u0, v1); GL11.glVertex2f(x, y + height);
        GL11.glTexCoord2f(u1, v1); GL11.glVertex2f(x + width, y + height);
        GL11.glTexCoord2f(u1, v0); GL11.glVertex2f(x + width, y);
        GL11.glTexCoord2f(u0, v0); GL11.glVertex2f(x, y);
        GL11.glEnd();
    }

    public static void drawCenteredString(Font font, String text, int x, int y, int color) {
        LegacyText.drawString(font, text, x - font.width(text) / 2, y, color, false);
    }

    public static void drawString(Font font, String text, int x, int y, int color) {
        LegacyText.drawString(font, text, x, y, color, false);
    }

    public static void drawHorizontalLine(int startX, int endX, int y, int color) {
        if (endX < startX) {
            int swap = startX;
            startX = endX;
            endX = swap;
        }
        drawRect(startX, y, endX + 1, y + 1, color);
    }

    public static void drawVerticalLine(int x, int startY, int endY, int color) {
        if (endY < startY) {
            int swap = startY;
            startY = endY;
            endY = swap;
        }
        drawRect(x, startY + 1, x + 1, endY, color);
    }
}
