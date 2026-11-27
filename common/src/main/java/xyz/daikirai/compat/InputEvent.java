package xyz.daikirai.compat;

public abstract class InputEvent extends Event {
    public static final class KeyInputEvent extends InputEvent {
        public final int key;
        public final int scanCode;
        public final int action;
        public final int modifiers;

        public KeyInputEvent(int key, int scanCode, int action, int modifiers) {
            this.key = key;
            this.scanCode = scanCode;
            this.action = action;
            this.modifiers = modifiers;
        }
    }
}
