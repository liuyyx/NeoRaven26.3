package xyz.daikirai.compat;

import net.minecraft.client.renderer.entity.EntityRenderDispatcher;

import java.util.IdentityHashMap;
import java.util.Map;

/** Viewer-position overrides for code that still speaks EntityRenderDispatcher. */
public final class LegacyRender {
    private static final Map<EntityRenderDispatcher, Override> OVERRIDES = new IdentityHashMap<>();

    private LegacyRender() {
    }

    public static double viewX(EntityRenderDispatcher dispatcher) {
        Override o = OVERRIDES.get(dispatcher);
        if (o != null) return o.x;
        return dispatcher == null || dispatcher.camera == null ? 0.0D : dispatcher.camera.position().x;
    }

    public static double viewY(EntityRenderDispatcher dispatcher) {
        Override o = OVERRIDES.get(dispatcher);
        if (o != null) return o.y;
        return dispatcher == null || dispatcher.camera == null ? 0.0D : dispatcher.camera.position().y;
    }

    public static double viewZ(EntityRenderDispatcher dispatcher) {
        Override o = OVERRIDES.get(dispatcher);
        if (o != null) return o.z;
        return dispatcher == null || dispatcher.camera == null ? 0.0D : dispatcher.camera.position().z;
    }

    public static void setViewX(EntityRenderDispatcher dispatcher, double x) { override(dispatcher).x = x; }
    public static void setViewY(EntityRenderDispatcher dispatcher, double y) { override(dispatcher).y = y; }
    public static void setViewZ(EntityRenderDispatcher dispatcher, double z) { override(dispatcher).z = z; }

    public static void setView(EntityRenderDispatcher dispatcher, double x, double y, double z) {
        Override o = override(dispatcher);
        o.x = x;
        o.y = y;
        o.z = z;
    }

    public static float viewYaw(EntityRenderDispatcher dispatcher) {
        return dispatcher == null || dispatcher.camera == null ? 0.0F : dispatcher.camera.yRot();
    }

    public static float viewPitch(EntityRenderDispatcher dispatcher) {
        return dispatcher == null || dispatcher.camera == null ? 0.0F : dispatcher.camera.xRot();
    }

    public static void setupOverlayRendering() {
    }

    public static void enableLightmap() {
    }

    public static void drawEntityOnScreen(int x, int y, int scale, float yaw, float pitch, Object entity) {
    }

    public static void resetEquippedProgress() {
    }

    public static boolean isVisible() {
        return true;
    }

    public static void disableLightmap() {
    }

    public static void drawSelectionBox(Object box) {
    }

    public static void clear(EntityRenderDispatcher dispatcher) {
        OVERRIDES.remove(dispatcher);
    }

    private static Override override(EntityRenderDispatcher dispatcher) {
        return OVERRIDES.computeIfAbsent(dispatcher, key -> new Override());
    }

    private static final class Override {
        double x;
        double y;
        double z;
    }
}
