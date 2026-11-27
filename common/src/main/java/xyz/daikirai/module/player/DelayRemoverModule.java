package xyz.daikirai.module.player;

import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import xyz.daikirai.compat.ReflectionHelper;

public class DelayRemoverModule extends Module {
    public static ButtonSetting hitreg, jumpTicks;

    public DelayRemoverModule(int key) {
        super("Delay Remover", Category.player, key);
    }

    public void link() {
        hitreg = (ButtonSetting) ModuleManager.setting(this, "1.7 hitreg");
        jumpTicks = (ButtonSetting) ModuleManager.setting(this, "Remove jump ticks");
    }

    @Override
    public void onUpdate() {
        Minecraft mc = Minecraft.getInstance();
        if (hitreg.enabled) {
            try {
                ReflectionHelper.setPrivateValue(Minecraft.class, mc, 0, "leftClickCounter", "field_71429_W");
            } catch (Exception ignored) {
            }
        }
        if (jumpTicks.enabled) {
            try {
                int n = ReflectionHelper.getPrivateValue(LivingEntity.class, mc.player, "jumpTicks", "field_70773_bE");
                if (n > 3) {
                    ReflectionHelper.setPrivateValue(LivingEntity.class, mc.player, 3, "jumpTicks", "field_70773_bE");
                }
            } catch (Exception ignored) {
            }
        }
    }
}
