package xyz.daikirai.module.render;

import xyz.daikirai.client.BotCheck;
import xyz.daikirai.client.Chat;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.util.Render3D;
import xyz.daikirai.util.RenderUtils;
import net.minecraft.world.entity.player.Player;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.SubscribeEvent;

import java.awt.Color;

public class TracersModule extends Module {
    public static SliderSetting lineWidth, red, green, blue;
    public static ButtonSetting showInvis, rainbow;
    private int color = 0;
    private boolean viewBobbing;

    public TracersModule(int key) {
        super("Tracers", Category.render, key);
    }

    public void link() {
        showInvis = (ButtonSetting) ModuleManager.setting(this, "Show invis");
        lineWidth = (SliderSetting) ModuleManager.setting(this, "Line width");
        red = (SliderSetting) ModuleManager.setting(this, "Red");
        green = (SliderSetting) ModuleManager.setting(this, "Green");
        blue = (SliderSetting) ModuleManager.setting(this, "Blue");
        rainbow = (ButtonSetting) ModuleManager.setting(this, "Rainbow");
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        if (!Chat.inWorld()) {
            return;
        }
        int n = rainbow.isToggled() ? RenderUtils.rainbow(2L, 0L) : this.color;
        float f = (float) lineWidth.getInput();
        for (Player p : mc.level.players()) {
            if (p == mc.player || p.deathTime != 0 || !showInvis.isToggled() && p.isInvisible()) continue;
            if (BotCheck.isBot(p)) continue;
            Render3D.tracer(p, f, n, e.partialTicks);
        }
    }

    @Override
    public void onEnable() {
        this.bobView().set(mc.options.bobView().get());
        if (this.bobView().get()) {
            mc.options.bobView().set(false);
        }
    }

    @Override
    public void onUpdate() {
        if (mc.options.bobView().get()) {
            mc.options.bobView().set(false);
        }
    }

    @Override
    public void onDisable() {
        mc.options.bobView().set(this.bobView().get());
    }

    @Override
    public void guiUpdate() {
        this.color = new Color((int) red.getInput(), (int) green.getInput(), (int) blue.getInput()).getRGB();
    }
}
