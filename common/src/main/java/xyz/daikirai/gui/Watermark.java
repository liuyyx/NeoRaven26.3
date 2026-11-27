package xyz.daikirai.gui;

import xyz.daikirai.compat.LegacyText;

import xyz.daikirai.module.ClickGuiModule;
import xyz.daikirai.util.RenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import xyz.daikirai.compat.MathHelper;

public final class Watermark {
    private static final Minecraft mc = Minecraft.getInstance();

    public static String username() {
        return mc.getUser().getName();
    }

    public static String userId = xyz.daikirai.client.Account.UID;

    private Watermark() {
    }

    public static void render(int x, int y, boolean animate) {
        Font fr = mc.font;
        int cx = x;
        int color = ClickGuiModule.watermarkColor.rgb;
        String user = username();
        xyz.daikirai.compat.LegacyText.drawStringWithShadow(Minecraft.getInstance().font, "welcome, ", (float) cx, (float) (y - 20), color);
        int end = rainbowText(user, cx += 45, y - 20, fr);
        xyz.daikirai.compat.LegacyText.drawStringWithShadow(Minecraft.getInstance().font, " #" + userId, (float) end, (float) (y - 20), color);
        xyz.daikirai.compat.LegacyText.drawStringWithShadow(Minecraft.getInstance().font, "neoraven premium-20", (float) x, (float) (y - 10), color);
        scramble("dev. ", "blowsy", x, y, animate, fr);
    }

    private static int rainbowText(String s, int x, int y, Font fr) {
        if (s.isEmpty()) {
            return x;
        }
        long offset = 0L;
        for (int i = 0; i < s.length(); ++i) {
            char c = s.charAt(i);
            xyz.daikirai.compat.LegacyText.drawString(Minecraft.getInstance().font, String.valueOf(c), (float) x, (float) y, RenderUtils.rainbow(3L, offset), true);
            x += xyz.daikirai.compat.LegacyText.getCharWidth(Minecraft.getInstance().font, c);
            if (c == ' ') continue;
            offset -= 90L;
        }
        RenderUtils.resetColor();
        return x;
    }

    private static void scramble(String prefix, String name, float x, float y, boolean animate, Font fr) {
        long now = System.currentTimeMillis();
        int base = ClickGuiModule.watermarkColor.rgb;
        xyz.daikirai.compat.LegacyText.drawStringWithShadow(Minecraft.getInstance().font, prefix, x, y, base);
        float cx = x + (float) xyz.daikirai.compat.LegacyText.getStringWidth(Minecraft.getInstance().font, prefix);
        long since = now - ClickGui.openedAt;
        for (int i = 0; i < name.length(); ++i) {
            char c = name.charAt(i);
            float reveal = animate ? MathHelper.clamp_float(((float) since - (float) i * 110.0f) / 400.0f, 0.0f, 1.0f) : 1.0f;
            if (reveal <= 0.0f) continue;
            char shown = c;
            if (reveal < 0.75f && (now / 45L + (long) i) % 3L != 0L) {
                shown = (char) (97 + Math.abs((int) (now / 35L + (long) (i * 13))) % 26);
            }
            float bob = (float) Math.sin((double) now / 220.0 + (double) i * 0.7) * 0.6f * reveal;
            double wave = (double) (now % 1800L) / 1800.0 * (double) (name.length() + 4) - 2.0;
            double dist = Math.abs((double) i - wave);
            float glow = (float) Math.max(0.0, 1.0 - dist / 1.5);
            int r = base >> 16 & 0xFF, g = base >> 8 & 0xFF, b = base & 0xFF;
            r = Math.min(255, (int) ((float) r + (float) (255 - r) * glow * 0.8f));
            g = Math.min(255, (int) ((float) g + (float) (255 - g) * glow * 0.8f));
            b = Math.min(255, (int) ((float) b + (float) (255 - b) * glow * 0.8f));
            int a = (int) (255.0f * reveal);
            xyz.daikirai.compat.LegacyText.drawStringWithShadow(Minecraft.getInstance().font, String.valueOf(shown), cx, y + bob, a << 24 | r << 16 | g << 8 | b);
            cx += (float) xyz.daikirai.compat.LegacyText.getCharWidth(Minecraft.getInstance().font, c);
        }
        RenderUtils.resetColor();
    }
}
