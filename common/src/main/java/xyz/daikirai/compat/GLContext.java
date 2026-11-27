package xyz.daikirai.compat;

public final class GLContext {
    private static final Capabilities CAPABILITIES = new Capabilities();

    private GLContext() {
    }

    public static Capabilities getCapabilities() {
        return CAPABILITIES;
    }

    public static final class Capabilities {
        public final boolean OpenGL14 = true;
        public final boolean OpenGL20 = true;
        public final boolean OpenGL30 = true;
        public final boolean GL_ARB_framebuffer_object = true;
        public final boolean GL_EXT_blend_minmax = true;
        public final boolean GL_EXT_texture_filter_anisotropic = true;
    }
}
