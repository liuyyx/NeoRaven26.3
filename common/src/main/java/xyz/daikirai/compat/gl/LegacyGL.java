package xyz.daikirai.compat.gl;

import xyz.daikirai.compat.gl.LegacyGL;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;
import xyz.daikirai.graphics.LuminRenderPipelines;
import xyz.daikirai.graphics.LuminRenderSystem;
import xyz.daikirai.graphics.immediate.LuminImmediateRenderer;

import java.nio.FloatBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** State and immediate-vertex bridge used by the 1.8-era renderer. */
public final class LegacyGL {
    private static final int DEFAULT_CAPACITY = 4096;

    private static final ArrayDeque<Matrix4f> MATRIX_STACK = new ArrayDeque<>();
    private static final ArrayDeque<State> STATE_STACK = new ArrayDeque<>();
    private static Matrix4f modelView = new Matrix4f();
    private static Matrix4f projection = new Matrix4f();
    private static int matrixMode = GL11.GL_MODELVIEW;
    private static float red = 1, green = 1, blue = 1, alpha = 1;
    private static float texU, texV;
    private static float lineWidth = 1;
    private static float pointSize = 1;
    private static int boundTexture;
    private static boolean texture2D = true;
    private static boolean blend = true;
    private static boolean depth = true;
    private static boolean alphaTest;
    private static boolean cull = true;
    private static boolean lighting;
    private static boolean fog;
    private static boolean scissor;
    private static int[] scissorBox = new int[4];
    private static int blendSrc = GL11.GL_SRC_ALPHA;
    private static int blendDst = GL11.GL_ONE_MINUS_SRC_ALPHA;
    private static boolean depthMask = true;
    private static int depthFunc = GL11.GL_LEQUAL;

    private static int mode;
    private static int recordingList;
    private static final java.util.Map<Integer, List<Batch>> DISPLAY_LISTS = new java.util.HashMap<>();
    private static final java.util.concurrent.atomic.AtomicInteger NEXT_LIST = new java.util.concurrent.atomic.AtomicInteger(1);
    private static float[] px = new float[DEFAULT_CAPACITY];
    private static float[] py = new float[DEFAULT_CAPACITY];
    private static float[] pz = new float[DEFAULT_CAPACITY];
    private static float[] pu = new float[DEFAULT_CAPACITY];
    private static float[] pv = new float[DEFAULT_CAPACITY];
    private static int[] pc = new int[DEFAULT_CAPACITY];
    private static int count;

    private LegacyGL() {
    }

    public static void beginFrame() {
        LuminRenderSystem.beginRenderFrame();
        modelView.identity();
        projection.identity();
        MATRIX_STACK.clear();
    }

    public static void endFrame() {
        flush();
        LuminImmediateRenderer.endFrame();
    }

    public static void glBegin(int primitive) {
        flush();
        mode = primitive;
        count = 0;
    }

    public static void glEnd() {
        if (count == 0) return;
        if (recordingList != 0) {
            DISPLAY_LISTS.computeIfAbsent(recordingList, ignored -> new ArrayList<>())
                    .add(new Batch(mode, texture2D ? boundTexture : 0, count,
                            java.util.Arrays.copyOf(px, count), java.util.Arrays.copyOf(py, count),
                            java.util.Arrays.copyOf(pz, count), java.util.Arrays.copyOf(pu, count),
                            java.util.Arrays.copyOf(pv, count), java.util.Arrays.copyOf(pc, count)));
            count = 0;
            return;
        }
        drawCurrent();
        count = 0;
    }

    private static void drawCurrent() {
        int texture = texture2D ? boundTexture : 0;
        switch (mode) {
            case GL11.GL_QUADS -> drawQuads(0, count, texture);
            case GL11.GL_QUAD_STRIP -> drawQuadStrip(texture);
            case GL11.GL_TRIANGLES -> drawTriangles(0, count, texture);
            case GL11.GL_TRIANGLE_STRIP -> drawTriangleStrip(texture);
            case GL11.GL_TRIANGLE_FAN -> drawTriangleFan(texture);
            case GL11.GL_LINES -> drawLines(0, count);
            case GL11.GL_LINE_STRIP -> drawLineStrip(false);
            case GL11.GL_LINE_LOOP -> drawLineStrip(true);
            case GL11.GL_POINTS -> drawPoints();
            default -> drawTriangles(0, count, texture);
        }
    }

    public static int generateDisplayLists(int range) {
        return NEXT_LIST.getAndAdd(Math.max(1, range));
    }

    public static void newList(int id, int compileMode) {
        recordingList = id;
        DISPLAY_LISTS.put(id, new ArrayList<>());
    }

    public static void endList() {
        recordingList = 0;
    }

    public static void callList(int id) {
        List<Batch> batches = DISPLAY_LISTS.get(id);
        if (batches == null) return;
        for (Batch batch : batches) {
            mode = batch.mode;
            int savedTexture = boundTexture;
            boolean savedTexture2D = texture2D;
            boundTexture = batch.texture;
            texture2D = batch.texture != 0;
            count = batch.count;
            ensureCapacity(count);
            System.arraycopy(batch.x, 0, px, 0, count);
            System.arraycopy(batch.y, 0, py, 0, count);
            System.arraycopy(batch.z, 0, pz, 0, count);
            System.arraycopy(batch.u, 0, pu, 0, count);
            System.arraycopy(batch.v, 0, pv, 0, count);
            System.arraycopy(batch.color, 0, pc, 0, count);
            drawCurrent();
            boundTexture = savedTexture;
            texture2D = savedTexture2D;
        }
        count = 0;
    }

    private static void drawQuads(int start, int end, int texture) {
        for (int i = start; i + 3 < end; i += 4) {
            if (texture != 0) {
                var out = LuminImmediateRenderer.beginPosTexColorQuads(LuminRenderPipelines.LEGACY_TEXTURE,
                        LegacyTextures.get(texture).identifier());
                for (int index = 0; index < 4; index++) {
                    int k = i + index;
                    out.vertex(modelView, px[k], py[k], pz[k], pu[k], pv[k], pc[k]);
                }
                out.end();
            } else {
                var out = LuminImmediateRenderer.beginPosColorQuads(LuminRenderPipelines.RECTANGLE, scissorConfigurer());
                for (int index = 0; index < 4; index++) {
                    int k = i + index;
                    out.vertex(modelView, px[k], py[k], pz[k], pc[k]);
                }
                out.end();
            }
        }
    }

    private static void drawQuadStrip(int texture) {
        if (count < 4) return;
        for (int i = 0; i + 3 < count; i += 2) {
            int a = i, b = i + 1, c = i + 2, d = i + 3;
            if (texture != 0) {
                var out = LuminImmediateRenderer.beginPosTexColorQuads(LuminRenderPipelines.LEGACY_TEXTURE,
                        LegacyTextures.get(texture).identifier());
                emitTex(out, a, b, d, c);
                out.end();
            } else {
                var out = LuminImmediateRenderer.beginPosColorQuads(LuminRenderPipelines.RECTANGLE, scissorConfigurer());
                emitColor(out, a, b, d, c);
                out.end();
            }
        }
    }

    private static void drawTriangles(int start, int end, int texture) {
        for (int i = start; i + 2 < end; i += 3) {
            if (texture != 0) {
                var out = LuminImmediateRenderer.beginPosTexColorQuads(LuminRenderPipelines.LEGACY_TEXTURE,
                        LegacyTextures.get(texture).identifier());
                emitTex(out, i, i + 1, i + 2, i + 2);
                out.end();
            } else {
                var out = LuminImmediateRenderer.beginPosColorTriangles(LuminRenderPipelines.TRIANGLE);
                for (int j = 0; j < 3; j++) {
                    int k = i + j;
                    out.vertex(modelView, px[k], py[k], pz[k], pc[k]);
                }
                out.end();
            }
        }
    }

    private static void drawTriangleStrip(int texture) {
        for (int i = 0; i + 2 < count; i++) {
            int a = i, b = i + 1, c = i + 2;
            if (texture != 0) {
                var out = LuminImmediateRenderer.beginPosTexColorQuads(LuminRenderPipelines.LEGACY_TEXTURE,
                        LegacyTextures.get(texture).identifier());
                emitTex(out, a, b, c, c);
                out.end();
            } else {
                var out = LuminImmediateRenderer.beginPosColorTriangles(LuminRenderPipelines.TRIANGLE);
                emitTriangle(out, a, b, c);
                out.end();
            }
        }
    }

    private static void drawTriangleFan(int texture) {
        for (int i = 1; i + 1 < count; i++) {
            if (texture != 0) {
                var out = LuminImmediateRenderer.beginPosTexColorQuads(LuminRenderPipelines.LEGACY_TEXTURE,
                        LegacyTextures.get(texture).identifier());
                emitTex(out, 0, i, i + 1, i + 1);
                out.end();
            } else {
                var out = LuminImmediateRenderer.beginPosColorTriangles(LuminRenderPipelines.TRIANGLE);
                emitTriangle(out, 0, i, i + 1);
                out.end();
            }
        }
    }

    private static void drawLines(int start, int end) {
        for (int i = start; i + 1 < end; i += 2) {
            line(i, i + 1);
        }
    }

    private static void drawLineStrip(boolean loop) {
        for (int i = 0; i + 1 < count; i++) line(i, i + 1);
        if (loop && count > 1) line(count - 1, 0);
    }

    private static void line(int a, int b) {
        var out = LuminImmediateRenderer.beginPosColorLines(LuminRenderPipelines.LEGACY_LINES);
        out.vertex(modelView, px[a], py[a], pz[a], pc[a]);
        out.vertex(modelView, px[b], py[b], pz[b], pc[b]);
        out.end();
    }

    private static void drawPoints() {
        float half = Math.max(1.0F, pointSize) * 0.5F;
        var out = LuminImmediateRenderer.beginPosColorQuads(LuminRenderPipelines.RECTANGLE, scissorConfigurer());
        int color = currentColor();
        for (int i = 0; i < count; i++) {
            out.vertex(modelView, px[i] - half, py[i] - half, pz[i], color);
            out.vertex(modelView, px[i] + half, py[i] - half, pz[i], color);
            out.vertex(modelView, px[i] + half, py[i] + half, pz[i], color);
            out.vertex(modelView, px[i] - half, py[i] + half, pz[i], color);
        }
        out.end();
    }

    private static void emitColor(LuminImmediateRenderer.PosColorQuads out, int a, int b, int c, int d) {
        out.vertex(modelView, px[a], py[a], pz[a], pc[a]);
        out.vertex(modelView, px[b], py[b], pz[b], pc[b]);
        out.vertex(modelView, px[c], py[c], pz[c], pc[c]);
        out.vertex(modelView, px[d], py[d], pz[d], pc[d]);
    }

    private static void emitTex(LuminImmediateRenderer.PosTexColorQuads out, int a, int b, int c, int d) {
        out.vertex(modelView, px[a], py[a], pz[a], pu[a], pv[a], pc[a]);
        out.vertex(modelView, px[b], py[b], pz[b], pu[b], pv[b], pc[b]);
        out.vertex(modelView, px[c], py[c], pz[c], pu[c], pv[c], pc[c]);
        out.vertex(modelView, px[d], py[d], pz[d], pu[d], pv[d], pc[d]);
    }

    private static void emitTriangle(LuminImmediateRenderer.PosColorTriangles out, int a, int b, int c) {
        out.vertex(modelView, px[a], py[a], pz[a], pc[a]);
        out.vertex(modelView, px[b], py[b], pz[b], pc[b]);
        out.vertex(modelView, px[c], py[c], pz[c], pc[c]);
    }

    private static Consumer<RenderPass> scissorConfigurer() {
        if (!scissor || scissorBox[2] <= 0 || scissorBox[3] <= 0) return null;
        return pass -> pass.enableScissor(scissorBox[0], scissorBox[1], scissorBox[2], scissorBox[3]);
    }

    public static void vertex2(double x, double y) { vertex3(x, y, 0); }
    public static void vertex2(float x, float y) { vertex3(x, y, 0); }
    public static void vertex3(double x, double y, double z) { vertex3((float) x, (float) y, (float) z); }
    public static void vertex3(float x, float y, float z) {
        ensureCapacity();
        px[count] = x; py[count] = y; pz[count] = z;
        pu[count] = texU; pv[count] = texV; pc[count] = currentColor();
        count++;
    }

    public static void texCoord2(double u, double v) { texCoord2((float) u, (float) v); }
    public static void texCoord2(float u, float v) { texU = u; texV = v; }
    public static void color3(double r, double g, double b) { color4(r, g, b, alpha); }
    public static void color3(float r, float g, float b) { color4(r, g, b, alpha); }
    public static void color4(double r, double g, double b, double a) { color4((float) r, (float) g, (float) b, (float) a); }
    public static void color4(float r, float g, float b, float a) { red = r; green = g; blue = b; alpha = a; }
    public static void color(float r, float g, float b, float a) { color4(r, g, b, a); }
    public static void color(float r, float g, float b) { color4(r, g, b, alpha); }
    public static void color(int color) {
        color4((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F,
                (color >> 24 & 255) / 255F);
    }
    public static void color4ub(byte r, byte g, byte b, byte a) { color4((r & 255) / 255F, (g & 255) / 255F, (b & 255) / 255F, (a & 255) / 255F); }

    private static int currentColor() {
        return ((int) (Math.max(0, Math.min(1, alpha)) * 255) << 24)
                | ((int) (Math.max(0, Math.min(1, red)) * 255) << 16)
                | ((int) (Math.max(0, Math.min(1, green)) * 255) << 8)
                | (int) (Math.max(0, Math.min(1, blue)) * 255);
    }

    private static void ensureCapacity(int required) {
        if (required <= px.length) return;
        int next = Math.max(required, px.length * 2);
        px = java.util.Arrays.copyOf(px, next);
        py = java.util.Arrays.copyOf(py, next);
        pz = java.util.Arrays.copyOf(pz, next);
        pu = java.util.Arrays.copyOf(pu, next);
        pv = java.util.Arrays.copyOf(pv, next);
        pc = java.util.Arrays.copyOf(pc, next);
    }

    private static void ensureCapacity() {
        ensureCapacity(count + 1);
    }

    public static void pushMatrix() { MATRIX_STACK.push(new Matrix4f(modelView)); }
    public static void popMatrix() { if (!MATRIX_STACK.isEmpty()) modelView = MATRIX_STACK.pop(); }
    public static void loadIdentity() { currentMatrix().identity(); }
    public static void ortho(double left, double right, double bottom, double top, double near, double far) {
    }

    public static void matrixMode(int mode) { matrixMode = mode; }
    public static void translate(float x, float y, float z) { currentMatrix().translate(x, y, z); }
    public static void translate(double x, double y, double z) { translate((float) x, (float) y, (float) z); }
    public static void scale(float x, float y, float z) { currentMatrix().scale(x, y, z); }
    public static void scale(double x, double y, double z) { scale((float) x, (float) y, (float) z); }
    public static void rotate(float angle, float x, float y, float z) {
        if (x == 0 && y == 0 && z == 1) currentMatrix().rotate((float) Math.toRadians(angle), 0, 0, 1);
        else if (x == 1 && y == 0 && z == 0) currentMatrix().rotate((float) Math.toRadians(angle), 1, 0, 0);
        else if (x == 0 && y == 1 && z == 0) currentMatrix().rotate((float) Math.toRadians(angle), 0, 1, 0);
        else {
            float length = (float) Math.sqrt(x * x + y * y + z * z);
            if (length > 0) currentMatrix().rotate((float) Math.toRadians(angle), x / length, y / length, z / length);
        }
    }
    public static void loadMatrix(FloatBuffer buffer) { currentMatrix().set(buffer); }
    public static void multMatrix(Matrix4f matrix) { currentMatrix().mul(matrix); }
    public static void glFrustum(double left, double right, double bottom, double top, double near, double far) {
        Matrix4f frustum = new Matrix4f();
        frustum.frustum((float) left, (float) right, (float) bottom, (float) top, (float) near, (float) far);
        multMatrix(frustum);
    }
    public static Matrix4f modelView() { return modelView; }

    public static void getMatrix(int requestedMode, FloatBuffer target) {
        Matrix4f matrix = requestedMode == GL11.GL_PROJECTION ? projection : modelView;
        matrix.get(target);
    }

    private static Matrix4f currentMatrix() { return matrixMode == GL11.GL_PROJECTION ? projection : modelView; }

    public static void glOrtho(double left, double right, double bottom, double top, double near, double far) {
        // GUI coordinates are supplied by the Lumin orthographic projection.
    }
    public static void viewport(int x, int y, int width, int height) { }
    public static void clearColor(float r, float g, float b, float a) { }
    public static void clearDepth(double depth) { }
    public static void clear(int mask) { }

    public static void bindTexture(int id) {
        flush();
        boundTexture = id;
    }
    public static int boundTexture() { return boundTexture; }
    public static int generateTexture() { return LegacyTextures.create(); }
    public static void deleteTexture(int id) { flush(); LegacyTextures.delete(id); }
    public static void setActiveTexture(int unit) { }
    public static void enableTexture2D() { texture2D = true; }
    public static void disableTexture2D() { flush(); texture2D = false; }
    public static void enableBlend() { blend = true; }
    public static void disableBlend() { blend = false; }
    public static void enableDepth() { depth = true; }
    public static void disableDepth() { flush(); depth = false; }
    public static void depthMask(boolean value) { depthMask = value; }
    public static void depthFunc(int value) { depthFunc = value; }
    public static void enableCull() { cull = true; }
    public static void disableCull() { cull = false; }
    public static void cullFace(int face) { }
    public static void blendFunc(int src, int dst) { blendSrc = src; blendDst = dst; }
    public static void tryBlendFuncSeparate(int src, int dst, int srcAlpha, int dstAlpha) { blendFunc(src, dst); }
    public static void enableAlpha() { }
    public static void disableAlpha() { }
    public static void alphaFunc(int func, float ref) { }
    public static void enableLighting() { lighting = true; }
    public static void disableLighting() { lighting = false; }
    public static void enableLight(int light) { }
    public static void disableLight(int light) { }
    public static void enableFog() { fog = true; }
    public static void disableFog() { fog = false; }
    public static void shadeModel(int model) { }
    public static void enablePolygonOffset() { }
    public static void disablePolygonOffset() { }
    public static void doPolygonOffset(float factor, float units) { }
    public static void enableColorMaterial() { }
    public static void disableColorMaterial() { }
    public static void enableColorLogic() { }
    public static void disableColorLogic() { }
    public static void enableRescaleNormal() { }
    public static void disableRescaleNormal() { }
    public static void colorMask(boolean r, boolean g, boolean b, boolean a) { }
    public static void resetColor() { color4(1, 1, 1, 1); }
    public static void enableScissor() { scissor = true; }
    public static void disableScissor() { scissor = false; }
    public static void scissor(int x, int y, int width, int height) { scissorBox = new int[]{x, y, width, height}; }
    public static void lineWidth(float value) { lineWidth = value; }
    public static void pointSize(float value) { pointSize = value; }

    public static void pushState() { STATE_STACK.push(new State(red, green, blue, alpha, boundTexture, texture2D,
            blend, depth, alphaTest, cull, lighting, fog, lineWidth, pointSize)); }
    public static void popState() {
        if (STATE_STACK.isEmpty()) return;
        State state = STATE_STACK.pop();
        red = state.red; green = state.green; blue = state.blue; alpha = state.alpha;
        boundTexture = state.texture; texture2D = state.texture2D; blend = state.blend;
        depth = state.depth; alphaTest = state.alphaTest; cull = state.cull; lighting = state.lighting;
        fog = state.fog; lineWidth = state.lineWidth; pointSize = state.pointSize;
    }

    public static void flush() { }

    private record Batch(int mode, int texture, int count, float[] x, float[] y, float[] z,
                         float[] u, float[] v, int[] color) {
    }

    private record State(float red, float green, float blue, float alpha, int texture, boolean texture2D,
                         boolean blend, boolean depth, boolean alphaTest, boolean cull, boolean lighting,
                         boolean fog, float lineWidth, float pointSize) {
    }
}
