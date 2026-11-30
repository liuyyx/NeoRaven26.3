package xyz.daikirai.util;

import net.minecraft.client.Minecraft;
import xyz.daikirai.compat.gl.LegacyGL;
import xyz.daikirai.compat.LegacyFramebuffer;
import xyz.daikirai.compat.gl.GL11;
import xyz.daikirai.compat.gl.OpenGlHelper;
import org.lwjgl.opengl.GL13;

import java.util.ArrayList;
import java.util.List;

public class Blur {
    private static final Minecraft mc = Minecraft.getInstance();
    private static Blur instance;

    public LegacyFramebuffer first = new LegacyFramebuffer(1, 1, false);
    public List<LegacyFramebuffer> buffers = new ArrayList<LegacyFramebuffer>();
    public Shader up = new Shader(Shader.KAWASE_UP);
    public Shader down = new Shader(Shader.KAWASE_DOWN);
    public LegacyFramebuffer stencil = new LegacyFramebuffer(1, 1, true);
    public int iterations;

    public static boolean supported() {
        return OpenGlHelper.shadersSupported;
    }

    public static Blur get() {
        if (instance == null) {
            instance = new Blur();
        }
        return instance;
    }

    public void setup(float n) {
        if (!supported()) return;
        for (LegacyFramebuffer fb : this.buffers) {
            fb.deleteFramebuffer();
        }
        this.buffers.clear();
        this.first = this.resize(null, false);
        this.buffers.add(this.first);
        for (int i = 1; (float) i <= n; ++i) {
            LegacyFramebuffer fb = new LegacyFramebuffer((int) ((double) mc.getWindow().getWidth() / Math.pow(2.0, i)), (int) ((double) mc.getWindow().getHeight() / Math.pow(2.0, i)), false);
            fb.setFramebufferFilter(9729);
            LegacyGL.bindTexture(fb.framebufferTexture);
            GL11.glTexParameteri(3553, 10242, 33648);
            GL11.glTexParameteri(3553, 10243, 33648);
            LegacyGL.bindTexture(0);
            this.buffers.add(fb);
        }
    }

    public LegacyFramebuffer resize(LegacyFramebuffer fb, boolean depth) {
        if (fb == null || fb.framebufferWidth != mc.getWindow().getWidth() || fb.framebufferHeight != mc.getWindow().getHeight()) {
            if (fb != null) {
                fb.deleteFramebuffer();
            }
            return new LegacyFramebuffer(mc.getWindow().getWidth(), mc.getWindow().getHeight(), depth);
        }
        return fb;
    }

    public void pass(LegacyFramebuffer fb, int texture, Shader shader, float offset) {
        if (!supported()) return;
        fb.framebufferClear();
        fb.bindFramebuffer(false);
        shader.use();
        GL11.glBindTexture(3553, texture);
        shader.uniformf("offset", offset, offset);
        shader.uniformi("inTexture", 0);
        shader.uniformi("check", 0);
        shader.uniformf("halfpixel", 1.0f / (float) fb.framebufferWidth, 1.0f / (float) fb.framebufferHeight);
        shader.uniformf("iResolution", fb.framebufferWidth, fb.framebufferHeight);
        RenderUtils.screenQuad();
        shader.stop();
    }

    public void startStencil() {
        if (!supported()) return;
        this.stencil = this.resize(this.stencil, false);
        this.stencil.framebufferClear();
        this.stencil.bindFramebuffer(false);
    }

    public void render(int n, float offset) {
        if (!supported()) return;
        int i;
        this.stencil.unbindFramebuffer();
        if (n <= 0 || offset <= 0.0f) {
            xyz.daikirai.compat.LegacyFramebuffer.main(mc).bindFramebuffer(true);
            return;
        }
        if (this.iterations != n || this.first.framebufferWidth != mc.getWindow().getWidth() || this.first.framebufferHeight != mc.getWindow().getHeight()) {
            this.setup(n);
            this.iterations = n;
        }
        this.pass(this.buffers.get(1), xyz.daikirai.compat.LegacyFramebuffer.main(mc).framebufferTexture, this.down, offset);
        for (i = 1; i < n; ++i) {
            this.pass(this.buffers.get(i + 1), this.buffers.get(i).framebufferTexture, this.down, offset);
        }
        for (i = n; i > 1; --i) {
            this.pass(this.buffers.get(i - 1), this.buffers.get(i).framebufferTexture, this.up, offset);
        }
        LegacyFramebuffer out = this.buffers.get(0);
        out.framebufferClear();
        out.bindFramebuffer(false);
        this.up.use();
        this.up.uniformf("offset", offset, offset);
        this.up.uniformi("inTexture", 0);
        this.up.uniformi("check", 1);
        this.up.uniformi("textureToCheck", 16);
        this.up.uniformf("halfpixel", 1.0f / (float) out.framebufferWidth, 1.0f / (float) out.framebufferHeight);
        this.up.uniformf("iResolution", out.framebufferWidth, out.framebufferHeight);
        GL13.glActiveTexture(34000);
        GL11.glBindTexture(3553, this.stencil.framebufferTexture);
        GL13.glActiveTexture(33984);
        GL11.glBindTexture(3553, this.buffers.get(1).framebufferTexture);
        RenderUtils.screenQuad();
        this.up.stop();
        xyz.daikirai.compat.LegacyFramebuffer.main(mc).bindFramebuffer(true);
        GL11.glBindTexture(3553, this.buffers.get(0).framebufferTexture);
        LegacyGL.enableAlpha();
        LegacyGL.alphaFunc(516, 0.0f);
        LegacyGL.enableBlend();
        LegacyGL.blendFunc(770, 771);
        RenderUtils.screenQuad();
        LegacyGL.bindTexture(0);
        LegacyGL.disableBlend();
    }
}
