package xyz.daikirai.compat;

import xyz.daikirai.compat.gl.LegacyGL;

/** 1.8 Tessellator facade over the LegacyGL immediate buffer. */
public final class Tessellator {
    private static final Tessellator INSTANCE = new Tessellator();
    private final WorldRenderer worldRenderer = new WorldRenderer();

    private Tessellator() {
    }

    public static Tessellator getInstance() {
        return INSTANCE;
    }

    public WorldRenderer getWorldRenderer() {
        return worldRenderer;
    }

    public void draw() {
        LegacyGL.glEnd();
    }
}
