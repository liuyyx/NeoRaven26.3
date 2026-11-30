package xyz.daikirai.module.render;

import xyz.daikirai.compat.gl.LegacyGL;
import xyz.daikirai.compat.gl.OpenGlHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.gui.onyx.render.Shader;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.ColorSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.util.Render3D;
import xyz.daikirai.util.RenderUtils;

public final class GlowEspModule extends Module {
    private ColorSetting color;
    private ButtonSetting players, mobs, renderSelf;
    private SliderSetting radius;
    private Shader halo;

    public GlowEspModule(int key) { super("Glow ESP", Category.render, key); }

    @Override
    public void link() {
        color = (ColorSetting) ModuleManager.setting(this, "Color");
        players = (ButtonSetting) ModuleManager.setting(this, "Players");
        mobs = (ButtonSetting) ModuleManager.setting(this, "Mobs");
        renderSelf = (ButtonSetting) ModuleManager.setting(this, "Render self");
        radius = (SliderSetting) ModuleManager.setting(this, "Glow radius");
    }

    private boolean accepts(Entity entity) {
        if (entity == mc.player) return Render3D.showSelf(renderSelf);
        return entity instanceof LivingEntity && entity != mc.getCameraEntity()
                && !(entity instanceof ArmorStand) && entity.isAlive() && !entity.isInvisible()
                && (entity instanceof Player ? players.isToggled() : mobs.isToggled())
                && Render3D.isVisible(entity);
    }

    @SubscribeEvent
    public void render(RenderWorldLastEvent event) {
        if (mc.level == null || mc.player == null || !OpenGlHelper.isFramebufferEnabled()
                || (!players.isToggled() && !mobs.isToggled() && !Render3D.showSelf(renderSelf))) return;
        if (!OpenGlHelper.shadersSupported) {
            int rgb = color.color();
            for (Entity entity : mc.level.entitiesForRendering()) {
                if (entity instanceof LivingEntity && accepts(entity)) {
                    Render3D.entityBox(entity, 2, rgb, event.partialTicks);
                }
            }
            return;
        }
        if (halo == null) halo = Shader.load("onyx_entity_glow", "onyx_jump_glass");
        if (!halo.valid()) return;
        int rgb = color.color();
        PlayerESPModule.renderMask(event.partialTicks, mc.level.entitiesForRendering(), this::accepts, entity -> rgb, mask -> {
            LegacyGL.disableAlpha();
            halo.use();
            halo.uniform1i("mask", 0);
            halo.uniform2f("texel", 1F / mask.framebufferTextureWidth, 1F / mask.framebufferTextureHeight);
            halo.uniform1f("radius", (float) radius.getInput());
            halo.uniform3f("tint", (rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F);
            LegacyGL.bindTexture(mask.framebufferTexture);
            RenderUtils.screenQuad();
            LegacyGL.bindTexture(0);
        });
    }
}
