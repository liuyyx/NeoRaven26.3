package xyz.daikirai.module.minigames;

import xyz.daikirai.util.MathUtils;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import xyz.daikirai.compat.ClientChatReceivedEvent;

public class AutoRequeueModule extends Module {
    public static AutoRequeueModule instance;
    public static SliderSetting delay;
    private static String command;
    private static int ticks, waitTicks;

    public AutoRequeueModule(int key) {
        super("AutoRequeue", Category.minigames, key);
        instance = this;
    }

    public void link() {
        delay = (SliderSetting) ModuleManager.setting(this, "Delay");
    }

    @Override
    public void onChat(ClientChatReceivedEvent e, String s) {
        if (s.charAt(0) != 'Y' || !s.contains("Want to play again?")) {
            return;
        }
        command = xyz.daikirai.compat.LegacyChatStyles.runCommand(e.message);
        if (command != null) {
            waitTicks = (int) (delay.getInput() * 20.0 + (double) MathUtils.randomInt(1));
        }
    }

    @Override
    public void onPreUpdate() {
        if (command != null && ++ticks >= waitTicks) {
            PlayerUtils.sendChatMessage(command);
            instance.onDisable();
        }
    }

    @Override
    public void onDisable() {
        command = null;
        ticks = 0;
    }
}
