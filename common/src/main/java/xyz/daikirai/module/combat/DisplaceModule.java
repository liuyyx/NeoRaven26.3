package xyz.daikirai.module.combat;

import xyz.daikirai.compat.LegacyRender;

import net.minecraft.network.protocol.Packet;

import xyz.daikirai.client.Chat;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.SettingsModule;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.util.KeyUtils;
import xyz.daikirai.util.MathUtils;
import xyz.daikirai.util.PacketQueue;
import xyz.daikirai.util.WorldUtils;
import net.minecraft.client.Minecraft;
import xyz.daikirai.compat.gl.LegacyGL;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import xyz.daikirai.compat.MovingObjectPosition;
import xyz.daikirai.compat.MouseEvent;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.EntityJoinWorldEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.gl.GL11;

import java.util.Random;

public class DisplaceModule extends Module {
    public static DisplaceModule instance;
    public static SliderSetting modeSetting, angle, cooldown;
    public static ButtonSetting hideRotations, onlyKnockbackItems, overrideAttacks, playersOnly, renderArrow, manual, autoClicker, killAura;

    public enum Mode {
        Left, Right, Random, Void
    }

    public static Mode mode = Mode.Left;
    public static boolean rotate;
    private static boolean fromAimAssist;
    public static boolean queued;
    public static long lastAt;
    public static boolean holding;
    private static int holdTicks;
    private static int blinkTicks;
    public static int lastSide = -1;
    private static int side = -1;
    private static LivingEntity lastTarget;
    private static boolean arrow;
    private static long arrowAt;
    private static double arrowX, arrowY, arrowZ, dirX, dirZ;
    private static final Random RANDOM = new Random();

    public DisplaceModule(int key) {
        super("Displace", Category.combat, key);
        instance = this;
        this.lite = true;
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    public void link() {
        modeSetting = (SliderSetting) ModuleManager.setting(this, "Mode");
        angle = (SliderSetting) ModuleManager.setting(this, "Angle");
        cooldown = (SliderSetting) ModuleManager.setting(this, "Cooldown");
        hideRotations = (ButtonSetting) ModuleManager.setting(this, "Hide rotations");
        onlyKnockbackItems = (ButtonSetting) ModuleManager.setting(this, "Only knockback items");
        overrideAttacks = (ButtonSetting) ModuleManager.setting(this, "Override attacks");
        playersOnly = (ButtonSetting) ModuleManager.setting(this, "Players only");
        renderArrow = (ButtonSetting) ModuleManager.setting(this, "Render arrow");
        manual = (ButtonSetting) ModuleManager.setting(this, "Manual");
        autoClicker = (ButtonSetting) ModuleManager.setting(this, "AutoClicker");
        killAura = (ButtonSetting) ModuleManager.setting(this, "KillAura");
    }

    @Override
    public float[] getRotations(float yaw, float pitch) {
        if (!rotate) {
            return null;
        }
        rotate = false;
        if (fromAimAssist) {
            fromAimAssist = false;
            AimAssistModule.snap = true;
        }
        startBlink();
        KeyUtils.click(mc().options.keyAttack);
        return new float[]{mc().player.getYRot() + offset(), mc().player.getXRot()};
    }

    public static void rearm() {
        holdTicks = 3;
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        Minecraft mc = mc();
        if (e.button != 0 || !e.buttonstate || !Chat.inWorld()) {
            return;
        }
        if (!autoClicker.isToggled() && AutoClickerModule.clicking()) {
            return;
        }
        if (!manual.isToggled()) {
            return;
        }
        Entity entity = null;
        boolean aim = false;
        if (AimAssistModule.target != null && AimAssistModule.silentAim.isToggled()) {
            entity = AimAssistModule.target;
            aim = true;
        } else if (xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult) != null && xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY) {
            entity = xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).entityHit;
        }
        if (entity == null) {
            return;
        }
        if (canDisplace(entity, true, true)) {
            e.setCanceled(true);
            trigger(aim ? 1 : 0);
        } else if (overrideAttacks.isToggled() && canDisplace(entity, false, false)) {
            e.setCanceled(true);
        }
    }

    public static void clear() {
        lastAt = 0L;
    }

    public static float offset() {
        float f = (float) angle.getInput();
        if (side != -1) {
            if (side == 0) {
                f = -f;
            }
            side = -1;
        } else if (mode == Mode.Left || mode == Mode.Random && RANDOM.nextBoolean()) {
            f = -f;
        }
        f += MathUtils.randomFloat(-5.0f, 5.0f);
        if (renderArrow.isToggled() && lastTarget != null) {
            setArrow(lastTarget, f);
        }
        return f;
    }

    public static void startBlink() {
        if (hideRotations.isToggled()) {
            blinkTicks = 2;
            PacketQueue.open();
        }
    }

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent e) {
        if (e.entity == mc().player) {
            this.onDisable();
        }
    }

    @Override
    public void onDisable() {
        if (blinkTicks > 0) {
            blinkTicks = 0;
            PacketQueue.close();
        }
        holding = false;
        arrow = false;
        rotate = false;
        fromAimAssist = false;
        queued = false;
        holdTicks = 0;
        lastSide = -1;
        side = -1;
    }

    public static boolean canDisplace(Entity entity, boolean checkHurtTime, boolean checkCooldown) {
        Minecraft mc = mc();
        if (!(entity instanceof LivingEntity)) {
            return false;
        }
        if (checkHurtTime && (double) ((LivingEntity) entity).hurtTime > SettingsModule.hittableHurtTime.getInput()) {
            return false;
        }
        if (playersOnly.isToggled() && !(entity instanceof Player)) {
            return false;
        }
        int n = xyz.daikirai.compat.LegacyEnchants.knockback(mc.player.getMainHandItem());
        if (!mc.player.isSprinting() && n == 0) {
            return false;
        }
        if (onlyKnockbackItems.isToggled() && n == 0) {
            return false;
        }
        if (checkCooldown && (double) Math.abs(System.currentTimeMillis() - lastAt) < cooldown.getInput() * 1000.0 - 20.0) {
            return false;
        }
        if (mode == Mode.Void && (side = (lastSide = WorldUtils.dropSide(entity, lastSide))) == -1) {
            return false;
        }
        lastTarget = (LivingEntity) entity;
        return true;
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        Minecraft mc = mc();
        if (!arrow || !renderArrow.isToggled()) {
            return;
        }
        if (!Chat.inWorld()) {
            return;
        }
        long l = System.currentTimeMillis() - arrowAt;
        if (l > 600L) {
            arrow = false;
            return;
        }
        double d2;
        double d;
        double alpha = 1.0;
        d2 = (double) l / 100.0;
        d2 = d2 < 0.0 ? 0.0 : Math.min(d2, 1.0);
        d = d2 * d2 * (3.0 - 2.0 * d2);
        alpha *= 0.08 + 0.92 * d;
        if (l > 500L) {
            d2 = (double) (l - 500L) / 100.0;
            d2 = d2 < 0.0 ? 0.0 : Math.min(d2, 1.0);
            d = d2 * d2 * (3.0 - 2.0 * d2);
            alpha *= 1.0 - 0.92 * d;
        }
        d2 = (double) l / 450.0;
        d2 = d2 < 0.0 ? 0.0 : Math.min(d2, 1.0);
        d = 1.0 - d2;
        d2 = 1.0 - d * d * d;
        d = Math.sin((double) l * 0.015) * 0.02 * (0.4 + 0.6 * alpha);
        double dist = 0.8 * d2;
        double vx = xyz.daikirai.compat.LegacyRender.viewX(mc.getEntityRenderDispatcher());
        double vy = xyz.daikirai.compat.LegacyRender.viewY(mc.getEntityRenderDispatcher());
        double vz = xyz.daikirai.compat.LegacyRender.viewZ(mc.getEntityRenderDispatcher());
        double x = arrowX - vx + dirX * dist;
        double y = arrowY - vy + d;
        double z = arrowZ - vz + dirZ * dist;
        double yaw = Math.toDegrees(Math.atan2(-dirZ, dirX));
        int fill = (int) (225.0 * alpha) << 24 | 0xFFFFFF;
        int outline = (int) (255.0 * alpha) << 24 | 0xF6F6F6;
        int shadow = (int) (140.0 * alpha) << 24 | 0x5081A;
        LegacyGL.pushMatrix();
        LegacyGL.disableTexture2D();
        LegacyGL.enableBlend();
        LegacyGL.disableCull();
        LegacyGL.depthMask(false);
        GL11.glDisable(2929);
        LegacyGL.translate(x, y, z);
        LegacyGL.rotate((float) yaw, 0.0f, 1.0f, 0.0f);
        GL11.glPushMatrix();
        GL11.glTranslated(0.08 * 0.48, -0.08 * 0.24, -0.02);
        color(shadow);
        GL11.glBegin(7);
        GL11.glVertex3d(-0.2784 * 1.01, -0.0816 * 1.01, 0.0);
        GL11.glVertex3d(0.0 * 1.01, -0.0288 * 1.01, 0.0);
        GL11.glVertex3d(0.0 * 1.01, 0.0288 * 1.01, 0.0);
        GL11.glVertex3d(-0.2784 * 1.01, 0.0816 * 1.01, 0.0);
        GL11.glEnd();
        GL11.glBegin(4);
        GL11.glVertex3d(0.0, -0.144 * 1.01, 0.0);
        GL11.glVertex3d(0.288 * 1.01, 0.0, 0.0);
        GL11.glVertex3d(0.0, 0.144 * 1.01, 0.0);
        GL11.glEnd();
        GL11.glPopMatrix();
        color(fill);
        GL11.glBegin(7);
        GL11.glVertex3d(-0.2784, -0.0816, 0.0);
        GL11.glVertex3d(0.0, -0.0288, 0.0);
        GL11.glVertex3d(0.0, 0.0288, 0.0);
        GL11.glVertex3d(-0.2784, 0.0816, 0.0);
        GL11.glEnd();
        GL11.glBegin(4);
        GL11.glVertex3d(0.0, -0.144, 0.0);
        GL11.glVertex3d(0.288, 0.0, 0.0);
        GL11.glVertex3d(0.0, 0.144, 0.0);
        GL11.glEnd();
        GL11.glEnable(2848);
        GL11.glLineWidth(2.0f);
        color(outline);
        GL11.glBegin(2);
        GL11.glVertex3d(-0.2784, -0.0816, 0.0);
        GL11.glVertex3d(0.0, -0.0288, 0.0);
        GL11.glVertex3d(0.0, 0.0288, 0.0);
        GL11.glVertex3d(-0.2784, 0.0816, 0.0);
        GL11.glEnd();
        GL11.glBegin(2);
        GL11.glVertex3d(0.0, -0.144, 0.0);
        GL11.glVertex3d(0.288, 0.0, 0.0);
        GL11.glVertex3d(0.0, 0.144, 0.0);
        GL11.glEnd();
        GL11.glDisable(2848);
        LegacyGL.color(1.0f, 1.0f, 1.0f, 1.0f);
        GL11.glEnable(2929);
        LegacyGL.depthMask(true);
        LegacyGL.enableCull();
        LegacyGL.disableBlend();
        LegacyGL.enableTexture2D();
        LegacyGL.popMatrix();
    }

    private static void color(int c) {
        LegacyGL.color((float) (c >> 16 & 0xFF) / 255.0f, (float) (c >> 8 & 0xFF) / 255.0f, (float) (c & 0xFF) / 255.0f, (float) (c >> 24 & 0xFF) / 255.0f);
    }

    @Override
    public String getInfo() {
        return mode.name();
    }

    public static void trigger(int source) {
        if (source == 0) {
            rotate = true;
        } else if (source == 1) {
            fromAimAssist = true;
            rotate = true;
        } else if (source == 2) {
            queued = true;
        }
        lastAt = System.currentTimeMillis();
    }

    @Override
    public void onPreUpdate() {
        if (blinkTicks > 0 && --blinkTicks == 0) {
            PacketQueue.close();
        }
        if (killAura.isToggled() && KillAuraModule.target != null && canDisplace(KillAuraModule.target.entity, true, true)) {
            trigger(2);
        }
        if (holdTicks > 0) {
            holding = --holdTicks > 0;
        }
    }

    @Override
    public void onPostMotion() {
        rotate = false;
        queued = false;
    }

    @Override
    public void guiUpdate() {
        mode = Mode.values()[(int) modeSetting.getInput()];
    }

    private static void setArrow(LivingEntity entity, float f) {
        double d = Math.toRadians(mc().player.getYRot() + f);
        dirX = -Math.sin(d);
        dirZ = Math.cos(d);
        arrowX = entity.getX() + dirX * 0.8;
        arrowY = entity.getY() + 1.2;
        arrowZ = entity.getZ() + dirZ * 0.8;
        arrowAt = System.currentTimeMillis();
        arrow = true;
    }
}
