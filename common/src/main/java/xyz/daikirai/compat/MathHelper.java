package xyz.daikirai.compat;

import net.minecraft.util.Mth;

/** Name-compatible math helpers used by the original module algorithms. */
public final class MathHelper {
    private MathHelper() {
    }

    public static float sin(float value) { return Mth.sin(value); }
    public static float cos(float value) { return Mth.cos(value); }
    public static float sqrt_float(float value) { return (float) Math.sqrt(value); }
    public static double sqrt_double(double value) { return Math.sqrt(value); }
    public static int floor_float(float value) { return Mth.floor(value); }
    public static int floor_double(double value) { return Mth.floor(value); }
    public static int ceiling_float_int(float value) { return Mth.ceil(value); }
    public static int ceiling_double_int(double value) { return Mth.ceil(value); }
    public static int abs_int(int value) { return Math.abs(value); }
    public static float abs_float(float value) { return Math.abs(value); }
    public static int abs_max(int first, int second) { return Math.max(Math.abs(first), Math.abs(second)); }
    public static float abs_max(float first, float second) { return Math.max(Math.abs(first), Math.abs(second)); }
    public static int clamp_int(int value, int min, int max) { return Mth.clamp(value, min, max); }
    public static float clamp_float(float value, float min, float max) { return Mth.clamp(value, min, max); }
    public static double clamp_double(double value, double min, double max) { return Mth.clamp(value, min, max); }
    public static double clampedLerp(double start, double end, double delta) { return Mth.clampedLerp(start, end, delta); }
    public static float clampedLerp(float start, float end, float delta) { return Mth.clampedLerp(start, end, delta); }
    public static double lerp(double delta, double start, double end) { return start + delta * (end - start); }
    public static float lerp(float delta, float start, float end) { return start + delta * (end - start); }
    public static double denormalizeClamp(double lower, double upper, double delta) { return delta < 0.0 ? lower : delta > 1.0 ? upper : lower + (upper - lower) * delta; }
    public static float wrapAngleTo180_float(float angle) { return Mth.wrapDegrees(angle); }
    public static double wrapAngleTo180_double(double angle) { return Mth.wrapDegrees(angle); }
    public static float normalizeAngle(float angle) { return Mth.wrapDegrees(angle); }
    public static float randomFloatRange(java.util.Random random, float min, float max) { return min + random.nextFloat() * (max - min); }
    public static double randomDoubleRange(java.util.Random random, double min, double max) { return min + random.nextDouble() * (max - min); }
    public static float fastInvSqrt(float value) { return (float) Mth.fastInvSqrt(value); }
    public static float atan2(float y, float x) { return (float) Mth.atan2(y, x); }
}
