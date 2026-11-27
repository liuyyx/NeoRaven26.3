package xyz.daikirai.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class GuiButton extends Button {
    public int id;
    public int xPosition;
    public int yPosition;
    public boolean enabled = true;
    public boolean visible = true;
    public String displayString;

    public GuiButton(int id, int x, int y, int width, int height, String text) {
        super(x, y, width, height, Component.literal(text == null ? "" : text), button -> {
        }, DEFAULT_NARRATION);
        this.id = id;
        this.xPosition = x;
        this.yPosition = y;
        this.displayString = text == null ? "" : text;
    }

    @Override
    public void onPress(net.minecraft.client.input.InputWithModifiers input) {
        if (!enabled) return;
        Screen screen = Minecraft.getInstance().gui.screen();
        if (screen instanceof NeoRavenScreen neo) {
            neo.actionPerformed(this);
        }
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        setX(xPosition);
        setY(yPosition);
        active = enabled;
        int top = active ? (isMouseOver(mouseX, mouseY) ? 0xFF5A6070 : 0xFF303540) : 0xFF202020;
        int bottom = active ? (isMouseOver(mouseX, mouseY) ? 0xFF464C5A : 0xFF252932) : 0xFF181818;
        graphics.fill(getX(), getY(), getX() + width, getY() + height, top);
        graphics.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, bottom);
        int color = active ? 0xFFFFFFFF : 0xFF808080;
        graphics.text(Minecraft.getInstance().font, displayString,
                getX() + (width - Minecraft.getInstance().font.width(displayString)) / 2,
                getY() + (height - 8) / 2, color);
    }

    public boolean mousePressed(Minecraft minecraft, int mouseX, int mouseY) {
        return enabled && visible && mouseX >= xPosition && mouseY >= yPosition
                && mouseX < xPosition + width && mouseY < yPosition + height;
    }

    public boolean isMouseOver(int mouseX, int mouseY) {
        return mouseX >= xPosition && mouseY >= yPosition
                && mouseX < xPosition + width && mouseY < yPosition + height;
    }

    public void drawButton(Minecraft minecraft, int mouseX, int mouseY) {
    }

    public Screen getParent() {
        return null;
    }
}
