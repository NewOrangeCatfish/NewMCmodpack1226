package io.github.neworangecatfish.btcf.nightmare.glitch;

import java.util.Random;

/**
 * Garbage text for the Glitch Creeper's fake error screen (idea from Nightmare Mode 1.1.6 by elmi2305, MIT; new code).
 * Pure Java, no Minecraft classes, so it is unit tested.
 */
public final class GlitchText {
    private GlitchText() {}

    private static final String[] WORDS = {"DEBUG", "ERROR", "NULL", "EXCEPTION", "STACK", "MEMORY", "PACKET", "ENTITY",
            "CRASH", "LOADING", "INVALID", "CORRUPT"};

    /** Text of exactly {@code length} chars: random letters, digits, Latin, box-drawing and Greek symbols, and now and then a debug word. */
    public static String garbage(Random rand, int length) {
        if (length <= 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder(length + 16);
        while (sb.length() < length) {
            if (rand.nextInt(32) == 0) {
                sb.append(scramble(rand, WORDS[rand.nextInt(WORDS.length)]));
            } else {
                sb.append(symbol(rand));
            }
        }
        return sb.substring(0, length);
    }

    static String scramble(Random rand, String word) {
        int mode = rand.nextInt(3);
        if (mode == 1) {
            char[] chars = word.toCharArray();
            for (int i = chars.length - 1; i > 0; i--) {
                int j = rand.nextInt(i + 1);
                char t = chars[i];
                chars[i] = chars[j];
                chars[j] = t;
            }
            return new String(chars);
        }
        if (mode == 2) {
            return word.substring(0, word.length() / 2) + (char) (0x2500 + rand.nextInt(256)) + word.substring(word.length() / 2);
        }
        return word;
    }

    private static char symbol(Random rand) {
        return switch (rand.nextInt(6)) {
            case 0 -> (char) ('A' + rand.nextInt(26));
            case 1 -> (char) ('a' + rand.nextInt(26));
            case 2 -> (char) ('0' + rand.nextInt(10));
            case 3 -> (char) (0x00A0 + rand.nextInt(0x017F - 0x00A0));
            case 4 -> (char) (0x2500 + rand.nextInt(256));
            default -> (char) (0x0370 + rand.nextInt(0x03FF - 0x0370));
        };
    }
}
