package xyz.daikirai.gui;

import net.minecraft.world.phys.Vec3;
import xyz.daikirai.gui.onyx.material.Scheme;
import xyz.daikirai.module.Module;

/** Offscreen module preview; the RenderPearl implementation is restored in the rendering phase. */
final class VisualPreviewScene {
    static final float ASPECT = 256.0F / 320.0F;

    int render(Module selected, Scheme scheme, float deltaSeconds) {
        return 0;
    }

    static void blit(int texture, float x, float y, float width, float height, float alpha) {
    }

    void close() {
    }

    static Vec3 trailPath(double time) {
        return Vec3.ZERO;
    }
}
