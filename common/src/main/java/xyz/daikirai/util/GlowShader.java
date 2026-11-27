package xyz.daikirai.util;

import net.minecraft.client.Minecraft;
import xyz.daikirai.compat.gl.LegacyGL;
import xyz.daikirai.compat.LegacyFramebuffer;
import xyz.daikirai.compat.gl.GL11;

import java.util.ArrayList;
import java.util.List;

public class GlowShader {
    private static final Minecraft mc = Minecraft.getInstance();
    private static GlowShader instance;

    private int iterations;
    private final Shader down;
    private final Shader up;
    private LegacyFramebuffer capture = new LegacyFramebuffer(1, 1, false);
    private LegacyFramebuffer first = new LegacyFramebuffer(1, 1, true);
    private final List<LegacyFramebuffer> buffers = new ArrayList<LegacyFramebuffer>();

    public static GlowShader get() {
        if (instance == null) {
            instance = new GlowShader();
        }
        return instance;
    }

    public GlowShader() {
        this.up = new Shader(ShaderSources.KAWASE_BLOOM_UP);
        this.down = new Shader(ShaderSources.KAWASE_BLOOM_DOWN);
    }

    public void render(int n, float f) {
        int i;
        this.capture.unbindFramebuffer();
        if (n <= 0 || f <= 0.0f) {
            xyz.daikirai.compat.LegacyFramebuffer.main(mc).bindFramebuffer(true);
            return;
        }
        if (this.iterations != n || this.first.getWindow().getWidth() != mc.getWindow().getWidth() || this.first.getWindow().getHeight() != mc.getWindow().getHeight()) {
            this.setup(n);
            this.iterations = n;
        }
        LegacyGL.enableAlpha();
        LegacyGL.alphaFunc(516, 0.0f);
        LegacyGL.enableBlend();
        LegacyGL.blendFunc(1, 1);
        GL11.glClearColor(0.0f, 0.0f, 0.0f, 0.0f);
        this.pass(this.buffers.get(1), this.capture.framebufferTexture, this.down, f);
        for (i = 1; i < n; ++i) {
            this.pass(this.buffers.get(i + 1), this.buffers.get(i).framebufferTexture, this.down, f);
        }
        for (i = n; i > 1; --i) {
            this.pass(this.buffers.get(i - 1), this.buffers.get(i).framebufferTexture, this.up, f);
        }
        LegacyFramebuffer fb = this.buffers.get(0);
        fb.framebufferClear();
        fb.bindFramebuffer(false);
        this.up.use();
        this.up.uniformf("offset", f, f);
        this.up.uniformi("inTexture", 0);
        this.up.uniformi("check", 1);
        this.up.uniformi("textureToCheck", 16);
        this.up.uniformf("halfpixel", 1.0f / (float) fb.getWindow().getWidth(), 1.0f / (float) fb.getWindow().getHeight());
        this.up.uniformf("iResolution", fb.getWindow().getWidth(), fb.getWindow().getHeight());
        LegacyGL.setActiveTexture(34000);
        GL11.glBindTexture(3553, this.capture.framebufferTexture);
        LegacyGL.setActiveTexture(33984);
        GL11.glBindTexture(3553, this.buffers.get(1).framebufferTexture);
        RenderUtils.screenQuad();
        this.up.stop();
        LegacyGL.clearColor(0.0f, 0.0f, 0.0f, 0.0f);
        xyz.daikirai.compat.LegacyFramebuffer.main(mc).bindFramebuffer(false);
        GL11.glBindTexture(3553, this.buffers.get(0).framebufferTexture);
        LegacyGL.enableAlpha();
        LegacyGL.alphaFunc(516, 0.0f);
        LegacyGL.enableBlend();
        LegacyGL.blendFunc(770, 771);
        RenderUtils.screenQuad();
        LegacyGL.bindTexture(0);
        LegacyGL.enableAlpha();
        LegacyGL.alphaFunc(516, 0.0f);
        LegacyGL.enableBlend();
        LegacyGL.blendFunc(770, 771);
    }

    private LegacyFramebuffer resize(LegacyFramebuffer fb, boolean depth) {
        if (fb == null || fb.getWindow().getWidth() != mc.getWindow().getWidth() || fb.getWindow().getHeight() != mc.getWindow().getHeight()) {
            if (fb != null) {
                fb.deleteFramebuffer();
            }
            return new LegacyFramebuffer(mc.getWindow().getWidth(), mc.getWindow().getHeight(), depth);
        }
        return fb;
    }

    private void setup(float f) {
        for (LegacyFramebuffer fb : this.buffers) {
            fb.deleteFramebuffer();
        }
        this.buffers.clear();
        this.first = this.resize(null, true);
        this.buffers.add(this.first);
        int n = 1;
        while ((float) n <= f) {
            LegacyFramebuffer fb = new LegacyFramebuffer((int) ((double) mc.getWindow().getWidth() / Math.pow(2.0, n)), (int) ((double) mc.getWindow().getHeight() / Math.pow(2.0, n)), true);
            fb.setFramebufferFilter(9729);
            LegacyGL.bindTexture(fb.framebufferTexture);
            GL11.glTexParameteri(3553, 10242, 33648);
            GL11.glTexParameteri(3553, 10243, 33648);
            LegacyGL.bindTexture(0);
            this.buffers.add(fb);
            ++n;
        }
    }

    private void pass(LegacyFramebuffer fb, int texture, Shader shader, float f) {
        fb.framebufferClear();
        fb.bindFramebuffer(false);
        shader.use();
        GL11.glBindTexture(3553, texture);
        shader.uniformf("offset", f, f);
        shader.uniformi("inTexture", 0);
        shader.uniformi("check", 0);
        shader.uniformf("halfpixel", 1.0f / (float) fb.getWindow().getWidth(), 1.0f / (float) fb.getWindow().getHeight());
        shader.uniformf("iResolution", fb.getWindow().getWidth(), fb.getWindow().getHeight());
        RenderUtils.screenQuad();
        shader.stop();
    }

    public void startCapture() {
        this.capture = this.resize(this.capture, false);
        this.capture.framebufferClear();
        this.capture.bindFramebuffer(false);
    }

    public void render(LegacyFramebuffer fb, int n, float f) {
        LegacyFramebuffer saved = this.capture;
        this.capture = fb;
        try {
            this.render(n, f);
        } finally {
            this.capture = saved;
        }
    }
}
