package xyz.daikirai.compat;

import net.minecraft.client.OptionInstance;
import net.minecraft.sounds.SoundSource;

/** 1.8 GameSettings.Options facade over 26.3 OptionInstance. */
public final class GameSettings {
    private final net.minecraft.client.Options delegate;
    public boolean fullScreen;

    public GameSettings(net.minecraft.client.Options delegate) {
        this.delegate = delegate;
        sync();
    }

    public void sync() {
        fullScreen = delegate != null && delegate.fullscreen().get();
    }

    public enum Options {
        FOV(1, 110),
        GAMMA(1, 1),
        RENDER_DISTANCE(1, 32),
        FRAMERATE_LIMIT(1, 260),
        GRAPHICS(1, 4),
        AMBIENT_OCCLUSION(1, 1),
        RENDER_CLOUDS(1, 3),
        PARTICLES(1, 3),
        VIEW_BOBBING(1, 1),
        ENTITY_SHADOWS(1, 1),
        SENSITIVITY(1, 1),
        INVERT_MOUSE(1, 1),
        TOUCHSCREEN(1, 1),
        CHAT_VISIBILITY(1, 3),
        CHAT_OPACITY(1, 1),
        CHAT_SCALE(1, 1),
        CHAT_WIDTH(1, 1),
        CHAT_HEIGHT_FOCUSED(1, 1),
        CHAT_HEIGHT_UNFOCUSED(1, 1),
        CHAT_COLOR(1, 1),
        CHAT_LINKS(1, 1),
        CHAT_LINKS_PROMPT(1, 1),
        REDUCED_DEBUG_INFO(1, 1),
        GUI_SCALE(1, 4),
        FORCE_UNICODE_FONT(1, 1),
        USE_VBO(1, 1);

        private final float min;
        private final float max;

        Options(float min, float max) {
            this.min = min;
            this.max = max;
        }

        public String getEnumString() {
            return "options." + name().toLowerCase(java.util.Locale.ROOT);
        }

        public float getValueMax() {
            return max;
        }

        public float getValueMin() {
            return min;
        }

        public float normalizeValue(float value) {
            if (max <= min) return 0.0F;
            return Math.max(0.0F, Math.min(1.0F, (value - min) / (max - min)));
        }

        public float denormalizeValue(float value) {
            return min + (max - min) * Math.max(0.0F, Math.min(1.0F, value));
        }

        private OptionInstance<?> instance(GameSettings settings) {
            net.minecraft.client.Options options = settings.delegate;
            if (options == null) return null;
            return switch (this) {
                case FOV -> options.fov();
                case GAMMA -> options.gamma();
                case RENDER_DISTANCE -> options.renderDistance();
                case FRAMERATE_LIMIT -> options.framerateLimit();
                case GRAPHICS -> options.graphicsPreset();
                case AMBIENT_OCCLUSION -> options.ambientOcclusion();
                case RENDER_CLOUDS -> options.cloudStatus();
                case PARTICLES -> options.particles();
                case VIEW_BOBBING -> options.bobView();
                case ENTITY_SHADOWS -> options.entityShadows();
                case SENSITIVITY -> options.sensitivity();
                case INVERT_MOUSE -> options.invertMouseY();
                case CHAT_VISIBILITY -> options.chatVisibility();
                case CHAT_OPACITY -> options.chatOpacity();
                case CHAT_SCALE -> options.chatScale();
                case CHAT_WIDTH -> options.chatWidth();
                case CHAT_HEIGHT_FOCUSED -> options.chatHeightFocused();
                case CHAT_HEIGHT_UNFOCUSED -> options.chatHeightUnfocused();
                case CHAT_COLOR -> options.chatColors();
                case CHAT_LINKS -> options.chatLinks();
                case CHAT_LINKS_PROMPT -> options.chatLinksPrompt();
                case REDUCED_DEBUG_INFO -> options.reducedDebugInfo();
                case GUI_SCALE -> options.guiScale();
                case FORCE_UNICODE_FONT -> options.forceUnicodeFont();
                default -> null;
            };
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public boolean getOptionOrdinalValue(Options option) {
        OptionInstance instance = option.instance(this);
        if (instance == null) return false;
        Object value = instance.get();
        if (value instanceof Boolean b) return b;
        if (value instanceof Number n) return n.intValue() != 0;
        return false;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public float getOptionFloatValue(Options option) {
        OptionInstance instance = option.instance(this);
        if (instance == null) return 0.0F;
        Object value = instance.get();
        if (value instanceof Number n) return n.floatValue();
        if (value instanceof Boolean b) return b ? 1.0F : 0.0F;
        if (value instanceof Enum<?> e) {
            int count = e.getDeclaringClass().getEnumConstants().length;
            return count <= 1 ? 0.0F : e.ordinal() / (float) (count - 1);
        }
        return 0.0F;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public void setOptionValue(Options option, int direction) {
        OptionInstance instance = option.instance(this);
        if (instance == null) return;
        Object value = instance.get();
        if (value instanceof Boolean b) {
            instance.set(!b);
        } else if (value instanceof Enum<?> e) {
            Object[] values = e.getDeclaringClass().getEnumConstants();
            int next = Math.floorMod(e.ordinal() + direction, values.length);
            instance.set(values[next]);
        } else if (value instanceof Integer n) {
            instance.set(Math.max((int) option.getValueMin(), n + direction));
        } else if (value instanceof Double d) {
            instance.set(d + direction * 0.05D);
        }
        sync();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public void setOptionFloatValue(Options option, float value) {
        OptionInstance instance = option.instance(this);
        if (instance == null) return;
        Object current = instance.get();
        if (current instanceof Double) {
            instance.set((double) value);
        } else if (current instanceof Integer) {
            instance.set(Math.round(value));
        } else if (current instanceof Boolean) {
            instance.set(value >= 0.5F);
        } else if (current instanceof Enum<?> e) {
            Object[] values = e.getDeclaringClass().getEnumConstants();
            int index = Math.round(value * (values.length - 1));
            instance.set(values[Math.max(0, Math.min(values.length - 1, index))]);
        }
        sync();
    }

    public String getKeyBinding(Options option) {
        return option.getEnumString();
    }

    /** Localized 26.3 caption; the enum strings are legacy 1.8 keys. */
    public String getOptionLabel(Options option) {
        OptionInstance instance = option.instance(this);
        return instance == null ? option.getEnumString() : instance.toString();
    }

    public float getSoundLevel(SoundSource source) {
        return delegate == null ? 0.0F : delegate.getSoundSourceVolume(source);
    }

    public void setSoundLevel(SoundSource source, float value) {
        if (delegate != null) delegate.getSoundSourceOptionInstance(source).set((double) value);
    }

    public void saveOptions() {
        if (delegate != null) delegate.save();
    }

    public void sendSettingsToServer() {
        if (delegate != null) delegate.broadcastOptions();
    }
}
