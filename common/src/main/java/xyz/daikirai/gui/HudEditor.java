package xyz.daikirai.gui;

import xyz.daikirai.module.ClickGuiModule;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.util.Blur;
import xyz.daikirai.util.RenderUtils;
import net.minecraft.client.gui.Gui;
import xyz.daikirai.compat.NeoRavenScreen;

import java.io.IOException;

public class HudEditor extends NeoRavenScreen {
    private int startX;
    private int startY;

    public void closed(int x, int y) {
        if (x != this.startX || y != this.startY) {
            xyz.daikirai.client.Profiles.markModified();
        }
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (key == 1 || key == ModuleManager.gui.getKeycode()) {
            this.mc.gui.setScreen(null);
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void drawScreen(int x, int y, float p) {
        if (ClickGuiModule.darkBackground.isToggled()) {
            drawRect(0, 0, this.width, this.height, -1089466352);
        }
        if (ClickGuiModule.backgroundBlur.getInput() > 0.0 && Blur.supported()) {
            Blur.get().startStencil();
            xyz.daikirai.compat.Render2DQueue.rect(0, 0, RenderUtils.scaledWidth, RenderUtils.scaledHeight, -1);
            Blur.get().render(2, ClickGuiModule.blurStrength);
        }
        try {
            this.handleMouseInput();
        } catch (Exception ignored) {
        }
        int wy = this.height + 18 - 30;
        Watermark.render(4, wy, false);
        super.drawScreen(x, y, p);
    }

    public void initPos(int x, int y) {
        this.startX = x;
        this.startY = y;
    }

    @Override
    public void updateScreen() {
        ClickGuiModule.updateMovement();
    }
}
