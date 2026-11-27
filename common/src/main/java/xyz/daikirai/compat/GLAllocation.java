package xyz.daikirai.compat;

import org.lwjgl.BufferUtils;

import java.nio.ByteBuffer;

public final class GLAllocation {
    public static int generateDisplayLists(int range) { return org.lwjgl.opengl.GL11.glGenLists(range); }
    private GLAllocation() {
    }

    public static ByteBuffer createDirectByteBuffer(int capacity) {
        return BufferUtils.createByteBuffer(capacity);
    }

    public static java.nio.FloatBuffer createDirectFloatBuffer(int capacity) {
        return BufferUtils.createFloatBuffer(capacity);
    }

    public static java.nio.IntBuffer createDirectIntBuffer(int capacity) {
        return BufferUtils.createIntBuffer(capacity);
    }
}
