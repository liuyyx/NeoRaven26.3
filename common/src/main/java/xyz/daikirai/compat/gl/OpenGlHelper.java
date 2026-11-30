package xyz.daikirai.compat.gl;

import xyz.daikirai.compat.gl.LegacyGL;

import com.mojang.blaze3d.systems.RenderSystem;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/** Compatibility surface for the legacy shader/FBO helpers. */
public final class OpenGlHelper {
    public static final int defaultTexUnit = 33984;
    public static final int lightmapTexUnit = 33985;
    public static final boolean framebufferSupported = true;
    public static final boolean shadersSupported = isOpenGlBackend();

    public static final int GL_FRAGMENT_SHADER = GL20.GL_FRAGMENT_SHADER;
    public static final int GL_VERTEX_SHADER = GL20.GL_VERTEX_SHADER;
    public static final int GL_COMPILE_STATUS = GL20.GL_COMPILE_STATUS;
    public static final int GL_LINK_STATUS = GL20.GL_LINK_STATUS;
    public static final int GL_FRAMEBUFFER = GL30.GL_FRAMEBUFFER;
    public static final int GL_RENDERBUFFER = GL30.GL_RENDERBUFFER;
    public static final int GL_COLOR_ATTACHMENT0 = GL30.GL_COLOR_ATTACHMENT0;
    public static final int GL_DEPTH_ATTACHMENT = GL30.GL_DEPTH_ATTACHMENT;
    public static final int GL_FRAMEBUFFER_COMPLETE = GL30.GL_FRAMEBUFFER_COMPLETE;

    private OpenGlHelper() {
    }

    /** True only when RenderPearl selected the OpenGL backend; raw GL calls are invalid on Vulkan. */
    public static boolean isOpenGlBackend() {
        try {
            return "OpenGL".equals(RenderSystem.getDevice().getDeviceInfo().backendName());
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static void setActiveTexture(int texture) { LegacyGL.setActiveTexture(texture); }
    public static void setLightmapTextureCoords(int unit, float x, float y) { }
    public static boolean isFramebufferEnabled() { return true; }
    public static void glBlendFunc(int src, int dst) { LegacyGL.blendFunc(src, dst); }
    public static void glBlendFunc(int src, int dst, int srcAlpha, int dstAlpha) {
        if (!shadersSupported) {
            LegacyGL.blendFunc(src, dst);
            return;
        }
        org.lwjgl.opengl.GL14.glBlendFuncSeparate(src, dst, srcAlpha, dstAlpha);
    }

    public static int glCreateShader(int type) { return GL20.glCreateShader(type); }
    public static void glShaderSource(int shader, CharSequence source) { GL20.glShaderSource(shader, source); }
    public static void glCompileShader(int shader) { GL20.glCompileShader(shader); }
    public static int glGetShaderi(int shader, int pname) { return GL20.glGetShaderi(shader, pname); }
    public static String glGetShaderInfoLog(int shader, int maxLength) { return GL20.glGetShaderInfoLog(shader, maxLength); }
    public static void glDeleteShader(int shader) { GL20.glDeleteShader(shader); }
    public static int glCreateProgram() { return GL20.glCreateProgram(); }
    public static void glAttachShader(int program, int shader) { GL20.glAttachShader(program, shader); }
    public static void glLinkProgram(int program) { GL20.glLinkProgram(program); }
    public static int glGetProgrami(int program, int pname) { return GL20.glGetProgrami(program, pname); }
    public static String glGetProgramInfoLog(int program, int maxLength) { return GL20.glGetProgramInfoLog(program, maxLength); }
    public static void glDeleteProgram(int program) { GL20.glDeleteProgram(program); }
    public static void glUseProgram(int program) { GL20.glUseProgram(program); }
    public static int glGetUniformLocation(int program, CharSequence name) { return GL20.glGetUniformLocation(program, name); }
    public static void glUniform1i(int location, int value) { GL20.glUniform1i(location, value); }
    public static void glUniform1f(int location, float value) { GL20.glUniform1f(location, value); }
    public static void glUniform2f(int location, float x, float y) { GL20.glUniform2f(location, x, y); }
    public static void glUniform3f(int location, float x, float y, float z) { GL20.glUniform3f(location, x, y, z); }
    public static void glUniform4f(int location, float x, float y, float z, float w) { GL20.glUniform4f(location, x, y, z, w); }
    public static void glUniform1(int location, IntBuffer values) { GL20.glUniform1iv(location, values); }
    public static void glUniform1(int location, FloatBuffer values) { GL20.glUniform1fv(location, values); }
    public static void glUniform2(int location, FloatBuffer values) { GL20.glUniform2fv(location, values); }
    public static void glUniform3(int location, FloatBuffer values) { GL20.glUniform3fv(location, values); }
    public static void glUniform4(int location, FloatBuffer values) { GL20.glUniform4fv(location, values); }

    public static int glGenFramebuffers() { return GL30.glGenFramebuffers(); }
    public static void glBindFramebuffer(int target, int framebuffer) { GL30.glBindFramebuffer(target, framebuffer); }
    public static void glDeleteFramebuffers(int framebuffer) { GL30.glDeleteFramebuffers(framebuffer); }
    public static int glCheckFramebufferStatus(int target) { return GL30.glCheckFramebufferStatus(target); }
    public static void glFramebufferTexture2D(int target, int attachment, int textureTarget, int texture, int level) {
        GL30.glFramebufferTexture2D(target, attachment, textureTarget, texture, level);
    }
    public static int glGenRenderbuffers() { return GL30.glGenRenderbuffers(); }
    public static void glBindRenderbuffer(int target, int renderbuffer) { GL30.glBindRenderbuffer(target, renderbuffer); }
    public static void glDeleteRenderbuffers(int renderbuffer) { GL30.glDeleteRenderbuffers(renderbuffer); }
    public static void glRenderbufferStorage(int target, int internalFormat, int width, int height) {
        GL30.glRenderbufferStorage(target, internalFormat, width, height);
    }
    public static void glFramebufferRenderbuffer(int target, int attachment, int renderbufferTarget, int renderbuffer) {
        GL30.glFramebufferRenderbuffer(target, attachment, renderbufferTarget, renderbuffer);
    }
}
