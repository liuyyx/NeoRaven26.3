package xyz.daikirai.gui.onyx.hud;

import net.minecraft.network.chat.Component;

/** Access to the actual packet-updated vanilla header/footer, including server resets. */
public interface TabListData {
    Component onyx$header();
    Component onyx$footer();
}
