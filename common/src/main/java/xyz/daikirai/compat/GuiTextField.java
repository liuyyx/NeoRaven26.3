package xyz.daikirai.compat;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public class GuiTextField extends EditBox {
    public int xPosition;
    public int yPosition;
    public int width;
    public int height;
    public boolean visible = true;
    private boolean enabled = true;

    public GuiTextField(int id, Font font, int x, int y, int width, int height) {
        super(font, x, y, width, height, Component.empty());
        this.xPosition = x;
        this.yPosition = y;
        this.width = width;
        this.height = height;
    }

    public void setText(String text) { setValue(text); }
    public String getText() { return getValue(); }
    public void setMaxStringLength(int length) { setMaxLength(length); }
    public int getMaxStringLength() { return 32; }
    public void setEnableBackgroundDrawing(boolean enabled) { setBordered(enabled); }
    public void setDisabledTextColour(int color) { setTextColorUneditable(color); }
    public void drawTextBox() { }
    public void updateCursorCounter() { }
    public void textboxKeyTyped(char typedChar, int keyCode) { }
    public void setEnabled(boolean enabled) { this.enabled = enabled; setEditable(enabled); }
    public boolean getEnabled() { return enabled; }
    public int getSelectionEnd() { return getCursorPosition(); }
    public void setSelectionPos(int position) { setHighlightPos(position); }

    public void syncPosition() {
        setX(xPosition);
        setY(yPosition);
        setWidth(width);
        setHeight(height);
    }

    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        return super.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(
                mouseX, mouseY, new net.minecraft.client.input.MouseButtonInfo(button, 0)), false);
    }

    public void mouseReleased(int mouseX, int mouseY, int button) {
        super.mouseReleased(new net.minecraft.client.input.MouseButtonEvent(
                mouseX, mouseY, new net.minecraft.client.input.MouseButtonInfo(button, 0)));
    }
}
