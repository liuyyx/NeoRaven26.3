package xyz.daikirai.module.render;

import xyz.daikirai.compat.LegacyTeams;

import xyz.daikirai.client.BotCheck;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.util.EspShaders;
import xyz.daikirai.util.GlowShader;
import xyz.daikirai.util.Render3D;
import xyz.daikirai.util.RenderUtils;
import xyz.daikirai.util.Theme;
import net.minecraft.client.gui.Font;
import xyz.daikirai.compat.gl.LegacyGL;
import xyz.daikirai.compat.gl.OpenGlHelper;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import xyz.daikirai.compat.LegacyFramebuffer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;
import xyz.daikirai.compat.gl.GL11;

import java.awt.Color;

public class PlayerESPModule extends Module {
    public enum Type {
        None(0), Outline(-1), Outline_Light_Glow(-2), Outline_Heavy_Glow(-3), Box(1), Shaded(2), _2D(3), Ring(6);

        public final int mode;

        Type(int mode) {
            this.mode = mode;
        }
    }

    public static PlayerESPModule instance;
    public static SliderSetting typeSetting, red, green, blue;
    public static ButtonSetting disableInLobby, rainbow, healthBar, redOnDamage, renderSelf, teamColor, showInvis;
    public static Type type = Type.Outline;
    public static int color;
    public static boolean shaderPass;
    private static LegacyFramebuffer framebuffer;
    private int lastR, lastG, lastB;

    public PlayerESPModule(int key) {
        super("PlayerESP", Category.render, key);
        instance = this;
    }

    public void link() {
        typeSetting = (SliderSetting) ModuleManager.setting(this, "Type");
        red = (SliderSetting) ModuleManager.setting(this, "Red");
        green = (SliderSetting) ModuleManager.setting(this, "Green");
        blue = (SliderSetting) ModuleManager.setting(this, "Blue");
        disableInLobby = (ButtonSetting) ModuleManager.setting(this, "Disable in lobby");
        rainbow = (ButtonSetting) ModuleManager.setting(this, "Rainbow");
        healthBar = (ButtonSetting) ModuleManager.setting(this, "Health bar");
        redOnDamage = (ButtonSetting) ModuleManager.setting(this, "Red on damage");
        renderSelf = (ButtonSetting) ModuleManager.setting(this, "Render self");
        teamColor = (ButtonSetting) ModuleManager.setting(this, "Team color");
        showInvis = (ButtonSetting) ModuleManager.setting(this, "Show invis");
    }

    @Override
    public void guiUpdate() {
        type = Type.values()[(int) typeSetting.getInput()];
        int r = (int) red.getInput();
        int g = (int) green.getInput();
        int b = (int) blue.getInput();
        if (r != this.lastR || g != this.lastG || b != this.lastB) {
            this.lastR = r;
            this.lastG = g;
            this.lastB = b;
            color = new Color(this.lastR, this.lastG, this.lastB).getRGB();
        }
    }

    public static boolean shouldRender(Entity e) {
        return !(!renderSelf.isToggled() && e == mc.player || BotCheck.aboveSpawn(e) || BotCheck.isBot(e, true));
    }

    public static int color(LivingEntity e, float pt) {
        int n = teamColor.isToggled() && e instanceof Player ? teamColor(e) : (rainbow.isToggled() ? 0 : color);
        if (redOnDamage.isToggled() && e.hurtTime > 1) {
            if (n == 0) {
                n = RenderUtils.rainbow(2L, 0L);
            }
            float f2 = (float) e.hurtTime - pt;
            double d = Math.max(0.0, Math.min(1.0, (double) (f2 - 1.0f) / 7.0));
            n = RenderUtils.blendInt(Theme.FLARE.first.getRGB(), n, d);
        }
        return n;
    }

    public static int teamColor(LivingEntity e) {
        String s;
        PlayerTeam team;
        int n = 0xFFFFFF;
        if (e instanceof Player && (team = (PlayerTeam) e.getTeam()) != null) {
            n = 0xFFFFFF;
        }
        return 0xFF000000 | n & 0xFFFFFF;
    }

    public static boolean isShader() {
        return type.mode < 0;
    }

    public static void render(LivingEntity e, float pt) {
        int n = color(e, pt);
        if (healthBar.isToggled()) {
            Render3D.entityBox(e, 4, n, pt);
        }
        if (type != Type.None && !isShader()) {
            Render3D.entityBox(e, type.mode, n, pt);
        } else if (type != Type.None && !EspShaders.valid(EspShaders.outline())) {
            // The outline/glow modes are legacy shader passes. Vulkan has no GL shader context;
            // keep the module visible with a shaded box instead of silently drawing nothing.
            Render3D.entityBox(e, 2, n, pt);
        }
    }

    private static LegacyFramebuffer framebuffer() {
        if (framebuffer == null || framebuffer.getWindow().getWidth() != mc.getWindow().getWidth() || framebuffer.getWindow().getHeight() != mc.getWindow().getHeight()) {
            if (framebuffer != null) {
                framebuffer.deleteFramebuffer();
            }
            framebuffer = new LegacyFramebuffer(mc.getWindow().getWidth(), mc.getWindow().getHeight(), false);
            framebuffer.setFramebufferFilter(9728);
        }
        return framebuffer;
    }

    public static void renderShader(float pt) {
        if (!EspShaders.valid(EspShaders.outline())) return;
        renderMask(pt, mc.level.players(), player -> player == mc.player ? Render3D.showSelf(renderSelf)
                : player.deathTime == 0 && (showInvis.isToggled() || !player.isInvisible()) && shouldRender(player), player -> {
            int rgb = color(player, pt);
            return rgb == 0 ? RenderUtils.rainbow(2L, 0L) : rgb;
        }, mask -> {
            if (type != Type.Outline) GlowShader.get().render(mask, 2, type == Type.Outline_Light_Glow ? 1.5f : 6.5f);
            EspShaders.outline(mask, 2.0f, 0.1f);
        });
    }

    static <E extends Entity> void renderMask(float pt, Iterable<E> entities,
            java.util.function.Predicate<E> accepts, java.util.function.ToIntFunction<E> color,
            java.util.function.Consumer<LegacyFramebuffer> composite) {
        if (!OpenGlHelper.isFramebufferEnabled() || !EspShaders.valid(EspShaders.fill())) {
            return;
        }
        LegacyFramebuffer fb = framebuffer();
        EntityRenderDispatcher rm = mc.getEntityRenderDispatcher();
        boolean drew = false;
        int mode = GL11.glGetInteger(2976);
        GL11.glMatrixMode(5889);
        GL11.glPushMatrix();
        GL11.glMatrixMode(5888);
        GL11.glPushMatrix();
        try {
            fb.framebufferClear();
            fb.bindFramebuffer(false);
            Render3D.setupCamera(pt);
            LegacyGL.disableLighting();
            LegacyGL.disableBlend();
            LegacyGL.enableAlpha();
            LegacyGL.alphaFunc(516, 0.001f);
            LegacyGL.depthMask(false);
            LegacyGL.setActiveTexture(OpenGlHelper.lightmapTexUnit);
            LegacyGL.disableTexture2D();
            LegacyGL.setActiveTexture(OpenGlHelper.defaultTexUnit);
            LegacyGL.enableTexture2D();
            LegacyGL.color(1.0f, 1.0f, 1.0f, 1.0f);
            shaderPass = true;
            for (E entity : entities) {
                if (!accepts.test(entity)) continue;
                EspShaders.useFill(color.applyAsInt(entity));
                EspShaders.fill().stop();
                drew = true;
            }
            shaderPass = false;
            xyz.daikirai.compat.LegacyRender.disableLightmap();
            xyz.daikirai.compat.LegacyFramebuffer.main(mc).bindFramebuffer(false);
            Render3D.setupOverlay();
            if (drew) {
                LegacyGL.disableDepth();
                LegacyGL.depthMask(false);
                LegacyGL.disableLighting();
                LegacyGL.disableCull();
                LegacyGL.enableTexture2D();
                LegacyGL.enableBlend();
                LegacyGL.tryBlendFuncSeparate(770, 771, 1, 0);
                LegacyGL.color(1.0f, 1.0f, 1.0f, 1.0f);
                composite.accept(fb);
            }
        } finally {
            EspShaders.fill().stop();
            shaderPass = false;
            xyz.daikirai.compat.LegacyFramebuffer.main(mc).bindFramebuffer(false);
            GL11.glMatrixMode(5888);
            GL11.glPopMatrix();
            GL11.glMatrixMode(5889);
            GL11.glPopMatrix();
            GL11.glMatrixMode(mode);
            LegacyGL.setActiveTexture(OpenGlHelper.defaultTexUnit);
            LegacyGL.enableTexture2D();
            LegacyGL.enableDepth();
            LegacyGL.depthMask(true);
            LegacyGL.enableCull();
            LegacyGL.enableAlpha();
            LegacyGL.alphaFunc(516, 0.1f);
            LegacyGL.disableBlend();
        }
    }
}
