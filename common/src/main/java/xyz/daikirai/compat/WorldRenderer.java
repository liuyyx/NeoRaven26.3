package xyz.daikirai.compat;

import xyz.daikirai.compat.gl.LegacyGL;

/** BufferBuilder-shaped facade feeding LegacyGL vertices. */
public final class WorldRenderer {
    private double x;
    private double y;
    private double z;
    private boolean hasColor;

    public void begin(int mode, Object format) {
        LegacyGL.glBegin(mode);
        hasColor = false;
    }

    public WorldRenderer pos(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
        return this;
    }

    public WorldRenderer pos(float x, float y, float z) {
        return pos((double) x, (double) y, (double) z);
    }

    public WorldRenderer color(float r, float g, float b, float a) {
        LegacyGL.color(r, g, b, a);
        hasColor = true;
        return this;
    }

    public WorldRenderer color(int r, int g, int b, int a) {
        return color(r / 255.0F, g / 255.0F, b / 255.0F, a / 255.0F);
    }

    public WorldRenderer color(int argb) {
        return color((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, (argb >>> 24) & 255);
    }

    public WorldRenderer tex(double u, double v) {
        LegacyGL.texCoord2((float) u, (float) v);
        return this;
    }

    public WorldRenderer tex(float u, float v) {
        return tex((double) u, (double) v);
    }

    public WorldRenderer normal(float x, float y, float z) {
        return this;
    }

    public WorldRenderer lightmap(int u, int v) {
        return this;
    }

    public void endVertex() {
        LegacyGL.vertex3(x, y, z);
    }

    /** Unpacks the old POSITION_TEX_COLOR int layout used by batched effects. */
    public void addVertexData(int[] data) {
        int count = data.length / 6;
        for (int i = 0; i < count; i++) {
            int base = i * 6;
            float px = Float.intBitsToFloat(data[base]);
            float py = Float.intBitsToFloat(data[base + 1]);
            float pz = Float.intBitsToFloat(data[base + 2]);
            float u = Float.intBitsToFloat(data[base + 3]);
            float v = Float.intBitsToFloat(data[base + 4]);
            int c = data[base + 5];
            int r = c & 255;
            int g = (c >> 8) & 255;
            int b = (c >> 16) & 255;
            int a = (c >>> 24) & 255;
            LegacyGL.color(r / 255.0F, g / 255.0F, b / 255.0F, a / 255.0F);
            LegacyGL.texCoord2(u, v);
            LegacyGL.vertex3(px, py, pz);
        }
    }

    public void markDirty() {
    }
}
