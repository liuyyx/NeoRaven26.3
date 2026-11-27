package xyz.daikirai.module.combat;

import net.minecraft.world.phys.Vec3;

import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

public class ReduceModule extends Module {
    public static ReduceModule instance;
    public static SliderSetting attackReduction, chance;

    public ReduceModule(int key) {
        super("Reduce", Category.combat, key);
        instance = this;
    }

    public void link() {
        attackReduction = (SliderSetting) ModuleManager.setting(this, "Attack reduction");
        chance = (SliderSetting) ModuleManager.setting(this, "Chance");
    }

    @Override
    public void onAttackSlowdown(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        double d;
        if (chance.getInput() != 100.0 && (d = Math.random()) >= chance.getInput() / 100.0) {
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x * (0.6), mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z * (0.6)));
            return;
        }
        d = (100.0 - (double) ((float) attackReduction.getInput())) / 100.0;
        mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x * (d), mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
        mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z * (d)));
        mc.player.setSprinting(false);
    }
}
