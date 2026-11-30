package xyz.daikirai.render.furiah.render;

import xyz.daikirai.compat.LegacyRender;

import net.minecraft.client.Minecraft;
import xyz.daikirai.compat.gl.OpenGlHelper;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import xyz.daikirai.compat.gl.GL11;
import xyz.daikirai.render.furiah.fx.FxFrame;
import xyz.daikirai.render.furiah.fx.kit.KitTextures;
import xyz.daikirai.render.furiah.fx.pass.FxPass;
import xyz.daikirai.render.furiah.setting.ThemeTint;

public final class FuriahRender {
    private static boolean warmed;
    private final GlSave state = new GlSave();
    private final Minecraft mc = Minecraft.getInstance();

    public void draw(Camera camera, int color, boolean throughWalls, Runnable draw) {
        // The effect renderer records through fixed-function OpenGL. Vulkan has no GL context, and
        // a raw GL call aborts the JVM before Java can catch it.
        if (!OpenGlHelper.shadersSupported) {
            return;
        }
        state.save();
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try (ThemeTint.Scope tint = ThemeTint.use(color)) {
            if (OpenGlHelper.shadersSupported) OpenGlHelper.glUseProgram(0);
            Textures.ensureLoaded();
            if (!warmed) {
                KitTextures.warmUp();
                warmed = true;
            }
            KitTextures.uploadReady();
            RenderState.begin(throughWalls);
            try {
                camera.captureModelView();
                Vfx.setCamera(camera);
                FxFrame.nextFrame();
                draw.run();
            } finally {
                RenderState.end();
            }
        } finally {
            try {
                state.restore();
            } finally {
                GL11.glPopAttrib();
            }
        }
    }

    public void fill(FxFrame frame, Camera camera, float pt, float dt, long now) {
        EntityRenderDispatcher rm = mc.getEntityRenderDispatcher();
        Entity view = mc.getCameraEntity();
        frame.cam = camera;
        frame.viewX = xyz.daikirai.compat.LegacyRender.viewX(rm);
        frame.viewY = xyz.daikirai.compat.LegacyRender.viewY(rm);
        frame.viewZ = xyz.daikirai.compat.LegacyRender.viewZ(rm);
        frame.eyeX = frame.viewX + camera.getX();
        frame.eyeY = frame.viewY + camera.getY();
        frame.eyeZ = frame.viewZ + camera.getZ();
        frame.partialTicks = pt;
        frame.dt = dt;
        frame.now = now;
        frame.frameId = FxFrame.currentFrame();
        frame.world = mc.level;
        frame.firstPerson = view == mc.player && xyz.daikirai.compat.LegacyCamera.thirdPersonView(mc.options) == 0;
        frame.preview = false;
    }

    public void fillPreview(FxFrame frame, Camera camera, float dt, long now) {
        frame.cam = camera;
        frame.viewX = frame.viewY = frame.viewZ = 0;
        frame.eyeX = camera.getX();
        frame.eyeY = camera.getY();
        frame.eyeZ = camera.getZ();
        frame.partialTicks = 1;
        frame.dt = dt;
        frame.now = now;
        frame.frameId = FxFrame.currentFrame();
        frame.world = null;
        frame.firstPerson = false;
        frame.preview = true;
    }

    public static void pass(FxPass pass) {
        RenderState.decal(false);
        if (pass == FxPass.GLOW) RenderState.additive();
        else RenderState.translucent(pass == FxPass.SOLID);
    }
}
