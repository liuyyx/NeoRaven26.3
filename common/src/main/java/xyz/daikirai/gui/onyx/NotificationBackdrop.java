package xyz.daikirai.gui.onyx;

import net.minecraft.client.Minecraft;
import xyz.daikirai.compat.gl.LegacyGL;
import xyz.daikirai.compat.gl.OpenGlHelper;
import xyz.daikirai.compat.LegacyFramebuffer;
import xyz.daikirai.compat.Display;
import xyz.daikirai.compat.gl.GL11;
import org.lwjgl.opengl.GL12;
import xyz.daikirai.gui.onyx.render.Blur;
import xyz.daikirai.gui.onyx.render.Shader;
import xyz.daikirai.gui.onyx.render.UI;

/** Cached wallpaper textures for the notification shade and its glass cards. */
final class NotificationBackdrop {
    private static Shader blur;
    private LegacyFramebuffer background, horizontal, blurred;
    private boolean ready;
    private int updates;

    static void warmup() {
        if (blur == null) blur = Shader.load("box_blur");
    }

    boolean ready() { return ready; }

    boolean resize() {
        if (!xyz.daikirai.compat.LegacyRender.isVisible()) return false;
        Minecraft mc = Minecraft.getInstance();
        if (background != null && background.getWindow().getWidth() == mc.getWindow().getWidth()
                && background.getWindow().getHeight() == mc.getWindow().getHeight()) return false;
        dispose(); warmup();
        if (!OpenGlHelper.isFramebufferEnabled()) return true;
        background = target(mc.getWindow().getWidth(), mc.getWindow().getHeight());
        horizontal = target(Math.max(1, mc.getWindow().getWidth() / 2), Math.max(1, mc.getWindow().getHeight() / 2));
        blurred = target(horizontal.getWindow().getWidth(), horizontal.getWindow().getHeight());
        xyz.daikirai.compat.LegacyFramebuffer.main(mc).bindFramebuffer(true);
        return true;
    }

    private LegacyFramebuffer target(int width, int height) {
        LegacyFramebuffer result = new LegacyFramebuffer(width, height, false);
        result.setFramebufferFilter(GL11.GL_LINEAR);
        LegacyGL.bindTexture(result.framebufferTexture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        LegacyGL.bindTexture(0);
        return result;
    }

    void capture(Runnable draw) {
        if (background == null || !xyz.daikirai.compat.LegacyRender.isVisible()) return;
        Minecraft mc = Minecraft.getInstance();
        try {
            background.bindFramebuffer(true);
            xyz.daikirai.compat.LegacyRender.setupOverlayRendering();
            draw.run();
            if (blur.valid()) {
                pass(background, horizontal, 1, 0);
                pass(horizontal, blurred, 0, 1);
                for (int round = 0; round < 2; round++) {
                    pass(blurred, horizontal, 1, 0);
                    pass(horizontal, blurred, 0, 1);
                }
            }
            updates++; ready = true;
        } finally {
            xyz.daikirai.compat.LegacyFramebuffer.main(mc).bindFramebuffer(true);
            xyz.daikirai.compat.LegacyRender.setupOverlayRendering();
            LegacyGL.color(1, 1, 1, 1);
        }
    }

    private void pass(LegacyFramebuffer source, LegacyFramebuffer target, float dx, float dy) {
        target.bindFramebuffer(true);
        LegacyGL.matrixMode(GL11.GL_PROJECTION); LegacyGL.loadIdentity();
        GL11.glOrtho(0, 1, 0, 1, -1, 1);
        LegacyGL.matrixMode(GL11.GL_MODELVIEW); LegacyGL.loadIdentity();
        LegacyGL.disableBlend(); LegacyGL.disableAlpha(); LegacyGL.disableDepth();
        boolean culling = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        LegacyGL.disableCull();
        LegacyGL.setActiveTexture(OpenGlHelper.defaultTexUnit);
        LegacyGL.enableTexture2D(); LegacyGL.bindTexture(source.framebufferTexture);
        blur.use(); blur.uniform1i("Sampler0", 0);
        blur.uniform2f("uResolution", source.getWindow().getWidth(), source.getWindow().getHeight());
        blur.uniform2f("uBlurDir", dx, dy); blur.uniform1f("uRadius", Blur.samplingRadius());
        LegacyGL.color(1, 1, 1, 1);
        quad(0, 0, 1, 1, false);
        Shader.unbind();
        if (culling) LegacyGL.enableCull();
    }

    void draw(UI ui, float width, float height, int tint, float offset) {
        if (!ready) return;
        LegacyGL.setActiveTexture(OpenGlHelper.defaultTexUnit);
        LegacyGL.enableTexture2D(); LegacyGL.bindTexture(background.framebufferTexture);
        LegacyGL.color(1, 1, 1, 1);
        // Menu wallpapers can leave their final scrim alpha in the target; the shade itself is opaque.
        LegacyGL.disableBlend();
        quad(0, 0, width, height, true);
        LegacyGL.enableBlend();
        LegacyGL.tryBlendFuncSeparate(770, 771, 1, 771);
        LegacyGL.disableTexture2D();
        glass(ui, 0, 0, width, height, 0, tint, offset);
    }

    boolean glass(UI ui, float x, float y, float width, float height, float radius, int tint, float offset) {
        return ready && blur.valid()
                && ui.glass(x, y, width, height, radius, blurred.framebufferTexture, offset, tint, 0.55F);
    }

    private static void quad(float x, float y, float w, float h, boolean flip) {
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0, flip ? 1 : 0); GL11.glVertex2f(x, y);
        GL11.glTexCoord2f(0, flip ? 0 : 1); GL11.glVertex2f(x, y + h);
        GL11.glTexCoord2f(1, flip ? 0 : 1); GL11.glVertex2f(x + w, y + h);
        GL11.glTexCoord2f(1, flip ? 1 : 0); GL11.glVertex2f(x + w, y);
        GL11.glEnd();
    }

    void dispose() {
        if (background != null) background.deleteFramebuffer();
        if (horizontal != null) horizontal.deleteFramebuffer();
        if (blurred != null) blurred.deleteFramebuffer();
        background = horizontal = blurred = null; ready = false;
    }
}
