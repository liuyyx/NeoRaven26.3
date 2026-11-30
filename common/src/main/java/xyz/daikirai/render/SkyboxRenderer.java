package xyz.daikirai.render;

import net.minecraft.client.Minecraft;
import xyz.daikirai.compat.gl.LegacyGL;
import xyz.daikirai.compat.gl.OpenGlHelper;
import xyz.daikirai.compat.TextureUtil;
import xyz.daikirai.compat.LegacyFramebuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import org.lwjgl.BufferUtils;
import xyz.daikirai.compat.gl.GL11;
import xyz.daikirai.gui.onyx.render.Shader;
import xyz.daikirai.graphics.LuminRenderPipelines;
import xyz.daikirai.graphics.LuminRenderSystem;
import xyz.daikirai.graphics.immediate.LuminImmediateRenderer;
import com.mojang.blaze3d.pipeline.RenderTarget;
import xyz.daikirai.module.render.SkyboxModule;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

/**
 * Custom sky renderer ported from OpenOnyx's {@code render.Util6}.
 *
 * <p>26.3 draws the sky through {@link net.minecraft.client.renderer.SkyRenderer}. The primary path
 * here submits a fullscreen procedural pass through RenderPearl, so it works on Vulkan and OpenGL
 * alike; the cloud renderer is skipped while that pass is active. The legacy GL dome remains only
 * as a fallback for older drivers where the custom pipeline cannot be compiled.</p>
 */
public final class SkyboxRenderer {

    private static final float RADIUS = 16.0F;
    private static final int RINGS = 24;
    private static final int SEGMENTS = 48;
    /** GL_FRAMEBUFFER_BINDING. */
    private static final int FRAMEBUFFER_BINDING = 0x8CA6;

    private static final FloatBuffer MODELVIEW = BufferUtils.createFloatBuffer(16);

    private static Shader skyShader;
    private static Shader blitShader;
    private static boolean unavailable;
    private static boolean pearlUnavailable;
    private static LuminRenderSystem.LuminRenderTarget skyTarget;
    private static int dome = -1;
    private static final Matrix4f IDENTITY = new Matrix4f();
    private static final long START = System.nanoTime();

    private static int framebuffer = -1;
    private static int texture = -1;
    /** Texture bound on unit 0 when the sky pass started; restored when it ends. */
    private static int previousTexture;
    private static int width;
    private static int height;

    /** Frames the custom sky was actually drawn in (exposed for automated checks). */
    private static int frames;
    /** True after this frame's custom sky was submitted, so vanilla clouds can be skipped. */
    private static boolean activeFrame;

    private SkyboxRenderer() {
    }

    public static int frames() {
        return frames;
    }

    public static void reset() {
        frames = 0;
    }

    public static boolean available() {
        return !pearlUnavailable || (skyShader != null && skyShader.valid() && !unavailable);
    }

    public static boolean active() {
        return activeFrame;
    }

    private static float elapsed() {
        return (System.nanoTime() - START) / 1.0E9F;
    }

    /**
     * Draws the custom sky if the module asks for one.
     *
     * @return {@code true} when the vanilla sky must be skipped
     */
    public static boolean render(float partialTicks) {
        activeFrame = false;
        SkyboxModule module = SkyboxModule.instance;
        if (module == null || module.isEnabled() == false) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return false;
        }
        // The Nether draws no sky of its own, so there is nothing to replace there.
        if (xyz.daikirai.compat.LegacyWorld.dimensionId(mc.level) == -1) {
            return false;
        }
        if (renderPearl(module)) {
            frames++;
            activeFrame = true;
            return true;
        }
        // The legacy fallback below still uses GL calls. Vulkan has no GL context, so leave the
        // vanilla sky in place instead of touching function pointers that are not bound.
        if (LuminRenderSystem.IS_VULKAN_BACKEND) {
            return false;
        }
        if (unavailable) {
            return false;
        }
        if (skyShader == null) {
            skyShader = Shader.load("onyx_sky");
        }
        if (!skyShader.valid()) {
            unavailable = true;
            return false;
        }
        try {
            previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            LegacyFramebuffer target = xyz.daikirai.compat.LegacyFramebuffer.main(mc);
            float resolution = module.resolution();
            if (resolution < 0.999F && target != null
                    && OpenGlHelper.isFramebufferEnabled() && ensureTarget(target, resolution)) {
                renderScaled(module, target);
            } else {
                drawDome(module);
            }
            frames++;
            activeFrame = true;
            return true;
        } catch (Throwable t) {
            unavailable = true;
            release();
            System.err.println("[onyx] skybox unavailable: " + t);
            return false;
        }
    }

    // ------------------------------------------------------------------ //
    // RenderPearl fullscreen path
    // ------------------------------------------------------------------ //

    /**
     * Draws the sky as a fullscreen procedural pass. This is the 26.3 path: it works on both
     * Vulkan and OpenGL and does not depend on a current GL context. The legacy dome below stays
     * as a fallback for drivers where the custom pipeline cannot be compiled.
     */
    private static boolean renderPearl(SkyboxModule module) {
        if (pearlUnavailable) {
            return false;
        }
        try {
            if (LuminRenderSystem.resolveColorView() == null) {
                return false;
            }
            // Compile before cancelling the vanilla sky; otherwise a bad shader would leave the
            // frame with no sky at all.
            RenderSystem.getCompiledPipeline(LuminRenderPipelines.SKYBOX);
            int color = module.color();
            float r = (color >> 16 & 0xFF) / 255.0F;
            float g = (color >> 8 & 0xFF) / 255.0F;
            float b = (color & 0xFF) / 255.0F;
            float intensity = Math.min(1.0F, module.intensity() * 100.0F);
            float scale = Math.max(0.0F, Math.min(1.0F, module.scale() / 20.0F));
            float strikeChance = Math.max(0.0F, Math.min(1.0F, module.strikeChance()));
            float strikeGlow = Math.max(0.0F, Math.min(1.0F, module.strikeGlow() / 3.0F));
            float octaves = Math.max(0.0F, Math.min(1.0F, module.octaves() / 6.0F));
            // LuminImmediateRenderer converts ARGB to the ABGR vertex byte order, so the shader's
            // Color.r/g/b/a end up as the original B/G/R/A bytes respectively.
            int packed = (Math.round(octaves * 255.0F) << 24)
                    | (Math.round(strikeGlow * 255.0F) << 16)
                    | (Math.round(strikeChance * 255.0F) << 8)
                    | Math.round(scale * 255.0F);
            float packedPreset = module.preset() + module.strikeInterval() * 0.01F;
            LuminRenderSystem.LuminRenderTarget previous = LuminRenderSystem.getActiveTarget();
            float resolution = module.resolution();
            RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
            if (main == null || main.width <= 0 || main.height <= 0 || !main.hasDepth()) {
                return false;
            }
            int width = Math.max(1, Math.round(main.width * resolution));
            int height = Math.max(1, Math.round(main.height * resolution));
            if (skyTarget == null) {
                skyTarget = LuminRenderSystem.LuminRenderTarget.create("skybox", width, height);
            } else {
                skyTarget.resize(width, height);
            }
            LuminRenderSystem.setActiveTarget(skyTarget);
            skyTarget.clear();
            drawFullscreenSky(r, g, b, intensity, packed, packedPreset, module);
            LuminRenderSystem.setActiveTarget(previous);
            LuminImmediateRenderer.PosTexColorQuads blit = LuminImmediateRenderer.beginPosTexColorQuads(
                    LuminRenderPipelines.SKYBOX_BLIT, skyTarget.getIdentifier());
            blit.vertex(IDENTITY, -1.0F, -1.0F, 0.0F, 0.0F, 1.0F, 0xFFFFFFFF);
            blit.vertex(IDENTITY, 1.0F, -1.0F, 0.0F, 1.0F, 1.0F, 0xFFFFFFFF);
            blit.vertex(IDENTITY, 1.0F, 1.0F, 0.0F, 1.0F, 0.0F, 0xFFFFFFFF);
            blit.vertex(IDENTITY, -1.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0xFFFFFFFF);
            blit.end();
            return true;
        } catch (Throwable t) {
            pearlUnavailable = true;
            System.err.println("[onyx] RenderPearl skybox unavailable: " + t);
            return false;
        }
    }

    private static void drawFullscreenSky(float r, float g, float b, float intensity,
                                          int packed, float packedPreset, SkyboxModule module) {
        LuminImmediateRenderer.PosColorQuads quads = LuminImmediateRenderer.beginPosColorQuads(
                LuminRenderPipelines.SKYBOX,
                pass -> pass.setUniform("DynamicTransforms", LuminRenderSystem.writeTransform(
                        RenderSystem.getModelViewMatrixCopy(),
                        new Vector4f(r, g, b, intensity),
                        new Vector3f(elapsed(), packedPreset, module.animationSpeed()),
                        IDENTITY)));
        quads.vertex(IDENTITY, -1.0F, -1.0F, 0.0F, packed);
        quads.vertex(IDENTITY, 1.0F, -1.0F, 0.0F, packed);
        quads.vertex(IDENTITY, 1.0F, 1.0F, 0.0F, packed);
        quads.vertex(IDENTITY, -1.0F, 1.0F, 0.0F, packed);
        quads.end();
    }

    // ------------------------------------------------------------------ //
    // Drawing
    // ------------------------------------------------------------------ //

    private static void drawDome(SkyboxModule module) {
        LegacyGL.disableTexture2D();
        LegacyGL.disableLighting();
        LegacyGL.disableAlpha();
        LegacyGL.disableBlend();
        LegacyGL.disableFog();
        LegacyGL.disableCull();
        LegacyGL.depthMask(false);

        GL11.glPushMatrix();
        MODELVIEW.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MODELVIEW);
        MODELVIEW.rewind();
        MODELVIEW.put(12, 0.0F).put(13, 0.0F).put(14, 0.0F);
        MODELVIEW.rewind();
        GL11.glLoadMatrix(MODELVIEW);

        int color = module.color();
        skyShader.use();
        skyShader.uniform4f("uColorModulator",
                (color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F,
                elapsed());
        skyShader.uniform3f("uParams", module.octaves(), module.preset(), module.animationSpeed());
        skyShader.uniform4f("uKnobs", module.scale(), module.intensity(),
                module.strikeInterval(), module.strikeChance());
        skyShader.uniform1f("uStrikeGlow", module.strikeGlow());
        skyShader.uniform4f("uFogColor", 0.0F, 0.0F, 0.0F, 0.0F);

        if (dome == -1) {
            buildDome();
        }
        GL11.glCallList(dome);

        Shader.unbind();
        GL11.glPopMatrix();

        LegacyGL.enableCull();
        LegacyGL.depthMask(true);
        LegacyGL.enableFog();
        LegacyGL.enableAlpha();
        LegacyGL.enableTexture2D();
        LegacyGL.enableLighting();
        LegacyGL.resetColor();
        syncTextureUnit();
    }

    /**
     * Leaves the cached texture-2D state in step with the driver, and puts back the texture binding
     * the caller had.
     *
     * <p>Half of this file talks to GL directly, so the {@code LegacyGL} cache can end up
     * disagreeing with the real state; the next {@code disableTexture2D()} would then be skipped
     * and an untextured quad (the vanilla nameplate plate is one) would be filled with the last
     * bound texture — which is the sky that was just blitted.</p>
     */
    private static void syncTextureUnit() {
        LegacyGL.setActiveTexture(OpenGlHelper.defaultTexUnit);
        // Make cache and driver agree on "on"; the world pass expects texturing enabled here.
        LegacyGL.disableTexture2D();
        LegacyGL.enableTexture2D();
        if (previousTexture > 0) {
            LegacyGL.bindTexture(previousTexture);
        }
    }

    private static void buildDome() {
        dome = xyz.daikirai.compat.GLAllocation.generateDisplayLists(1);
        GL11.glNewList(dome, GL11.GL_COMPILE);
        GL11.glBegin(GL11.GL_TRIANGLES);
        for (int ring = 0; ring < RINGS; ring++) {
            float theta0 = (float) (Math.PI * ring / RINGS - Math.PI / 2.0);
            float theta1 = (float) (Math.PI * (ring + 1) / RINGS - Math.PI / 2.0);
            float y0 = (float) Math.sin(theta0);
            float r0 = (float) Math.cos(theta0);
            float y1 = (float) Math.sin(theta1);
            float r1 = (float) Math.cos(theta1);
            for (int segment = 0; segment < SEGMENTS; segment++) {
                float phi0 = (float) (Math.PI * 2.0 * segment / SEGMENTS);
                float phi1 = (float) (Math.PI * 2.0 * (segment + 1) / SEGMENTS);
                float c0 = (float) Math.cos(phi0);
                float s0 = (float) Math.sin(phi0);
                float c1 = (float) Math.cos(phi1);
                float s1 = (float) Math.sin(phi1);

                vertex(r0 * c0, y0, r0 * s0);
                vertex(r1 * c0, y1, r1 * s0);
                vertex(r1 * c1, y1, r1 * s1);

                vertex(r0 * c0, y0, r0 * s0);
                vertex(r1 * c1, y1, r1 * s1);
                vertex(r0 * c1, y0, r0 * s1);
            }
        }
        GL11.glEnd();
        GL11.glEndList();
    }

    private static void vertex(float x, float y, float z) {
        GL11.glVertex3f(x * RADIUS, y * RADIUS, z * RADIUS);
    }

    // ------------------------------------------------------------------ //
    // Quarter-resolution path
    // ------------------------------------------------------------------ //

    private static void renderScaled(SkyboxModule module, LegacyFramebuffer target) {
        int previous = GL11.glGetInteger(FRAMEBUFFER_BINDING);
        OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, framebuffer);
        LegacyGL.viewport(0, 0, width, height);
        drawDome(module);

        OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, target.framebufferObject);
        LegacyGL.viewport(0, 0, target.getWindow().getWidth(), target.getWindow().getHeight());
        blitSky();

        OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, previous);
        LegacyGL.viewport(0, 0, target.getWindow().getWidth(), target.getWindow().getHeight());
    }

    private static void blitSky() {
        if (blitShader == null) {
            blitShader = Shader.load("onyx_hand_blit", "onyx_post");
        }
        if (!blitShader.valid()) {
            return;
        }
        LegacyGL.matrixMode(GL11.GL_PROJECTION);
        LegacyGL.pushMatrix();
        LegacyGL.loadIdentity();
        GL11.glOrtho(0.0, 1.0, 0.0, 1.0, -1.0, 1.0);
        LegacyGL.matrixMode(GL11.GL_MODELVIEW);
        LegacyGL.pushMatrix();
        LegacyGL.loadIdentity();

        LegacyGL.disableAlpha();
        LegacyGL.disableDepth();
        LegacyGL.disableLighting();
        LegacyGL.disableFog();
        LegacyGL.depthMask(false);
        LegacyGL.enableTexture2D();
        LegacyGL.enableBlend();
        LegacyGL.tryBlendFuncSeparate(770, 771, 1, 771);
        LegacyGL.setActiveTexture(OpenGlHelper.defaultTexUnit);
        LegacyGL.bindTexture(texture);

        blitShader.use();
        blitShader.uniform1i("Sampler0", 0);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0.0F, 0.0F);
        GL11.glVertex2f(0.0F, 0.0F);
        GL11.glTexCoord2f(1.0F, 0.0F);
        GL11.glVertex2f(1.0F, 0.0F);
        GL11.glTexCoord2f(1.0F, 1.0F);
        GL11.glVertex2f(1.0F, 1.0F);
        GL11.glTexCoord2f(0.0F, 1.0F);
        GL11.glVertex2f(0.0F, 1.0F);
        GL11.glEnd();
        Shader.unbind();

        LegacyGL.matrixMode(GL11.GL_PROJECTION);
        LegacyGL.popMatrix();
        LegacyGL.matrixMode(GL11.GL_MODELVIEW);
        LegacyGL.popMatrix();

        LegacyGL.depthMask(true);
        LegacyGL.enableDepth();
        LegacyGL.enableAlpha();
        LegacyGL.enableFog();
        LegacyGL.resetColor();
        syncTextureUnit();
    }

    // ------------------------------------------------------------------ //
    // Offscreen target
    // ------------------------------------------------------------------ //

    private static boolean ensureTarget(LegacyFramebuffer target, float resolution) {
        int targetWidth = Math.max(1, Math.round(target.getWindow().getWidth() * resolution));
        int targetHeight = Math.max(1, Math.round(target.getWindow().getHeight() * resolution));
        if (framebuffer != -1 && width == targetWidth && height == targetHeight) {
            return true;
        }
        release();

        int previous = GL11.glGetInteger(FRAMEBUFFER_BINDING);
        try {
            texture = TextureUtil.glGenTextures();
            LegacyGL.bindTexture(texture);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, targetWidth, targetHeight, 0,
                    GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, 33071);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, 33071);

            int handle = OpenGlHelper.glGenFramebuffers();
            if (handle == -1) {
                release();
                return false;
            }
            OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, handle);
            OpenGlHelper.glFramebufferTexture2D(OpenGlHelper.GL_FRAMEBUFFER,
                    OpenGlHelper.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
            int status = OpenGlHelper.glCheckFramebufferStatus(OpenGlHelper.GL_FRAMEBUFFER);
            if (status != OpenGlHelper.GL_FRAMEBUFFER_COMPLETE) {
                OpenGlHelper.glDeleteFramebuffers(handle);
                release();
                return false;
            }
            framebuffer = handle;
            width = targetWidth;
            height = targetHeight;
            return true;
        } finally {
            OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, previous);
        }
    }

    private static void release() {
        if (framebuffer != -1) {
            OpenGlHelper.glDeleteFramebuffers(framebuffer);
            framebuffer = -1;
        }
        if (texture != -1) {
            TextureUtil.deleteTexture(texture);
            texture = -1;
        }
        width = 0;
        height = 0;
    }
}
