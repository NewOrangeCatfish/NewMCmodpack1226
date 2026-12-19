package io.github.neworangecatfish.btcf.core.hunger;

import java.util.Map;

/**
 * BTW armor weight (read: api ArmorItem, E4 data/items.json). Only the plate armor has weight. A piece with weight w adds
 * round(w / 44, 2) to the {@code generic.hungerCost} attribute (base 1.0), and every exhaustion call of the player is
 * multiplied by the total, so a full plate suit (44) doubles the hunger cost. Pure Java.
 */
public final class ArmorWeight {
    private ArmorWeight() {}

    /** Item name (path of the btcf id) to weight. */
    public static final Map<String, Integer> WEIGHTS = Map.of(
            "plate_helmet", 10,
            "plate_breastplate", 14,
            "plate_leggings", 12,
            "plate_boots", 8);

    public static final double DIVISOR = 44.0;

    /** Above this total weight the wearer counts as weighted (BTW: cannot swim). */
    public static final int WEIGHTED_ABOVE = 10;

    public static int weightOf(String itemName) {
        return WEIGHTS.getOrDefault(itemName, 0);
    }

    /** The hunger cost modifier one piece adds: weight / 44 rounded to two decimals. */
    public static double hungerCostModifier(int weight) {
        return Math.round(weight / DIVISOR * 100.0) / 100.0;
    }

    /** The exhaustion multiplier for a set of worn weights: 1.0 plus the modifier of each piece. */
    public static double multiplier(int... weights) {
        double m = 1.0;
        for (int w : weights) {
            if (w > 0) m += hungerCostModifier(w);
        }
        return m;
    }

    public static boolean isWeighted(int totalWeight) {
        return totalWeight > WEIGHTED_ABOVE;
    }

    /** Tooltip size word by modifier size, BTW thresholds 0.08, 0.16 and 0.24: tiny, small, medium, large. */
    public static String sizeWord(double modifier) {
        double magnitude = Math.abs(modifier);
        if (magnitude < 0.08) return "tiny";
        if (magnitude < 0.16) return "small";
        return magnitude < 0.24 ? "medium" : "large";
    }
}
