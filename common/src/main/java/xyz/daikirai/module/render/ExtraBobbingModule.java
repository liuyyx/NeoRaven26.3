package xyz.daikirai.module.render;

import xyz.daikirai.compat.LegacyInput;

import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.SliderSetting;

public class ExtraBobbingModule extends Module {
    public static SliderSetting offset;
    private boolean previousBobbing;

    public ExtraBobbingModule(int key) {
        super("Extra Bobbing", Category.render, key);
    }

    public void link() {
        offset = (SliderSetting) ModuleManager.setting(this, "Offset");
    }

    @Override
    public void onUpdate() {
        if (!mc.options.bobView().get()) {
            mc.options.bobView().set(true);
        }
        if (xyz.daikirai.compat.LegacyInput.forward(mc.player) != 0.0f || xyz.daikirai.compat.LegacyInput.strafe(mc.player) != 0.0f) {
            
        }
    }

    @Override
    public void onDisable() {
        mc.options.bobView().set(this.previousBobbing);
    }

    @Override
    public void onEnable() {
        this.previousBobbing = mc.options.bobView().get();
        if (!this.previousBobbing) {
            mc.options.bobView().set(true);
        }
    }
}
