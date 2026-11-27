package xyz.daikirai.module.render;

import xyz.daikirai.compat.LegacyFramebuffer;
import xyz.daikirai.compat.LegacyPos;

import java.io.InputStream;
import java.util.Scanner;
import xyz.daikirai.compat.gl.OpenGlHelper;
import net.minecraft.core.BlockPos;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.EventPriority;
import xyz.daikirai.compat.SubscribeEvent;
import org.lwjgl.opengl.GL30;
import xyz.daikirai.module.*;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.compat.gl.GL11;
import static xyz.daikirai.compat.gl.GL11.*;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;

public final class CinematicModule extends Module {
    private int program, color, depth, width, height;
    private int scene, geometry, pixel, controls;
    private boolean highQuality;
    private SliderSetting quality, ao, bloom, lens, adaptation;
    private long previous;
    private float exposure;
    private Object world;

    public CinematicModule(int key) { super("Cinematic", Category.render, key); }

    @Override public void link() {
        quality = setting("Quality");
        ao = setting("Ambient occlusion");
        bloom = setting("Bloom");
        lens = setting("Lens distortion");
        adaptation = setting("Eye adaptation");
    }

    private SliderSetting setting(String name) {
        return (SliderSetting) ModuleManager.setting(this, name);
    }

    private int shader(int type, String source) {
        int id = OpenGlHelper.glCreateShader(type);
        OpenGlHelper.glShaderSource(id, source);
        OpenGlHelper.glCompileShader(id);
        if (OpenGlHelper.glGetShaderi(id, OpenGlHelper.GL_COMPILE_STATUS) == 0) {
            String error = OpenGlHelper.glGetShaderInfoLog(id, 4096);
            OpenGlHelper.glDeleteShader(id);
            throw new IllegalStateException(error);
        }
        return id;
    }

    private void init(boolean high) {
        highQuality = high;
        String file = high ? "cinematic-high.frag" : "cinematic.frag";
        try (InputStream input = getClass().getResourceAsStream("/assets/clickgui/shaders/" + file);
             Scanner reader = new Scanner(input, "UTF-8")) {
            program = OpenGlHelper.glCreateProgram();
            int vertex = shader(OpenGlHelper.GL_VERTEX_SHADER, "#version 120\nvarying vec2 uv; varying vec4 projection; void main(){projection=vec4(gl_ProjectionMatrix[0][0],gl_ProjectionMatrix[1][1],gl_ProjectionMatrix[2][2],gl_ProjectionMatrix[3][2]);gl_Position=gl_Vertex;uv=gl_Vertex.xy*.5+.5;}");
            OpenGlHelper.glAttachShader(program, vertex);
            OpenGlHelper.glDeleteShader(vertex);
            int fragment = shader(OpenGlHelper.GL_FRAGMENT_SHADER, reader.useDelimiter("\\A").next());
            OpenGlHelper.glAttachShader(program, fragment);
            OpenGlHelper.glDeleteShader(fragment);
            OpenGlHelper.glLinkProgram(program);
            if (OpenGlHelper.glGetProgrami(program, OpenGlHelper.GL_LINK_STATUS) == 0)
                throw new IllegalStateException(OpenGlHelper.glGetProgramInfoLog(program,4096));
            scene = OpenGlHelper.glGetUniformLocation(program,"scene");
            geometry = OpenGlHelper.glGetUniformLocation(program,"geometry");
            pixel = OpenGlHelper.glGetUniformLocation(program,"pixel");
            controls = OpenGlHelper.glGetUniformLocation(program,"controls");
            color = glGenTextures();
            depth = glGenTextures();
        } catch (Exception ex) { throw new IllegalStateException("Cinematic initialization failed", ex); }
    }

    private void capture(int unit, int texture, int format, int filter, boolean resize) {
        GL13.glActiveTexture(unit);
        glBindTexture(GL11.GL_TEXTURE_2D, texture);
        if (resize) {
            glTexParameteri(GL11.GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, filter);
            glTexParameteri(GL11.GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, filter);
            glTexParameteri(GL11.GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            glTexParameteri(GL11.GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            glCopyTexImage2D(GL11.GL_TEXTURE_2D,0,format,0,0,width,height,0);
        } else glCopyTexSubImage2D(GL11.GL_TEXTURE_2D,0,0,0,0,0,width,height);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void render(RenderWorldLastEvent event) {
        if (mc.player == null || !OpenGlHelper.isFramebufferEnabled()
                || !org.lwjgl.opengl.GL.getCapabilities().OpenGL20 || false
                || glGetInteger(0x8CA6) != xyz.daikirai.compat.LegacyFramebuffer.main(mc).framebufferObject) return;
        int oldProgram = glGetInteger(0x8B8D);
        int oldUnit = glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        glPushAttrib(GL_ENABLE_BIT | GL_TEXTURE_BIT | GL_DEPTH_BUFFER_BIT | GL_COLOR_BUFFER_BIT);
        try {
            boolean high = quality.getInput() >= 1;
            if (program != 0 && high != highQuality) onDisable();
            if (program == 0) init(high);
            boolean resize = width != mc.getWindow().getWidth() || height != mc.getWindow().getHeight();
            width = mc.getWindow().getWidth();
            height = mc.getWindow().getHeight();
            capture(GL13.GL_TEXTURE0,color,org.lwjgl.opengl.GL11.GL_RGB8,org.lwjgl.opengl.GL11.GL_LINEAR,resize);
            if (highQuality && bloom.getInput() > 0) {
                glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 5);
                glTexParameteri(GL11.GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, org.lwjgl.opengl.GL11.GL_LINEAR_MIPMAP_LINEAR);
                if (org.lwjgl.opengl.GL.getCapabilities().OpenGL30) GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
                else if (org.lwjgl.opengl.GL.getCapabilities().GL_ARB_framebuffer_object)
                    GL11.glGenerateMipmap(GL11.GL_TEXTURE_2D);
                else GL11.glGenerateMipmap(GL11.GL_TEXTURE_2D);
            }
            capture(GL13.GL_TEXTURE1,depth,GL14.GL_DEPTH_COMPONENT24,GL_NEAREST,resize);
            long now = System.nanoTime();
            float light = mc.level.getLightLevelDependentMagicValue(xyz.daikirai.compat.LegacyPos.of(mc.player.getX(), mc.player.getY() + xyz.daikirai.compat.LegacyEntity.eyeHeight(mc.player), mc.player.getZ()));
            float target = 1.30f - 0.42f * light;
            if (world != mc.level) exposure = target;
            else exposure += (target-exposure)*(1-Math.exp(-Math.min(.2,(now-previous)*1e-9)
                    * (target < exposure ? 3.0 : 1.1)));
            world = mc.level;
            previous = now;
            OpenGlHelper.glUseProgram(program);
            OpenGlHelper.glUniform1i(scene,0);
            OpenGlHelper.glUniform1i(geometry,1);
            OpenGlHelper.glUniform2f(pixel,1f/width,1f/height);
            OpenGlHelper.glUniform4f(controls,(float)ao.getInput(),(float)bloom.getInput(),(float)lens.getInput(),
                    1f+(exposure-1f)*(float)adaptation.getInput());
            glDisable(GL_DEPTH_TEST);
            glDisable(GL_ALPHA_TEST);
            glDisable(GL_BLEND);
            glDisable(GL_CULL_FACE);
            glDepthMask(false);
            glBegin(GL_TRIANGLES);
            glVertex2f(-1,-1); glVertex2f(3,-1); glVertex2f(-1,3);
            glEnd();
        } catch (RuntimeException ex) {
            org.apache.logging.log4j.LogManager.getLogger("Cinematic").error("Post processing failed", ex);
            disable();
        } finally {
            OpenGlHelper.glUseProgram(oldProgram);
            glPopAttrib();
            GL13.glActiveTexture(oldUnit);
        }
    }

    @Override public void onDisable() {
        if (program != 0) OpenGlHelper.glDeleteProgram(program);
        if (color != 0) glDeleteTextures(color);
        if (depth != 0) glDeleteTextures(depth);
        program = color = depth = width = height = 0;
        world = null;
    }
}