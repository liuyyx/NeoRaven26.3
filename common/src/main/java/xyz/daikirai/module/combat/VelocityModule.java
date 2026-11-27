package xyz.daikirai.module.combat;

import net.minecraft.world.phys.Vec3;

import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.client.Chat;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.render.IndicatorsModule;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import xyz.daikirai.compat.LivingEvent;
import xyz.daikirai.compat.SubscribeEvent;

public class VelocityModule extends Module {
    public static SliderSetting horizontal, vertical, chance;
    public static ButtonSetting onlyWhileTargeting, disableWhileHoldingS;

    public VelocityModule(int key) {
        super("Velocity", Category.combat, key);
    }

    public void link() {
        horizontal = (SliderSetting) ModuleManager.setting(this, "Horizontal");
        vertical = (SliderSetting) ModuleManager.setting(this, "Vertical");
        chance = (SliderSetting) ModuleManager.setting(this, "Chance");
        onlyWhileTargeting = (ButtonSetting) ModuleManager.setting(this, "Only while targeting");
        disableWhileHoldingS = (ButtonSetting) ModuleManager.setting(this, "Disable while holding S");
    }

    @SubscribeEvent
    public void onLivingUpdate(LivingEvent.LivingUpdateEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.entity != mc.player || !Chat.inWorld()) {
            return;
        }
        if (ModuleManager.enabled("AntiKnockback") != null) {
            return;
        }
        if (mc.player.hurtDuration <= 0 || mc.player.hurtTime != mc.player.hurtDuration) {
            return;
        }
        if (Math.abs(System.currentTimeMillis() - PlayerUtils.lastFireballOnBlock) < 400L) {
            return;
        }
        if (onlyWhileTargeting.enabled && !PlayerUtils.targetMatches(1)) {
            return;
        }
        if (disableWhileHoldingS.enabled && mc.options.keyDown.isDown()) {
            return;
        }
        if (chance.getInput() != 100.0 && !(Math.random() < chance.getInput() / 100.0)) {
            return;
        }
        if (horizontal.getInput() != 100.0) {
            double d = horizontal.getInput() / 100.0;
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x * (d), mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z * (d)));
        }
        if (vertical.getInput() != 100.0) {
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y * (vertical.getInput() / 100.0), mc.player.getDeltaMovement().z));
        }
    }
}
