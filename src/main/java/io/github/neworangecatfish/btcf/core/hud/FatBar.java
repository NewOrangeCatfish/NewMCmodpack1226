package io.github.neworangecatfish.btcf.core.hud;

/**
 * The body fat on the hunger bar, after BTW CE 3.1.1 ({@code InGameHud.drawFoodOverlay}, read from the CE patch, CC BY 4.0): fat is the
 * saturation (0 to 20), each of the 10 drumsticks holds 2 points of it in 8 steps, the rightmost drumstick fills first, and the white
 * outline grows from a drumstick's right edge. BTW hides it while the player has food poisoning (the Hunger effect).
 */
public final class FatBar {
    public static final int DRUMSTICKS = 10;
    public static final int STEPS_PER_DRUMSTICK = 8;
    /** Width and height of a drumstick picture on the vanilla icon sheet. */
    public static final int ICON_SIZE = 9;

    private FatBar() {}

    /** Quarter points of saturation, 0 to 80. The 0.124 is BTW's, so the smallest amount of fat BTW stores (0.125) is not yet drawn. */
    public static int steps(float saturation) {
        return (int) ((saturation + 0.124F) * 4.0F);
    }

    /** How many of the {@value #ICON_SIZE} pixel columns, counted from the right, are outlined on drumstick {@code i} (0 is the rightmost). */
    public static int columns(int steps, int i) {
        int full = steps / STEPS_PER_DRUMSTICK;
        if (i < full) {
            return ICON_SIZE;
        }
        int rest = steps % STEPS_PER_DRUMSTICK;
        return i == full && rest != 0 ? rest + 1 : 0;
    }
}
