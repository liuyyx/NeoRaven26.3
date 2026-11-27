package xyz.daikirai.module.render;

import xyz.daikirai.compat.LegacyRender;
import xyz.daikirai.compat.LegacyText;

import net.minecraft.client.Minecraft;

import xyz.daikirai.client.Chat;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.module.setting.Setting;
import xyz.daikirai.gui.onyx.material.Material;
import xyz.daikirai.gui.onyx.material.Theme;
import xyz.daikirai.gui.onyx.render.M3MiningProgress;
import java.util.ArrayList;
import xyz.daikirai.util.BlockUtils;
import xyz.daikirai.util.RenderUtils;
import xyz.daikirai.util.Strings;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import xyz.daikirai.compat.gl.LegacyGL;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import xyz.daikirai.compat.MovingObjectPosition;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.ReflectionHelper;
import xyz.daikirai.compat.lwjgl.Mouse;

import java.lang.reflect.Field;
import java.text.DecimalFormat;

public class BreakProgressModule extends Module {
    public enum Mode {
        Percentage, Seconds, Raw, Circle
    }

    public static Mode mode = Mode.Percentage;
    public static SliderSetting modeSetting;
    public static ButtonSetting showManual, showBedAura, fadeIn;
    private final M3MiningProgress circle = new M3MiningProgress();
    private SliderSetting circleStyle;
    private ArrayList<Setting> textSettings;
    private String text;
    private float progress;
    private BlockPos pos;
    private final DecimalFormat format = new DecimalFormat("0.00");

    public BreakProgressModule(int key) {
        super("BreakProgress", Category.render, key);
    }

    public void link() {
        modeSetting = (SliderSetting) setting( "Mode");
        showManual = (ButtonSetting) setting( "Show Manual");
        showBedAura = (ButtonSetting) setting( "Show BedAura");
        fadeIn = (ButtonSetting) setting( "Fade in");
        circleStyle = (SliderSetting) setting("Circle style");
        textSettings = new ArrayList<Setting>(settings);
        textSettings.remove(circleStyle);
    }

    private Setting setting(String name) {
        for (Setting s : settings) if (s.getName().equals(name)) return s;
        throw new IllegalStateException("BreakProgress has no setting " + name);
    }

    @Override public ArrayList<Setting> getSettings() {
        return textSettings == null || modeSetting != null && (int)modeSetting.getInput() == Mode.Circle.ordinal()
                ? settings : textSettings;
    }
    @Override public ArrayList<Setting> persistedSettings() { return settings; }

    @Override
    public void guiUpdate() {
        Mode next=Mode.values()[Math.max(0,Math.min(Mode.values().length-1,(int)modeSetting.getInput()))];
        if(mode==Mode.Circle && next!=mode)circle.close();
        mode=next;
    }

    private void updateText() {
        switch (mode) {
            case Circle:
                this.text = (int)(100.0 * Material.clamp(this.progress,0,1)) + "%";
                break;
            case Percentage:
                this.text = (int) (100.0 * (double) this.progress) + "%";
                break;
            case Seconds: {
                float f = BlockUtils.breakSpeed(mc.level.getBlockState(this.pos).getBlock(), mc.player.getMainHandItem(), false);
                double d = (double) ((1.0f - this.progress) / f) / 20.0;
                this.text = Strings.round(d, 1) + "s";
                break;
            }
            case Raw:
                this.text = this.format.format(this.progress);
        }
    }

    @Override
    public void onUpdate() {
        guiUpdate();
        if (mc.player.getAbilities().instabuild || !mc.player.getAbilities().mayBuild) {
            this.reset();
            return;
        }
        if (showBedAura.isToggled() && xyz.daikirai.module.player.BedAuraModule.progress != 0.0f && xyz.daikirai.module.player.BedAuraModule.target != null) {
            this.progress = Math.min(1.0f, xyz.daikirai.module.player.BedAuraModule.progress);
            this.pos = xyz.daikirai.module.player.BedAuraModule.target;
            this.updateText();
            return;
        }
        if (!showManual.isToggled() || xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult) == null || xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK || !Mouse.isButtonDown(0)) {
            this.reset();
            return;
        }
        this.progress = mc.gameMode.getDestroyStage() / 10.0F;
        if (this.progress == 0.0f) {
            this.reset();
            return;
        }
        this.pos = xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).getBlockPos();
        this.updateText();
    }

    @Override
    public void onDisable() {
        this.reset();
    }

    private void reset() {
        circle.close();
        this.progress = 0.0f;
        this.pos = null;
        this.text = "";
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        guiUpdate();
        if (this.progress == 0.0f || this.pos == null || !Chat.inWorld()) {
            return;
        }
        EntityRenderDispatcher rm = mc.getEntityRenderDispatcher();
        double d = (double) this.pos.getX() + 0.5 - xyz.daikirai.compat.LegacyRender.viewX(rm);
        double d2 = (double) this.pos.getY() + 0.5 - xyz.daikirai.compat.LegacyRender.viewY(rm);
        double d3 = (double) this.pos.getZ() + 0.5 - xyz.daikirai.compat.LegacyRender.viewZ(rm);
        LegacyGL.pushMatrix();
        LegacyGL.translate((float) d, (float) d2, (float) d3);
        LegacyGL.rotate(-xyz.daikirai.compat.LegacyRender.viewYaw(rm), 0.0f, 1.0f, 0.0f);
        LegacyGL.rotate(xyz.daikirai.compat.LegacyRender.viewPitch(rm), 1.0f, 0.0f, 0.0f);
        LegacyGL.scale(-0.02266667f, -0.02266667f, -0.02266667f);
        LegacyGL.depthMask(false);
        LegacyGL.disableDepth();
        if(mode==Mode.Circle)this.text=(int)(100.0*Material.clamp(progress,0,1))+"%";
        int n = xyz.daikirai.compat.LegacyText.getStringWidth(Minecraft.getInstance().font, this.text) / -2;
        LegacyGL.disableAlpha();
        LegacyGL.enableBlend();
        LegacyGL.tryBlendFuncSeparate(770, 771, 1, 0);
        if(mode==Mode.Circle) {
            float opacity=(fadeIn.isToggled()?26+214*Material.clamp(progress,0,1):240)/255.0F;
            circle.draw(0,0,32,(int)circleStyle.getInput(),Material.clamp(progress,0,1),Theme.scheme().primary,opacity);
        }
        if (fadeIn.isToggled()) {
            int alpha = 26 + (int) ((float) (240 - 26) * this.progress);
            xyz.daikirai.compat.LegacyText.drawString(Minecraft.getInstance().font, this.text, (float) n, (float) -3, RenderUtils.withAlpha(-1, alpha), true);
        } else {
            xyz.daikirai.compat.LegacyText.drawString(Minecraft.getInstance().font, this.text, (float) n, (float) -3, RenderUtils.withAlpha(-1, 240), true);
        }
        LegacyGL.disableBlend();
        LegacyGL.enableAlpha();
        LegacyGL.enableDepth();
        LegacyGL.depthMask(true);
        LegacyGL.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyGL.popMatrix();
    }
}
