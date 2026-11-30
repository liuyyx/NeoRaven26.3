package xyz.daikirai.compat;

public final class GLContext {
    private static final Capabilities CAPABILITIES = new Capabilities();

    private GLContext() {
    }

    public static Capabilities getCapabilities() {
        return CAPABILITIES;
    }

    public static final class Capabilities {
        private static final boolean OPENGL = xyz.daikirai.compat.gl.OpenGlHelper.isOpenGlBackend();
        public final boolean OpenGL14 = OPENGL;
        public final boolean OpenGL20 = OPENGL;
        public final boolean OpenGL30 = OPENGL;
        public final boolean GL_ARB_framebuffer_object = OPENGL;
        public final boolean GL_EXT_blend_minmax = OPENGL;
        public final boolean GL_EXT_texture_filter_anisotropic = OPENGL;
    }
}
