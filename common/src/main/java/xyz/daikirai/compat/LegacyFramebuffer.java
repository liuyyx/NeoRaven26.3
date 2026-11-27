package xyz.daikirai.compat;

import net.minecraft.client.Minecraft;

/** Legacy GL framebuffer facade; RenderPearl target-backed effects replace this in the render phase. */
public class LegacyFramebuffer {
    public int width;
    public int height;
    public int framebufferTexture;
    public int framebufferObject;
    public int framebufferTextureWidth;
    public int framebufferTextureHeight;
    public int framebufferWidth;
    public int framebufferHeight;
    public int viewWidth;
    public int viewHeight;

    public LegacyFramebuffer(int width, int height, boolean useDepth) {
        create(width, height, useDepth);
    }

    public static LegacyFramebuffer main(Minecraft minecraft) {
        return new LegacyFramebuffer(minecraft.getWindow().getWidth(), minecraft.getWindow().getHeight(), true);
    }

    public void create(int width, int height, boolean useDepth) {
        this.width = width;
        this.height = height;
        this.framebufferTextureWidth = width;
        this.framebufferTextureHeight = height;
        this.framebufferWidth = width;
        this.framebufferHeight = height;
        this.viewWidth = width;
        this.viewHeight = height;
    }

    public void createBuffers(int width, int height, boolean useDepth) {
        create(width, height, useDepth);
    }

    public void resize(int width, int height, boolean useDepth) {
        create(width, height, useDepth);
    }

    public void setFramebufferColor(float red, float green, float blue, float alpha) {
    }

    public void createBindFramebuffer(int width, int height) {
        create(width, height, true);
    }

    public void unbindFramebuffer() {
    }

    public void bindFramebuffer(boolean viewport) {
    }

    public boolean isStencilEnabled() {
        return false;
    }

    public void enableStencil() {
    }

    public void setFramebufferFilter(int filter) {
    }

    public void framebufferClear() {
    }

    public void deleteFramebuffer() {
    }

    public LegacyWindow getWindow() {
        return new LegacyWindow();
    }

    public final class LegacyWindow {
        public int getWidth() {
            return width;
        }

        public int getHeight() {
            return height;
        }
    }
}
