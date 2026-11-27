package xyz.daikirai.module.combat;

import xyz.daikirai.compat.LegacyPlayer;
import xyz.daikirai.compat.LegacyRender;

import net.minecraft.network.protocol.Packet;

import xyz.daikirai.util.PacketUtils;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.util.WorldUtils;
import xyz.daikirai.client.BotCheck;
import xyz.daikirai.client.Chat;
import xyz.daikirai.client.Friends;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.client.Minecraft;
import xyz.daikirai.compat.gl.LegacyGL;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemUseAnimation;
import xyz.daikirai.compat.AxisAlignedBB;
import xyz.daikirai.compat.MovingObjectPosition;
import net.minecraft.world.phys.Vec3;
import xyz.daikirai.compat.MouseEvent;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.EventPriority;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.ReflectionHelper;
import xyz.daikirai.compat.gl.GL11;

import java.util.List;

public class HitboxModule extends Module {
    public static SliderSetting multiplier;
    public static ButtonSetting playersOnly, showModifiedHitbox, weaponOnly;
    public static LivingEntity target;
    public static boolean pending;

    public HitboxModule(int key) {
        super("Hitbox", Category.combat, key);
    }

    public void link() {
        multiplier = (SliderSetting) ModuleManager.setting(this, "Multiplier");
        playersOnly = (ButtonSetting) ModuleManager.setting(this, "Players only");
        showModifiedHitbox = (ButtonSetting) ModuleManager.setting(this, "Show modified hitbox");
        weaponOnly = (ButtonSetting) ModuleManager.setting(this, "Weapon only");
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onMouse(MouseEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (!(e.buttonstate && e.button == 0 && Chat.inWorld() && !multiplier.isAtMin() && mc.gui.screen() == null) || PlayerUtils.isBlocking()) {
            return;
        }
        if (xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult) == null || xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY) {
            return;
        }
        if (weaponOnly.enabled && !PlayerUtils.holdingWeapon()) {
            return;
        }
        LivingEntity e2 = this.pick();
        if (e2 == null) {
            return;
        }
        if (e2 instanceof Player) {
            if (Friends.isFriend(e2.getName().getString())) {
                return;
            }
        } else if (playersOnly.enabled) {
            return;
        }
        e.setCanceled(true);
        target = e2;
        pending = true;
    }

    @Override
    public void onPreUpdateAlways() {
        if (pending) {
            attackPending();
        }
    }

    private static void attackPending() {
        Minecraft mc = Minecraft.getInstance();
        pending = false;
        if (!PacketUtils.noAttackPlaceOrDig() || target == null || mc.level.getEntity(target.getId()) == null) {
            return;
        }
        if (mc.gui.screen() != null || PlayerUtils.isBlocking()) {
            return;
        }
        PlayerUtils.attack(target, false);
    }

    @Override
    public void onDisable() {
        pending = false;
        target = null;
    }

    private void drawBox(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        EntityRenderDispatcher rm = mc.getEntityRenderDispatcher();
        double x = entity.xOld + (entity.getX() - entity.xOld) * (double) pt - xyz.daikirai.compat.LegacyRender.viewX(rm);
        double y = entity.yOld + (entity.getY() - entity.yOld) * (double) pt - xyz.daikirai.compat.LegacyRender.viewY(rm);
        double z = entity.zOld + (entity.getZ() - entity.zOld) * (double) pt - xyz.daikirai.compat.LegacyRender.viewZ(rm);
        float f = (float) ((double) 0.1D * multiplier.getInput());
        AxisAlignedBB bb = xyz.daikirai.compat.AxisAlignedBB.from(entity.getBoundingBox().inflate(f, f, f));
        AxisAlignedBB box = new AxisAlignedBB(bb.minX - entity.getX() + x, bb.minY - entity.getY() + y, bb.minZ - entity.getZ() + z,
                bb.maxX - entity.getX() + x, bb.maxY - entity.getY() + y, bb.maxZ - entity.getZ() + z);
        GL11.glBlendFunc(770, 771);
        GL11.glEnable(3042);
        GL11.glDisable(3553);
        GL11.glDisable(2929);
        GL11.glDepthMask(false);
        LegacyGL.color(1.0f, 1.0f, 1.0f, 1.0f);
        GL11.glEnable(2848);
        GL11.glLineWidth(2.0f);
        xyz.daikirai.compat.LegacyRender.drawSelectionBox(box);
        GL11.glDisable(2848);
        LegacyGL.color(1.0f, 1.0f, 1.0f, 1.0f);
        GL11.glEnable(3553);
        GL11.glEnable(2929);
        GL11.glDepthMask(true);
        GL11.glDisable(3042);
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (!showModifiedHitbox.enabled || !Chat.inWorld()) {
            return;
        }
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity) || entity == mc.player) continue;
            if (entity instanceof ArmorStand || entity.isInvisible() || ((LivingEntity) entity).deathTime != 0) continue;
            this.drawBox(entity);
        }
    }

    private LivingEntity pick() {
        Minecraft mc = Minecraft.getInstance();
        double d = PlayerUtils.attackReach();
        Vec3 eyes = mc.player.getEyePosition(1.0f);
        Vec3 look = BotCheck.look(mc.player.getYRot(), mc.player.getXRot());
        Vec3 end = eyes.add(look.x * d, look.y * d, look.z * d);
        List<Entity> list = xyz.daikirai.compat.LegacyWorld.getEntitiesWithinAABBExcludingEntity(mc.level, mc.getCameraEntity(), xyz.daikirai.compat.AxisAlignedBB.from(mc.getCameraEntity().getBoundingBox()).addCoord(look.x * d, look.y * d, look.z * d).inflate(1.0, 1.0, 1.0));
        for (Entity entity : list) {
            if (!(entity instanceof LivingEntity)) continue;
            if (!xyz.daikirai.compat.LegacyPlayer.canCollide(entity)) continue;
            if (((LivingEntity) entity).deathTime != 0) continue;
            float f = (float) ((double) 0.1D * multiplier.getInput());
            AxisAlignedBB box = xyz.daikirai.compat.AxisAlignedBB.from(entity.getBoundingBox().inflate(f, f, f));
            MovingObjectPosition mop = xyz.daikirai.compat.LegacyHit.intercept(box, eyes, end);
            if (mop == null || !WorldUtils.clearLine(eyes, mop.hitVec)) continue;
            return (LivingEntity) entity;
        }
        return null;
    }
}
