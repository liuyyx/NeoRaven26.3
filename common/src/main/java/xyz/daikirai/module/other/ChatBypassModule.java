package xyz.daikirai.module.other;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.util.PacketUtils;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Substitutes visually similar letters in outgoing chat so simple word filters no longer match.
 *
 * <p>The module is called from {@code Hooks.onSendPacket} for plain chat packets. Replacing the
 * packet is intentional: {@code ServerboundChatPacket} is a record, so the message cannot be
 * mutated in place. The replacement is sent through {@link PacketUtils#sendNoEvent} and the
 * original send is cancelled.</p>
 */
public final class ChatBypassModule extends Module {
    private static final String[] LOOKALIKES = {
            "aeopcxyisjkhmtbg", "аеорсхуіѕјкһмтЬɡ"
    };
    private static final Set<String> FILTERED = new HashSet<String>(Arrays.asList(
            "fuck", "shit", "bitch", "ass", "asshole", "dick", "pussy", "nigga", "nigger",
            "retard", "rape", "kys", "cum", "sex", "porn", "slut", "whore", "fag", "faggot",
            "bastard", "cunt", "douche", "jackass", "motherfucker", "twat"));

    private ButtonSetting onlyFiltered;

    public ChatBypassModule(int key) {
        super("Chat Bypass", Category.other, key);
    }

    @Override
    public void link() {
        onlyFiltered = (ButtonSetting) ModuleManager.setting(this, "Only filter known words");
    }

    @Override
    public boolean onSendPacket(Packet<?> packet) {
        if (!(packet instanceof ServerboundChatPacket chat)) {
            return true;
        }
        String message = chat.message();
        if (message.isEmpty() || message.charAt(0) == '/') {
            return true;
        }
        String replaced = onlyFiltered != null && onlyFiltered.isToggled()
                ? replaceFiltered(message) : replaceAll(message);
        if (replaced.equals(message)) {
            return true;
        }
        PacketUtils.sendNoEvent(xyz.daikirai.compat.LegacyPackets.chat(replaced));
        return false;
    }

    private static String replaceAll(String message) {
        StringBuilder out = new StringBuilder(message.length());
        for (int i = 0; i < message.length(); i++) {
            out.append(substitute(message.charAt(i)));
        }
        return out.toString();
    }

    private String replaceFiltered(String message) {
        String lower = message.toLowerCase(Locale.ROOT);
        StringBuilder out = null;
        int cursor = 0;
        while (cursor < lower.length()) {
            int start = cursor;
            while (start < lower.length() && !Character.isLetter(lower.charAt(start))) {
                start++;
            }
            int end = start;
            while (end < lower.length() && Character.isLetter(lower.charAt(end))) {
                end++;
            }
            if (end > start && FILTERED.contains(lower.substring(start, end))) {
                if (out == null) {
                    out = new StringBuilder(message);
                }
                for (int i = start; i < end; i++) {
                    out.setCharAt(i, substitute(message.charAt(i)));
                }
            }
            cursor = Math.max(end, start + 1);
        }
        return out == null ? message : out.toString();
    }

    private static char substitute(char c) {
        char lower = Character.toLowerCase(c);
        int index = LOOKALIKES[0].indexOf(lower);
        if (index < 0) {
            return c;
        }
        char mapped = LOOKALIKES[1].charAt(index);
        return Character.isUpperCase(c) ? Character.toUpperCase(mapped) : mapped;
    }
}
