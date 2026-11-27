package xyz.daikirai.compat;

import net.minecraft.client.gui.screens.Screen;

public final class GuiOpenEvent extends Event {
    public Screen gui;

    public GuiOpenEvent(Screen gui) {
        super(true);
        this.gui = gui;
    }
}
