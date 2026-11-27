package xyz.daikirai.compat;

public final class ChatAllowedCharacters {
    private ChatAllowedCharacters() {
    }

    public static boolean isAllowedCharacter(char character) {
        return character >= ' ' && character != 127;
    }

    public static String filterAllowedCharacters(String input) {
        StringBuilder out = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (isAllowedCharacter(c)) out.append(c);
        }
        return out.toString();
    }
}
