package xyz.daikirai.gui.onyx.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import xyz.daikirai.compat.NeoRavenScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import xyz.daikirai.compat.gl.LegacyGL;
import xyz.daikirai.compat.gl.OpenGlHelper;
import xyz.daikirai.compat.LegacyFramebuffer;
import xyz.daikirai.compat.ForgeHooksClient;
import org.lwjgl.BufferUtils;
import xyz.daikirai.compat.gl.GL11;
import org.lwjgl.opengl.GL14;
import xyz.daikirai.module.render.CustomGuiModule;
import xyz.daikirai.module.render.WatermarkModule;

import java.nio.IntBuffer;

/** Animates the GUI foreground while keeping its world background full-screen. */
public final class GuiOpenAnimation {
    private static final IntBuffer VIEWPORT = BufferUtils.createIntBuffer(16);
    private static final Anim OPEN = new Anim(1.0F);
    private static NeoRavenScreen screen;
    private static LegacyFramebuffer target;
    private static long lastFrame;
    private static float scale = 1.0F;
    private static boolean targetFailed;
    private static NeoRavenScreen foreground;
    private static float backgroundAlpha = 1.0F;

    private GuiOpenAnimation() {
    }

    private static boolean supported(NeoRavenScreen screen) {
        return screen != null;
    }

    public static void opened(NeoRavenScreen next) {
        screen = next;
        scale = 1.0F;
        lastFrame = 0L;
        boolean animate = CustomGuiModule.animatesScreens() && supported(next);
        OPEN.set(animate ? 0.0F : 1.0F);
        if (animate) OPEN.to(1.0F, CustomGuiModule.openDuration(), Ease.EMPHASIZED);
    }

    public static void reset() {
        screen = null;
        scale = 1.0F;
        lastFrame = 0L;
        OPEN.set(1.0F);
        if (target != null) {
            target.deleteFramebuffer();
            target = null;
        }
        targetFailed = false;
    }

    /** Includes Forge's GUI hooks, and always restores the font scope when drawing throws. */
    public static void drawScreen(NeoRavenScreen gui, int mouseX, int mouseY, float partialTicks) {
        GuiFont.begin();
        try {
            if (screen != gui) opened(gui);
            // Island animates its own loot card. Bypass the vanilla GUI animation's world scrim,
            // which is otherwise drawn before Forge's cancelable DrawScreenEvent.Pre hook.
            boolean islandChest = gui == Minecraft.getInstance().gui.screen() && WatermarkModule.replacesChestScreen();
            if (islandChest || !CustomGuiModule.animatesScreens() || !supported(gui)) {
                scale = 1.0F;
                ForgeHooksClient.drawScreen(gui, mouseX, mouseY, partialTicks);
                return;
            }
            long now = System.nanoTime();
            OPEN.update(lastFrame == 0L ? 16.0F : Math.min((now - lastFrame) / 1000000.0F, 100.0F));
            lastFrame = now;
            float progress = OPEN.value();
            scale = CustomGuiModule.openScale() + (1.0F - CustomGuiModule.openScale()) * progress;
            if (OPEN.isDone()) {
                scale = 1.0F;
                ForgeHooksClient.drawScreen(gui, mouseX, mouseY, partialTicks);
                return;
            }
            int x = mouseX(gui, mouseX);
            int y = mouseY(gui, mouseY);
            boolean fade = CustomGuiModule.openFade() && !targetFailed && OpenGlHelper.isFramebufferEnabled();
            drawBackground(gui, fade ? progress : 1.0F);
            if (fade) {
                drawFaded(gui, x, y, partialTicks, progress);
            } else {
                drawScaled(gui, x, y, partialTicks);
            }
        } finally {
            GuiFont.end();
        }
    }

    private static void drawBackground(NeoRavenScreen gui, float alpha) {
        float previous = backgroundAlpha;
        backgroundAlpha = alpha;
        try {
            gui.drawBackground(0);
        } finally {
            backgroundAlpha = previous;
        }
    }

    /** The background is drawn once before either the scale transform or the offscreen capture. */
    public static boolean skipsBackground(NeoRavenScreen gui) {
        return gui == foreground;
    }

    public static int backgroundColor(int color) {
        return color & 0xFFFFFF | Math.round((color >>> 24) * backgroundAlpha) << 24;
    }

    private static void drawForeground(NeoRavenScreen gui, int mouseX, int mouseY, float partialTicks) {
        NeoRavenScreen previous = foreground;
        foreground = gui;
        try {
            ForgeHooksClient.drawScreen(gui, mouseX, mouseY, partialTicks);
        } finally {
            foreground = previous;
        }
    }

    private static void drawScaled(NeoRavenScreen gui, int mouseX, int mouseY, float partialTicks) {
        LegacyGL.pushMatrix();
        try {
            LegacyGL.translate(gui.width / 2.0F, gui.height / 2.0F, 0.0F);
            LegacyGL.scale(scale, scale, 1.0F);
            LegacyGL.translate(-gui.width / 2.0F, -gui.height / 2.0F, 0.0F);
            drawForeground(gui, mouseX, mouseY, partialTicks);
        } finally {
            LegacyGL.popMatrix();
        }
    }

    private static void drawFaded(NeoRavenScreen gui, int mouseX, int mouseY, float partialTicks, float alpha) {
        Minecraft mc = Minecraft.getInstance();
        int previous = GL11.glGetInteger(0x8CA6);
        VIEWPORT.clear();
        GL11.glGetInteger(GL11.GL_VIEWPORT, VIEWPORT);
        int vx = VIEWPORT.get(0), vy = VIEWPORT.get(1), vw = VIEWPORT.get(2), vh = VIEWPORT.get(3);
        boolean ready = false;
        try {
            try {
                if (target == null) {
                    target = new LegacyFramebuffer(mc.getWindow().getWidth(), mc.getWindow().getHeight(), true);
                    target.setFramebufferColor(0, 0, 0, 0);
                } else if (target.getWindow().getWidth() != mc.getWindow().getWidth() || target.getWindow().getHeight() != mc.getWindow().getHeight()) {
                    target.createBindFramebuffer(mc.getWindow().getWidth(), mc.getWindow().getHeight());
                }
                target.framebufferClear();
                target.bindFramebuffer(true);
                ready = true;
            } catch (Throwable error) {
                targetFailed = true;
                System.err.println("[onyx] GUI animation fell back to scaling: " + error);
                if (target != null) {
                    target.deleteFramebuffer();
                    target = null;
                }
            }
            if (ready) drawForeground(gui, mouseX, mouseY, partialTicks);
        } finally {
            OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, previous);
            LegacyGL.viewport(vx, vy, vw, vh);
        }
        if (!ready) {
            // The failed target has already been unbound before trying the direct path.
            drawScaled(gui, mouseX, mouseY, partialTicks);
            return;
        }
        composite(gui.width, gui.height, alpha);
    }

    private static void composite(int width, int height, float alpha) {
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean alphaTest = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean texture = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        int bound = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int srcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
        int dstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        int dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        LegacyGL.pushMatrix();
        try {
            LegacyGL.disableLighting();
            LegacyGL.disableDepth();
            LegacyGL.disableAlpha();
            LegacyGL.enableTexture2D();
            LegacyGL.enableBlend();
            // GUI draws into a transparent target, so its RGB is already premultiplied by alpha.
            LegacyGL.tryBlendFuncSeparate(1, 771, 1, 771);
            LegacyGL.bindTexture(target.framebufferTexture);
            LegacyGL.color(alpha, alpha, alpha, alpha);
            float x = width * (1.0F - scale) / 2.0F;
            float y = height * (1.0F - scale) / 2.0F;
            float u = (float) target.getWindow().getWidth() / target.framebufferTextureWidth;
            float v = (float) target.getWindow().getHeight() / target.framebufferTextureHeight;
            GL11.glBegin(GL11.GL_QUADS);
            GL11.glTexCoord2f(0, v);
            GL11.glVertex2f(x, y);
            GL11.glTexCoord2f(0, 0);
            GL11.glVertex2f(x, height - y);
            GL11.glTexCoord2f(u, 0);
            GL11.glVertex2f(width - x, height - y);
            GL11.glTexCoord2f(u, v);
            GL11.glVertex2f(width - x, y);
            GL11.glEnd();
        } finally {
            LegacyGL.popMatrix();
            LegacyGL.bindTexture(bound);
            LegacyGL.tryBlendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
            if (!blend) LegacyGL.disableBlend();
            if (!texture) LegacyGL.disableTexture2D();
            if (depth) LegacyGL.enableDepth();
            if (alphaTest) LegacyGL.enableAlpha();
            if (lighting) LegacyGL.enableLighting();
            LegacyGL.color(1, 1, 1, 1);
        }
    }

    private static float inputScale(NeoRavenScreen gui) {
        return gui == screen && CustomGuiModule.animatesScreens() && supported(gui) ? Math.max(0.01F, scale) : 1.0F;
    }

    public static int mouseX(NeoRavenScreen gui, int x) {
        return Math.round((x - gui.width / 2.0F) / inputScale(gui) + gui.width / 2.0F);
    }

    public static int mouseY(NeoRavenScreen gui, int y) {
        return Math.round((y - gui.height / 2.0F) / inputScale(gui) + gui.height / 2.0F);
    }

}
