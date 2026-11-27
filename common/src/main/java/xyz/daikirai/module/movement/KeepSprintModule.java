package xyz.daikirai.module.movement;

import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public class KeepSprintModule extends Module {
    public static KeepSprintModule instance;
    public static SliderSetting slow;
    public static ButtonSetting disableWhileJumping, disableSprinting, onlyReduceReachHits;

    public KeepSprintModule(int key) {
        super("KeepSprint", Category.movement, key);
        instance = this;
    }

    public void link() {
        slow = (SliderSetting) ModuleManager.setting(this, "Slow");
        disableWhileJumping = (ButtonSetting) ModuleManager.setting(this, "Disable while jumping");
        disableSprinting = (ButtonSetting) ModuleManager.setting(this, "Disable sprinting");
        onlyReduceReachHits = (ButtonSetting) ModuleManager.setting(this, "Only reduce reach hits");
    }

    @Override
    public void onAttackSlowdown(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        boolean vanilla = false;
        if (disableWhileJumping.enabled && !xyz.daikirai.compat.LegacyPackets.onGround(mc.player)) {
            vanilla = true;
        } else if (onlyReduceReachHits.enabled && !mc.player.getAbilities().instabuild) {
            double d = -1.0;
            Vec3 eyes = mc.player.getEyePosition(1.0f);
            if (xyz.daikirai.module.ModuleManager.enabled("KillAura") != null && xyz.daikirai.module.combat.KillAuraModule.hasTarget()) {
                d = eyes.distanceTo(xyz.daikirai.module.combat.KillAuraModule.target.entity.getEyePosition(1.0f));
            } else if (xyz.daikirai.module.combat.ReachModule.instance != null && xyz.daikirai.module.combat.ReachModule.instance.isEnabled() && xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult) != null) {
                d = eyes.distanceTo(xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).hitVec);
            }
            if (d != -1.0 && d <= 3.0) {
                vanilla = true;
            }
        }
        if (vanilla) {
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x * (0.6), mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z * (0.6)));
        } else {
            float f = (100.0f - (float) slow.getInput()) / 100.0f;
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x * ((double) f), mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z * ((double) f)));
        }
        mc.player.setSprinting(!vanilla && !disableSprinting.enabled);
    }
}
