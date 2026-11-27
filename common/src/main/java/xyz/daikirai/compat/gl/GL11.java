package xyz.daikirai.compat.gl;

import xyz.daikirai.compat.gl.LegacyGL;

import java.nio.ByteBuffer;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/** Signature-compatible GL11 entry point backed by LegacyGL and RenderPearl. */
public final class GL11 {
    public static final int GL_ALL_ATTRIB_BITS = org.lwjgl.opengl.GL11.GL_ALL_ATTRIB_BITS;
    public static final int GL_ALPHA = org.lwjgl.opengl.GL11.GL_ALPHA;
    public static final int GL_ALPHA_TEST = org.lwjgl.opengl.GL11.GL_ALPHA_TEST;
    public static final int GL_ALPHA_TEST_FUNC = org.lwjgl.opengl.GL11.GL_ALPHA_TEST_FUNC;
    public static final int GL_ALPHA_TEST_REF = org.lwjgl.opengl.GL11.GL_ALPHA_TEST_REF;
    public static final int GL_ALWAYS = org.lwjgl.opengl.GL11.GL_ALWAYS;
    public static final int GL_BACK = org.lwjgl.opengl.GL11.GL_BACK;
    public static final int GL_BLEND = org.lwjgl.opengl.GL11.GL_BLEND;
    public static final int GL_CLAMP = org.lwjgl.opengl.GL11.GL_CLAMP;
    public static final int GL_CLIENT_PIXEL_STORE_BIT = org.lwjgl.opengl.GL11.GL_CLIENT_PIXEL_STORE_BIT;
    public static final int GL_COLOR_BUFFER_BIT = org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT;
    public static final int GL_COLOR_CLEAR_VALUE = org.lwjgl.opengl.GL11.GL_COLOR_CLEAR_VALUE;
    public static final int GL_COLOR_LOGIC_OP = org.lwjgl.opengl.GL11.GL_COLOR_LOGIC_OP;
    public static final int GL_COLOR_MATERIAL = org.lwjgl.opengl.GL11.GL_COLOR_MATERIAL;
    public static final int GL_COLOR_WRITEMASK = org.lwjgl.opengl.GL11.GL_COLOR_WRITEMASK;
    public static final int GL_COMPILE = org.lwjgl.opengl.GL11.GL_COMPILE;
    public static final int GL_CULL_FACE = org.lwjgl.opengl.GL11.GL_CULL_FACE;
    public static final int GL_CURRENT_BIT = org.lwjgl.opengl.GL11.GL_CURRENT_BIT;
    public static final int GL_CURRENT_COLOR = org.lwjgl.opengl.GL11.GL_CURRENT_COLOR;
    public static final int GL_DEPTH_BITS = org.lwjgl.opengl.GL11.GL_DEPTH_BITS;
    public static final int GL_DEPTH_BUFFER_BIT = org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT;
    public static final int GL_DEPTH_CLEAR_VALUE = org.lwjgl.opengl.GL11.GL_DEPTH_CLEAR_VALUE;
    public static final int GL_DEPTH_COMPONENT = org.lwjgl.opengl.GL11.GL_DEPTH_COMPONENT;
    public static final int GL_DEPTH_FUNC = org.lwjgl.opengl.GL11.GL_DEPTH_FUNC;
    public static final int GL_DEPTH_TEST = org.lwjgl.opengl.GL11.GL_DEPTH_TEST;
    public static final int GL_DEPTH_WRITEMASK = org.lwjgl.opengl.GL11.GL_DEPTH_WRITEMASK;
    public static final int GL_ENABLE_BIT = org.lwjgl.opengl.GL11.GL_ENABLE_BIT;
    public static final int GL_FLOAT = org.lwjgl.opengl.GL11.GL_FLOAT;
    public static final int GL_FOG = org.lwjgl.opengl.GL11.GL_FOG;
    public static final int GL_FRONT = org.lwjgl.opengl.GL11.GL_FRONT;
    public static final int GL_GREATER = org.lwjgl.opengl.GL11.GL_GREATER;
    public static final int GL_LEQUAL = org.lwjgl.opengl.GL11.GL_LEQUAL;
    public static final int GL_LIGHT0 = org.lwjgl.opengl.GL11.GL_LIGHT0;
    public static final int GL_LIGHTING = org.lwjgl.opengl.GL11.GL_LIGHTING;
    public static final int GL_LIGHTING_BIT = org.lwjgl.opengl.GL11.GL_LIGHTING_BIT;
    public static final int GL_LINEAR = org.lwjgl.opengl.GL11.GL_LINEAR;
    public static final int GL_LINEAR_MIPMAP_LINEAR = org.lwjgl.opengl.GL11.GL_LINEAR_MIPMAP_LINEAR;
    public static final int GL_LINES = org.lwjgl.opengl.GL11.GL_LINES;
    public static final int GL_LINE_LOOP = org.lwjgl.opengl.GL11.GL_LINE_LOOP;
    public static final int GL_LINE_SMOOTH = org.lwjgl.opengl.GL11.GL_LINE_SMOOTH;
    public static final int GL_LINE_SMOOTH_HINT = org.lwjgl.opengl.GL11.GL_LINE_SMOOTH_HINT;
    public static final int GL_LINE_STRIP = org.lwjgl.opengl.GL11.GL_LINE_STRIP;
    public static final int GL_LUMINANCE8_ALPHA8 = org.lwjgl.opengl.GL11.GL_LUMINANCE8_ALPHA8;
    public static final int GL_LUMINANCE_ALPHA = org.lwjgl.opengl.GL11.GL_LUMINANCE_ALPHA;
    public static final int GL_MATRIX_MODE = org.lwjgl.opengl.GL11.GL_MATRIX_MODE;
    public static final int GL_MODELVIEW = org.lwjgl.opengl.GL11.GL_MODELVIEW;
    public static final int GL_MODELVIEW_MATRIX = org.lwjgl.opengl.GL11.GL_MODELVIEW_MATRIX;
    public static final int GL_MODULATE = org.lwjgl.opengl.GL11.GL_MODULATE;
    public static final int GL_NEAREST = org.lwjgl.opengl.GL11.GL_NEAREST;
    public static final int GL_NICEST = org.lwjgl.opengl.GL11.GL_NICEST;
    public static final int GL_ONE = org.lwjgl.opengl.GL11.GL_ONE;
    public static final int GL_ONE_MINUS_SRC_ALPHA = org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA;
    public static final int GL_POINTS = org.lwjgl.opengl.GL11.GL_POINTS;
    public static final int GL_POINT_SMOOTH = org.lwjgl.opengl.GL11.GL_POINT_SMOOTH;
    public static final int GL_POLYGON_OFFSET_FACTOR = org.lwjgl.opengl.GL11.GL_POLYGON_OFFSET_FACTOR;
    public static final int GL_POLYGON_OFFSET_FILL = org.lwjgl.opengl.GL11.GL_POLYGON_OFFSET_FILL;
    public static final int GL_POLYGON_OFFSET_UNITS = org.lwjgl.opengl.GL11.GL_POLYGON_OFFSET_UNITS;
    public static final int GL_PROJECTION = org.lwjgl.opengl.GL11.GL_PROJECTION;
    public static final int GL_PROJECTION_MATRIX = org.lwjgl.opengl.GL11.GL_PROJECTION_MATRIX;
    public static final int GL_QUADS = org.lwjgl.opengl.GL11.GL_QUADS;
    public static final int GL_QUAD_STRIP = org.lwjgl.opengl.GL11.GL_QUAD_STRIP;
    public static final int GL_RGBA = org.lwjgl.opengl.GL11.GL_RGBA;
    public static final int GL_RGBA8 = org.lwjgl.opengl.GL11.GL_RGBA8;
    public static final int GL_SCISSOR_TEST = org.lwjgl.opengl.GL11.GL_SCISSOR_TEST;
    public static final int GL_SHADE_MODEL = org.lwjgl.opengl.GL11.GL_SHADE_MODEL;
    public static final int GL_SMOOTH = org.lwjgl.opengl.GL11.GL_SMOOTH;
    public static final int GL_SRC_ALPHA = org.lwjgl.opengl.GL11.GL_SRC_ALPHA;
    public static final int GL_STENCIL_TEST = org.lwjgl.opengl.GL11.GL_STENCIL_TEST;
    public static final int GL_TEXTURE = org.lwjgl.opengl.GL11.GL_TEXTURE;
    public static final int GL_TEXTURE_2D = org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
    public static final int GL_TEXTURE_BINDING_2D = org.lwjgl.opengl.GL11.GL_TEXTURE_BINDING_2D;
    public static final int GL_TEXTURE_BIT = org.lwjgl.opengl.GL11.GL_TEXTURE_BIT;
    public static final int GL_TEXTURE_ENV = org.lwjgl.opengl.GL11.GL_TEXTURE_ENV;
    public static final int GL_TEXTURE_ENV_MODE = org.lwjgl.opengl.GL11.GL_TEXTURE_ENV_MODE;
    public static final int GL_TEXTURE_MAG_FILTER = org.lwjgl.opengl.GL11.GL_TEXTURE_MAG_FILTER;
    public static final int GL_TEXTURE_MIN_FILTER = org.lwjgl.opengl.GL11.GL_TEXTURE_MIN_FILTER;
    public static final int GL_TEXTURE_WRAP_S = org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_S;
    public static final int GL_TEXTURE_WRAP_T = org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_T;
    public static final int GL_TRIANGLES = org.lwjgl.opengl.GL11.GL_TRIANGLES;
    public static final int GL_TRIANGLE_FAN = org.lwjgl.opengl.GL11.GL_TRIANGLE_FAN;
    public static final int GL_TRIANGLE_STRIP = org.lwjgl.opengl.GL11.GL_TRIANGLE_STRIP;
    public static final int GL_UNPACK_ALIGNMENT = org.lwjgl.opengl.GL11.GL_UNPACK_ALIGNMENT;
    public static final int GL_UNPACK_ROW_LENGTH = org.lwjgl.opengl.GL11.GL_UNPACK_ROW_LENGTH;
    public static final int GL_UNPACK_SKIP_PIXELS = org.lwjgl.opengl.GL11.GL_UNPACK_SKIP_PIXELS;
    public static final int GL_UNPACK_SKIP_ROWS = org.lwjgl.opengl.GL11.GL_UNPACK_SKIP_ROWS;
    public static final int GL_UNSIGNED_BYTE = org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE;
    public static final int GL_UNSIGNED_INT = org.lwjgl.opengl.GL11.GL_UNSIGNED_INT;
    public static final int GL_VIEWPORT = org.lwjgl.opengl.GL11.GL_VIEWPORT;
    public static final int GL_ZERO = org.lwjgl.opengl.GL11.GL_ZERO;
    public static final int GL_REPEAT = org.lwjgl.opengl.GL11.GL_REPEAT;
    public static final int GL_INT = org.lwjgl.opengl.GL11.GL_INT;
    public static final int GL_DOUBLE = org.lwjgl.opengl.GL11.GL_DOUBLE;
    public static final int GL_UNSIGNED_SHORT = org.lwjgl.opengl.GL11.GL_UNSIGNED_SHORT;
    public static final int GL_BGRA = 0x80E1; // GL_EXT_bgra
    public static final int GL_RESCALE_NORMAL = 0x803A; // GL_EXT_rescale_normal
    public static final int GL_RGB = org.lwjgl.opengl.GL11.GL_RGB;
    public static final int GL_RED = org.lwjgl.opengl.GL11.GL_RED;
    public static final int GL_GREEN = org.lwjgl.opengl.GL11.GL_GREEN;
    public static final int GL_BLUE = org.lwjgl.opengl.GL11.GL_BLUE;
    public static final int GL_LUMINANCE = org.lwjgl.opengl.GL11.GL_LUMINANCE;
    public static final int GL_COLOR_INDEX = org.lwjgl.opengl.GL11.GL_COLOR_INDEX;

    private GL11() {
    }

    public static void glBegin(int mode) { LegacyGL.glBegin(mode); }
    public static void glEnd() { LegacyGL.glEnd(); }
    public static void glVertex2d(double x, double y) { LegacyGL.vertex2(x, y); }
    public static void glVertex2f(float x, float y) { LegacyGL.vertex2(x, y); }
    public static void glVertex3d(double x, double y, double z) { LegacyGL.vertex3(x, y, z); }
    public static void glVertex3f(float x, float y, float z) { LegacyGL.vertex3(x, y, z); }
    public static void glTexCoord2d(double u, double v) { LegacyGL.texCoord2(u, v); }
    public static void glTexCoord2f(float u, float v) { LegacyGL.texCoord2(u, v); }
    public static void glColor3d(double r, double g, double b) { LegacyGL.color3(r, g, b); }
    public static void glColor3f(float r, float g, float b) { LegacyGL.color3(r, g, b); }
    public static void glColor4d(double r, double g, double b, double a) { LegacyGL.color4(r, g, b, a); }
    public static void glColor4f(float r, float g, float b, float a) { LegacyGL.color4(r, g, b, a); }
    public static void glColor4ub(byte r, byte g, byte b, byte a) { LegacyGL.color4ub(r, g, b, a); }
    public static void glNormal3d(double x, double y, double z) { }
    public static void glNormal3f(float x, float y, float z) { }
    public static void glPushMatrix() { LegacyGL.pushMatrix(); }
    public static void glPopMatrix() { LegacyGL.popMatrix(); }
    public static void glLoadIdentity() { LegacyGL.loadIdentity(); }
    public static void glLoadMatrix(FloatBuffer matrix) { LegacyGL.loadMatrix(matrix); }
    public static void glMatrixMode(int mode) { LegacyGL.matrixMode(mode); }
    public static void glTranslatef(float x, float y, float z) { LegacyGL.translate(x, y, z); }
    public static void glTranslated(double x, double y, double z) { LegacyGL.translate(x, y, z); }
    public static void glScalef(float x, float y, float z) { LegacyGL.scale(x, y, z); }
    public static void glScaled(double x, double y, double z) { LegacyGL.scale(x, y, z); }
    public static void glRotatef(float angle, float x, float y, float z) { LegacyGL.rotate(angle, x, y, z); }
    public static void glRotated(double angle, double x, double y, double z) { LegacyGL.rotate((float) angle, (float) x, (float) y, (float) z); }
    public static void glOrtho(double left, double right, double bottom, double top, double near, double far) { LegacyGL.glOrtho(left, right, bottom, top, near, far); }
    public static void glViewport(int x, int y, int width, int height) { LegacyGL.viewport(x, y, width, height); }
    public static void glClearColor(float r, float g, float b, float a) { LegacyGL.clearColor(r, g, b, a); }
    public static void glClearDepth(double depth) { LegacyGL.clearDepth(depth); }
    public static void glClear(int mask) { LegacyGL.clear(mask); }
    public static void glEnable(int cap) {
        switch (cap) {
            case org.lwjgl.opengl.GL11.GL_BLEND -> LegacyGL.enableBlend();
            case org.lwjgl.opengl.GL11.GL_DEPTH_TEST -> LegacyGL.enableDepth();
            case org.lwjgl.opengl.GL11.GL_TEXTURE_2D -> LegacyGL.enableTexture2D();
            case org.lwjgl.opengl.GL11.GL_CULL_FACE -> LegacyGL.enableCull();
            case org.lwjgl.opengl.GL11.GL_ALPHA_TEST -> LegacyGL.enableAlpha();
            case org.lwjgl.opengl.GL11.GL_LIGHTING -> LegacyGL.enableLighting();
            case org.lwjgl.opengl.GL11.GL_FOG -> LegacyGL.enableFog();
            case org.lwjgl.opengl.GL11.GL_POLYGON_OFFSET_FILL -> LegacyGL.enablePolygonOffset();
            case org.lwjgl.opengl.GL11.GL_COLOR_MATERIAL -> LegacyGL.enableColorMaterial();
            case org.lwjgl.opengl.GL11.GL_COLOR_LOGIC_OP -> LegacyGL.enableColorLogic();
            case GL_RESCALE_NORMAL -> LegacyGL.enableRescaleNormal();
            case org.lwjgl.opengl.GL11.GL_SCISSOR_TEST -> LegacyGL.enableScissor();
        }
    }
    public static void glDisable(int cap) {
        switch (cap) {
            case org.lwjgl.opengl.GL11.GL_BLEND -> LegacyGL.disableBlend();
            case org.lwjgl.opengl.GL11.GL_DEPTH_TEST -> LegacyGL.disableDepth();
            case org.lwjgl.opengl.GL11.GL_TEXTURE_2D -> LegacyGL.disableTexture2D();
            case org.lwjgl.opengl.GL11.GL_CULL_FACE -> LegacyGL.disableCull();
            case org.lwjgl.opengl.GL11.GL_ALPHA_TEST -> LegacyGL.disableAlpha();
            case org.lwjgl.opengl.GL11.GL_LIGHTING -> LegacyGL.disableLighting();
            case org.lwjgl.opengl.GL11.GL_FOG -> LegacyGL.disableFog();
            case org.lwjgl.opengl.GL11.GL_POLYGON_OFFSET_FILL -> LegacyGL.disablePolygonOffset();
            case org.lwjgl.opengl.GL11.GL_COLOR_MATERIAL -> LegacyGL.disableColorMaterial();
            case org.lwjgl.opengl.GL11.GL_COLOR_LOGIC_OP -> LegacyGL.disableColorLogic();
            case GL_RESCALE_NORMAL -> LegacyGL.disableRescaleNormal();
            case org.lwjgl.opengl.GL11.GL_SCISSOR_TEST -> LegacyGL.disableScissor();
        }
    }
    public static void glBlendFunc(int src, int dst) { LegacyGL.blendFunc(src, dst); }
    public static void glDepthMask(boolean value) { LegacyGL.depthMask(value); }
    public static void glDepthFunc(int value) { LegacyGL.depthFunc(value); }
    public static void glCullFace(int face) { LegacyGL.cullFace(face); }
    public static void glShadeModel(int model) { LegacyGL.shadeModel(model); }
    public static void glAlphaFunc(int func, float ref) { LegacyGL.alphaFunc(func, ref); }
    public static void glColorMask(boolean r, boolean g, boolean b, boolean a) { LegacyGL.colorMask(r, g, b, a); }
    public static void glLineWidth(float width) { LegacyGL.lineWidth(width); }
    public static void glPointSize(float size) { LegacyGL.pointSize(size); }
    public static void glPolygonOffset(float factor, float units) { LegacyGL.doPolygonOffset(factor, units); }
    public static void glScissor(int x, int y, int width, int height) { LegacyGL.scissor(x, y, width, height); }
    public static void glPushAttrib(int mask) { LegacyGL.pushState(); }
    public static void glPopAttrib() { LegacyGL.popState(); }
    public static void glPushClientAttrib(int mask) { }
    public static void glPopClientAttrib() { }
    public static void glHint(int target, int mode) { }

    public static void glBindTexture(int target, int texture) { LegacyGL.bindTexture(texture); }
    public static void glGenTextures(IntBuffer textures) { while (textures.hasRemaining()) textures.put(LegacyGL.generateTexture()); }
    public static int glGenTextures() { return LegacyGL.generateTexture(); }
    public static void glDeleteTextures(IntBuffer textures) { while (textures.hasRemaining()) LegacyGL.deleteTexture(textures.get()); }
    public static void glDeleteTextures(int texture) { LegacyGL.deleteTexture(texture); }
    public static void glTexImage2D(int target, int level, int internalFormat, int width, int height,
                                    int border, int format, int type, ByteBuffer pixels) {
        LegacyTextures.upload(LegacyGL.boundTexture(), level, width, height, format, pixels);
    }
    public static void glTexImage2D(int target, int level, int internalFormat, int width, int height,
                                    int border, int format, int type, IntBuffer pixels) {
    }
    public static void glTexSubImage2D(int target, int level, int xOffset, int yOffset, int width, int height,
                                       int format, int type, IntBuffer pixels) {
    }
    public static void glTexSubImage2D(int target, int level, int xOffset, int yOffset, int width, int height,
                                       int format, int type, ByteBuffer pixels) {
        LegacyTextures.uploadSub(LegacyGL.boundTexture(), level, xOffset, yOffset, width, height, format, pixels);
    }
    public static void glCopyTexImage2D(int target, int level, int internalFormat, int x, int y, int width, int height, int border) { }
    public static void glCopyTexSubImage2D(int target, int level, int xOffset, int yOffset, int x, int y,
                                           int width, int height) { }
    public static void glTexParameteri(int target, int name, int value) {
        LegacyTextures.LegacyTexture texture = LegacyTextures.get(LegacyGL.boundTexture());
        if (texture == null) return;
        boolean linear = value == GL11.GL_LINEAR || value == GL11.GL_LINEAR_MIPMAP_LINEAR;
        if (name == GL11.GL_TEXTURE_MAG_FILTER || name == GL11.GL_TEXTURE_MIN_FILTER) {
            texture.setFilter(linear, false);
        } else if (name == GL11.GL_TEXTURE_WRAP_S || name == GL11.GL_TEXTURE_WRAP_T) {
            texture.setFilter(true, value == GL11.GL_REPEAT);
        }
    }
    public static void glTexParameterf(int target, int name, float value) { glTexParameteri(target, name, (int) value); }
    public static void glTexEnvi(int target, int name, int value) { }
    public static int glGetTexEnvi(int target, int name) { return 0; }
    public static int glGetTexParameteri(int target, int name) { return 0; }
    public static int glGetTexLevelParameteri(int target, int level, int name) { return 0; }
    public static void glGenerateMipmap(int target) { }
    public static void glGetTexImage(int target, int level, int format, int type, ByteBuffer pixels) { }
    public static void glGetTexImage(int target, int level, int format, int type, IntBuffer pixels) { }
    public static void glPixelStorei(int name, int value) { }
    public static int glGetError() { return org.lwjgl.opengl.GL11.GL_NO_ERROR; }
    public static boolean glIsEnabled(int cap) { return false; }
    public static void glGetFloat(int name, FloatBuffer values) { LegacyGL.getMatrix(name, values); }
    public static float glGetFloat(int name) { return 0; }
    public static void glGetDouble(int name, DoubleBuffer values) { }
    public static double glGetDouble(int name) { return 0.0; }
    public static void glGetBoolean(int name, ByteBuffer values) { }
    public static boolean glGetBoolean(int name) { return false; }
    public static void glGetInteger(int name, IntBuffer values) { }
    public static int glGetInteger(int name) { return 0; }
    public static void glNewList(int list, int mode) { LegacyGL.newList(list, mode); }
    public static void glEndList() { LegacyGL.endList(); }
    public static void glCallList(int list) { LegacyGL.callList(list); }
}
