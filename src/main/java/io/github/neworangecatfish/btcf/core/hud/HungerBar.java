package io.github.neworangecatfish.btcf.core.hud;

/**
 * What the hunger bar shows, after BTW CE 3.1.1 ({@code InGameHud.drawFoodOverlay}, read from the CE patch, CC BY 4.0). Food is 0 to 60,
 * so each of the 10 drumsticks holds 6 points and fills from its right edge in 6 steps. Body fat is the saturation (0 to 20): 2 points a
 * drumstick in 8 steps, drawn as a white outline that also grows from the right edge. In both, the rightmost drumstick fills first.
 */
public final class HungerBar {
    public static final int DRUMSTICKS = 10;
    public static final int POINTS_PER_DRUMSTICK = 6;
    public static final int FAT_STEPS_PER_DRUMSTICK = 8;
    /** Width and height of a drumstick picture on the vanilla icon sheet. */
    public static final int ICON_SIZE = 9;

    private HungerBar() {}

    /** Quarter points of saturation, 0 to 80. The 0.124 is BTW's, so the smallest amount of fat BTW stores (0.125) is not yet drawn. */
    public static int fatSteps(float saturation) {
        return (int) ((saturation + 0.124F) * 4.0F);
    }

    /** Columns, counted from the right, outlined on drumstick {@code i} (0 is the rightmost) for {@code steps} of fat. */
    public static int fatColumns(int steps, int i) {
        int full = steps / FAT_STEPS_PER_DRUMSTICK;
        if (i < full) {
            return ICON_SIZE;
        }
        int rest = steps % FAT_STEPS_PER_DRUMSTICK;
        return i == full && rest != 0 ? rest + 1 : 0;
    }

    /** Columns, counted from the right, of meat shown on drumstick {@code i} for {@code points} of food: 3 to 7 for a part one. */
    public static int foodColumns(int points, int i) {
        int full = points / POINTS_PER_DRUMSTICK;
        if (i < full) {
            return ICON_SIZE;
        }
        int rest = points % POINTS_PER_DRUMSTICK;
        return i == full && rest != 0 ? rest + 2 : 0;
    }
}
