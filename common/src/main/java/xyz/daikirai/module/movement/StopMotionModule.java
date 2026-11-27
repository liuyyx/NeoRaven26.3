package xyz.daikirai.module.movement;

import net.minecraft.world.phys.Vec3;

import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import net.minecraft.client.Minecraft;

public class StopMotionModule extends Module {
    public static ButtonSetting stopX, stopY, stopZ;

    public StopMotionModule(int key) {
        super("Stop Motion", Category.movement, key);
    }

    public void link() {
        stopX = (ButtonSetting) ModuleManager.setting(this, "Stop X");
        stopY = (ButtonSetting) ModuleManager.setting(this, "Stop Y");
        stopZ = (ButtonSetting) ModuleManager.setting(this, "Stop Z");
    }

    @Override
    public void onEnable() {
        Minecraft mc = Minecraft.getInstance();
        if (stopX.enabled) mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(0.0, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
        if (stopY.enabled) mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, 0.0, mc.player.getDeltaMovement().z));
        if (stopZ.enabled) mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, 0.0));
        this.disable();
    }
}
