package io.github.neworangecatfish.btcf.worldgen;

/**
 * Pure rules for the three stone strata (owner decision 6 in docs/DECISIONS.md): stone on top, vanilla deepslate in
 * the middle, and a custom third block at the bottom.
 *
 * <p>BTW CE's strata lines sit 24 and 48 blocks above the world bottom (plus 0 or 1, rolled per column) in a world
 * that is 128 high. Minecraft 1.20.1 goes down to y=-64, so the deep line keeps its distance from the bottom:
 * -64 + 24 = -40. Vanilla deepslate already fills the middle (it starts below y=8, fully below y=0), so BTW's
 * middle line is not placed as a second block; deepslate plays that role. Idea from BTW CE (CC BY 4.0), new code.
 */
public final class StrataLayers {
    /** Lowest block of the overworld in 1.20.1. */
    public static final int WORLD_BOTTOM = -64;
    /** BTW CE: deep strata end this many blocks above the world bottom (values: data/worldgen.json, terrain.strata). */
    public static final int BTW_DEEP_TOP_ABOVE_BOTTOM = 24;
    /** BTW CE rolls 0 or 1 extra block per column ("24 + rand(2)"). */
    public static final int DEEP_TOP_RANDOM = 2;
    /** Highest y of the third strata block in a column when the column roll is 0. Must equal top_y in data/btcf/worldgen/configured_feature/strata_deep.json. */
    public static final int DEEP_TOP_Y = WORLD_BOTTOM + BTW_DEEP_TOP_ABOVE_BOTTOM;
    /** Vanilla deepslate is the full block below this y (the vanilla blend is 0 to 8). Reference only, vanilla places it. */
    public static final int VANILLA_DEEPSLATE_FULL_BELOW = 0;

    public enum Layer { STONE, DEEPSLATE, DEEP_STRATA }

    private StrataLayers() {}

    /** Highest y that becomes the third strata block in a column, given the column roll (0 or 1). */
    public static int deepTopY(int columnRoll) {
        if (columnRoll < 0 || columnRoll >= DEEP_TOP_RANDOM) {
            throw new IllegalArgumentException("column roll must be 0.." + (DEEP_TOP_RANDOM - 1) + ", got " + columnRoll);
        }
        return DEEP_TOP_Y + columnRoll;
    }

    /** Which layer a plain rock block at {@code y} belongs to, for the given column roll. */
    public static Layer layerAt(int y, int columnRoll) {
        if (y <= deepTopY(columnRoll)) {
            return Layer.DEEP_STRATA;
        }
        return y < VANILLA_DEEPSLATE_FULL_BELOW ? Layer.DEEPSLATE : Layer.STONE;
    }
}
