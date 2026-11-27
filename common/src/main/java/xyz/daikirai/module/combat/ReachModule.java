package xyz.daikirai.module.combat;

import xyz.daikirai.util.MathUtils;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.client.BotCheck;
import xyz.daikirai.client.Chat;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import xyz.daikirai.compat.Blocks;
import xyz.daikirai.compat.AxisAlignedBB;
import net.minecraft.core.BlockPos;
import xyz.daikirai.compat.MovingObjectPosition;
import net.minecraft.world.phys.Vec3;
import xyz.daikirai.compat.MouseEvent;
import xyz.daikirai.compat.SubscribeEvent;

import java.util.List;

public class ReachModule extends Module {
    public static ReachModule instance;
    public static SliderSetting min, max;
    public static ButtonSetting weaponOnly, movingOnly, sprintOnly, hitThroughBlocks;

    public ReachModule(int key) {
        super("Reach", Category.combat, key);
        instance = this;
    }

    public void link() {
        min = (SliderSetting) ModuleManager.setting(this, "Min");
        max = (SliderSetting) ModuleManager.setting(this, "Max");
        weaponOnly = (ButtonSetting) ModuleManager.setting(this, "Weapon only");
        movingOnly = (ButtonSetting) ModuleManager.setting(this, "Moving only");
        sprintOnly = (ButtonSetting) ModuleManager.setting(this, "Sprint only");
        hitThroughBlocks = (ButtonSetting) ModuleManager.setting(this, "Hit through blocks");
    }

    @Override
    public void guiUpdate() {
        SliderSetting.order(min, max);
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (!e.buttonstate || e.button < 0 || !Chat.inWorld() || AutoClickerModule.clickingLeft()) {
            return;
        }
        pick(true);
    }

    @Override
    public boolean overrideMouseOver() {
        return pick(false);
    }

    public static boolean pick(boolean fromClick) {
        Minecraft mc = Minecraft.getInstance();
        if (!fromClick && !(instance != null && instance.isEnabled())) {
            return false;
        }
        if (weaponOnly.enabled && !PlayerUtils.holdingWeapon()) {
            return false;
        }
        if (movingOnly.enabled && !PlayerUtils.isMoving()) {
            return false;
        }
        if (sprintOnly.enabled && !mc.player.isSprinting()) {
            return false;
        }
        if (!hitThroughBlocks.enabled && xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult) != null) {
            BlockPos p = xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).getBlockPos();
            if (p != null && mc.level.getBlockState(p).getBlock() != Blocks.air) {
                return false;
            }
        }
        Object[] hit = rayTrace(MathUtils.randomBetween(min, max));
        if (hit == null) {
            return false;
        }
        Entity entity = (Entity) hit[0];
        mc.hitResult = new MovingObjectPosition(entity, (Vec3) hit[1]).toHitResult();
        mc.crosshairPickEntity = entity;
        return true;
    }

    public static Object[] rayTrace(double d) {
        Minecraft mc = Minecraft.getInstance();
        Entity viewer = mc.getCameraEntity();
        Entity found = null;
        if (viewer == null) {
            return null;
        }
        Vec3 eyes = viewer.getEyePosition(1.0f);
        Vec3 look = BotCheck.look(mc.player.getYRot(), mc.player.getXRot());
        Vec3 end = eyes.add(look.x * d, look.y * d, look.z * d);
        Vec3 hitVec = null;
        List<Entity> list = xyz.daikirai.compat.LegacyWorld.getEntitiesWithinAABBExcludingEntity(mc.level, viewer, AxisAlignedBB.from(viewer.getBoundingBox()).addCoord(look.x * d, look.y * d, look.z * d).inflate(1.0, 1.0, 1.0));
        double best = d;
        for (Entity e : list) {
            double dist;
            if (!e.isPickable()) continue;
            float f = 0.1F;
            AxisAlignedBB box = xyz.daikirai.compat.AxisAlignedBB.from(e.getBoundingBox().inflate(f, f, f));
            MovingObjectPosition mop = xyz.daikirai.compat.LegacyHit.intercept(box, eyes, end);
            if (box.isVecInside(eyes)) {
                if (!(0.0 < best) && best != 0.0) continue;
                found = e;
                hitVec = mop == null ? eyes : mop.hitVec;
                best = 0.0;
                continue;
            }
            if (mop == null || !((dist = eyes.distanceTo(mop.hitVec)) < best) && best != 0.0) continue;
            if (e == viewer.getRootVehicle()) {
                if (best != 0.0) continue;
                found = e;
                hitVec = mop.hitVec;
                continue;
            }
            found = e;
            hitVec = mop.hitVec;
            best = dist;
        }
        if (best < d && !(found instanceof LivingEntity) && !(found instanceof ItemFrame)) {
            found = null;
        }
        if (found == null || hitVec == null) {
            return null;
        }
        return new Object[]{found, hitVec};
    }
}
