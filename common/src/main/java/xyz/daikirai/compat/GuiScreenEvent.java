package xyz.daikirai.compat;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;

import java.util.List;

public abstract class GuiScreenEvent extends Event {
    public final Screen gui;

    protected GuiScreenEvent(Screen gui, boolean cancellable) {
        super(cancellable);
        this.gui = gui;
    }

    public abstract static class InitGuiEvent extends GuiScreenEvent {
        public final List<AbstractWidget> buttonList;

        protected InitGuiEvent(Screen gui, List<AbstractWidget> buttonList, boolean cancellable) {
            super(gui, cancellable);
            this.buttonList = buttonList;
        }

        public static final class Pre extends InitGuiEvent {
            public Pre(Screen gui, List<AbstractWidget> buttonList) {
                super(gui, buttonList, true);
            }
        }

        public static final class Post extends InitGuiEvent {
            public Post(Screen gui, List<AbstractWidget> buttonList) {
                super(gui, buttonList, false);
            }
        }
    }

    public abstract static class KeyboardInputEvent extends GuiScreenEvent {
        public final int keyCode;
        public final int scanCode;
        public final int modifiers;
        public final int action;

        protected KeyboardInputEvent(Screen gui, int keyCode, int scanCode, int modifiers, int action, boolean cancellable) {
            super(gui, cancellable);
            this.keyCode = keyCode;
            this.scanCode = scanCode;
            this.modifiers = modifiers;
            this.action = action;
        }

        public static final class Pre extends KeyboardInputEvent {
            public Pre(Screen gui, int keyCode, int scanCode, int modifiers, int action) {
                super(gui, keyCode, scanCode, modifiers, action, true);
            }
        }

        public static final class Post extends KeyboardInputEvent {
            public Post(Screen gui, int keyCode, int scanCode, int modifiers, int action) {
                super(gui, keyCode, scanCode, modifiers, action, false);
            }
        }
    }

    public abstract static class MouseInputEvent extends GuiScreenEvent {
        public final int button;
        public final boolean buttonstate;
        public final double mouseX;
        public final double mouseY;
        public final int dwheel;

        protected MouseInputEvent(Screen gui, int button, boolean buttonstate,
                                  double mouseX, double mouseY, int dwheel, boolean cancellable) {
            super(gui, cancellable);
            this.button = button;
            this.buttonstate = buttonstate;
            this.mouseX = mouseX;
            this.mouseY = mouseY;
            this.dwheel = dwheel;
        }

        public static final class Pre extends MouseInputEvent {
            public Pre(Screen gui, int button, boolean buttonstate, double mouseX, double mouseY) {
                this(gui, button, buttonstate, mouseX, mouseY, 0);
            }

            public Pre(Screen gui, int button, boolean buttonstate, double mouseX, double mouseY, int dwheel) {
                super(gui, button, buttonstate, mouseX, mouseY, dwheel, true);
            }
        }

        public static final class Post extends MouseInputEvent {
            public Post(Screen gui, int button, boolean buttonstate, double mouseX, double mouseY) {
                this(gui, button, buttonstate, mouseX, mouseY, 0);
            }

            public Post(Screen gui, int button, boolean buttonstate, double mouseX, double mouseY, int dwheel) {
                super(gui, button, buttonstate, mouseX, mouseY, dwheel, false);
            }
        }
    }

    public abstract static class DrawScreenEvent extends GuiScreenEvent {
        public final int mouseX;
        public final int mouseY;
        public final float renderPartialTicks;

        protected DrawScreenEvent(Screen gui, int mouseX, int mouseY, float renderPartialTicks, boolean cancellable) {
            super(gui, cancellable);
            this.mouseX = mouseX;
            this.mouseY = mouseY;
            this.renderPartialTicks = renderPartialTicks;
        }

        public static final class Pre extends DrawScreenEvent {
            public Pre(Screen gui, int mouseX, int mouseY, float renderPartialTicks) {
                super(gui, mouseX, mouseY, renderPartialTicks, true);
            }
        }

        public static final class Post extends DrawScreenEvent {
            public Post(Screen gui, int mouseX, int mouseY, float renderPartialTicks) {
                super(gui, mouseX, mouseY, renderPartialTicks, false);
            }
        }
    }

    public abstract static class ActionPerformedEvent extends GuiScreenEvent {
        public final AbstractWidget button;

        protected ActionPerformedEvent(Screen gui, AbstractWidget button, boolean cancellable) {
            super(gui, cancellable);
            this.button = button;
        }

        public static final class Pre extends ActionPerformedEvent {
            public Pre(Screen gui, AbstractWidget button) {
                super(gui, button, true);
            }
        }

        public static final class Post extends ActionPerformedEvent {
            public Post(Screen gui, AbstractWidget button) {
                super(gui, button, false);
            }
        }
    }
}
