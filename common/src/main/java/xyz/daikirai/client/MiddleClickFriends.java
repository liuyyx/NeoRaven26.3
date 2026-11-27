package xyz.daikirai.client;

import xyz.daikirai.module.SettingsModule;
import net.minecraft.world.entity.LivingEntity;
import xyz.daikirai.compat.MouseEvent;

public final class MiddleClickFriends {
    private MiddleClickFriends() {
    }

    public static void onMouse(MouseEvent event) {
        if (!event.buttonstate || event.button != 2 || !SettingsModule.middleClickFriends.isToggled()) {
            return;
        }
        LivingEntity e = BotCheck.lookingAt(100.0);
        if (BotCheck.isBot(e) || Friends.addFriend(e.getName().getString())) {
            return;
        }
        Friends.removeFriend(e.getName().getString());
    }
}
