package xyz.daikirai.compat;

import net.minecraft.resources.Identifier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import xyz.daikirai.compat.gl.LegacyGL;
import xyz.daikirai.graphics.LuminRenderSystem;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** The 1.8 screen lifecycle hosted by a 26.3 Screen and an offscreen RenderPearl target. */
public abstract class NeoRavenScreen extends Screen {
    protected final Minecraft mc = Minecraft.getInstance();
    protected static final net.minecraft.client.gui.Font fontRendererObj = Minecraft.getInstance().font;
    public final List<GuiButton> buttonList = new ArrayList<>();
    private LuminRenderSystem.LuminRenderTarget neoraven$target;
    private boolean neoraven$closed;

    protected NeoRavenScreen() {
        super(Component.literal("NeoRaven"));
        xyz.daikirai.module.Category.ensureIcons();
    }

    protected NeoRavenScreen(Component title) {
        super(title);
    }

    @Override
    protected void init() {
        neoraven$closed = false;
        buttonList.clear();
        initGui();
        for (GuiButton button : buttonList) {
            if (button.getParent() == null) {
                addRenderableWidget(button);
            }
        }
    }

    protected void initGui() {
    }

    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        if (mc == null || neoraven$closed) {
            super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
            return;
        }
        int framebufferWidth = Math.max(1, mc.getWindow().getWidth());
        int framebufferHeight = Math.max(1, mc.getWindow().getHeight());
        LuminRenderSystem.LuminRenderTarget target = neoraven$target;
        if (target == null) {
            target = LuminRenderSystem.LuminRenderTarget.createWithDepth(
                    "screen_" + Integer.toHexString(System.identityHashCode(this)), framebufferWidth, framebufferHeight);
            neoraven$target = target;
        } else {
            target.resize(framebufferWidth, framebufferHeight);
        }
        if (target == null) {
            super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
            return;
        }

        target.clear();
        LuminRenderSystem.setActiveTarget(target);
        LegacyGL.beginFrame();
        try {
            LuminRenderSystem.applyOrthoProjection();
            drawScreen(mouseX, mouseY, partialTicks);
            LegacyGL.endFrame();
        } finally {
            LuminRenderSystem.setActiveTarget(null);
        }
        graphics.blit(target.getIdentifier(), 0, 0, width, height, 0.0F, 1.0F, 1.0F, 0.0F);
        ItemGuiQueue.flush(graphics);
        Render2DQueue.flush(graphics);
        super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        boolean handled = super.mouseClicked(event, doubleClick);
        try {
            mouseClicked((int) event.x(), (int) event.y(), MouseButtons.toLwjgl2(event.button()));
        } catch (IOException ignored) {
        }
        return true;
    }

    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        super.mouseReleased(event);
        mouseReleased((int) event.x(), (int) event.y(), MouseButtons.toLwjgl2(event.button()));
        return true;
    }

    protected void mouseReleased(int mouseX, int mouseY, int state) {
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        boolean handled = super.mouseDragged(event, dragX, dragY);
        mouseClickMove((int) event.x(), (int) event.y(), MouseButtons.toLwjgl2(event.button()), 0L);
        return handled;
    }

    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        handleMouseInput();
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    public void handleMouseInput() {
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int legacyKey = KeyCodes.toLwjgl2(event.key());
        keyTyped((char) event.keycode(), legacyKey);
        if (legacyKey == xyz.daikirai.compat.lwjgl.Keyboard.KEY_ESCAPE) {
            return super.keyPressed(event);
        }
        return true;
    }

    protected void keyTyped(char typedChar, int keyCode) {
    }

    public void onGuiClosed() {
    }

    @Override
    public void removed() {
        neoraven$closed = true;
        onGuiClosed();
        super.removed();
        if (neoraven$target != null) {
            if (LuminRenderSystem.getActiveTarget() == neoraven$target) {
                LuminRenderSystem.setActiveTarget(null);
            }
            neoraven$target.close();
            neoraven$target = null;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return doesGuiPauseGame();
    }

    public boolean doesGuiPauseGame() {
        return true;
    }

    public void drawHorizontalLine(int x1, int x2, int y, int color) {
    }

    public int getStringWidth(String text) {
        return font.width(text);
    }

    public void drawHoveringText(java.util.List<String> lines, int x, int y) {
    }

    public void drawEntityOnScreen(int x, int y, int scale, float yaw, float pitch, net.minecraft.world.entity.Entity entity) {
    }

    public void drawBackground(int tint) {
    }

    public void actionPerformed(GuiButton button) {
    }

    public void setWorldAndResolution(Minecraft minecraft, int width, int height) {
        this.width = width;
        this.height = height;
        this.init(width, height);
    }

    public void updateScreen() {
    }

    public void drawDefaultBackground() {
        drawRect(0, 0, width, height, 0xC0101010);
    }

    public static void drawRect(int left, int top, int right, int bottom, int color) {
        xyz.daikirai.compat.Render2DQueue.rect(left, top, right, bottom, color);
    }

    public static boolean isShiftKeyDown() {
        return isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_LSHIFT)
                || isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_RSHIFT);
    }

    public static boolean isCtrlKeyDown() {
        return isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_LCONTROL)
                || isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_RCONTROL);
    }

    private static boolean isKeyDown(int sdlKey) {
        return com.mojang.blaze3d.platform.InputConstants.isKeyDown(sdlKey);
    }

    public static String getClipboardString() {
        return Minecraft.getInstance().keyboardHandler.getClipboard();
    }

    public static void setClipboardString(String text) {
        Minecraft.getInstance().keyboardHandler.setClipboard(text);
    }
}
