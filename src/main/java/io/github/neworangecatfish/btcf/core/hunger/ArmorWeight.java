package io.github.neworangecatfish.btcf.core.hunger;

import java.util.Map;

/**
 * BTW armor weight (read: api ArmorItem, E4 data/items.json, and the armor constructors in the patched vanilla Item static
 * initializer for the chain, iron, diamond and gold sets; leather and the other BTW armors have none). A piece with weight w adds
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
            "plate_boots", 8,
            "nm_blood_helmet", 2,
            "nm_blood_chestplate", 4,
            "nm_blood_leggings", 3,
            "nm_blood_boots", 1);

    /** Vanilla armor item (path of the minecraft id) to weight, read from the patched Item static initializer: helmet, chest, legs, boots. */
    public static final Map<String, Integer> VANILLA_WEIGHTS = Map.ofEntries(
            Map.entry("chainmail_helmet", 2), Map.entry("chainmail_chestplate", 3), Map.entry("chainmail_leggings", 3), Map.entry("chainmail_boots", 2),
            Map.entry("iron_helmet", 5), Map.entry("iron_chestplate", 8), Map.entry("iron_leggings", 7), Map.entry("iron_boots", 4),
            Map.entry("diamond_helmet", 6), Map.entry("diamond_chestplate", 8), Map.entry("diamond_leggings", 7), Map.entry("diamond_boots", 4),
            Map.entry("golden_helmet", 5), Map.entry("golden_chestplate", 8), Map.entry("golden_leggings", 7), Map.entry("golden_boots", 4));

    public static final double DIVISOR = 44.0;

    /** Above this total weight the wearer counts as weighted (BTW: cannot swim). */
    public static final int WEIGHTED_ABOVE = 10;

    public static int weightOf(String itemName) {
        return WEIGHTS.getOrDefault(itemName, 0);
    }

    public static int vanillaWeightOf(String itemName) {
        return VANILLA_WEIGHTS.getOrDefault(itemName, 0);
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
