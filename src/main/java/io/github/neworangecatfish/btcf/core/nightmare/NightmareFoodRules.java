package io.github.neworangecatfish.btcf.core.nightmare;

import java.util.Map;

/**
 * Nightmare Mode makes crops far less filling (idea and numbers from Nightmare Mode by elmi2305, MIT): the add-on sets the hunger
 * value of carrot, potato, cooked carrot, boiled potato and baked potato to 1. Points here are on the BTW scale: raw crops count the
 * value as it is (BTW 3, Nightmare 1), cooked ones count three times it (BTW 6, Nightmare 3).
 */
public final class NightmareFoodRules {
    private static final Map<String, Integer> POINTS = Map.of(
            "minecraft:carrot", 1,
            "btcf:carrot", 1,
            "minecraft:potato", 1,
            "btcf:cooked_carrot", 3,
            "btcf:boiled_potato", 3,
            "minecraft:baked_potato", 3);

    private NightmareFoodRules() {}

    /** The food points of an item with BTW value {@code btwPoints}, with Nightmare Mode on or off. */
    public static int points(String itemId, int btwPoints, boolean nightmare) {
        return nightmare ? POINTS.getOrDefault(itemId, btwPoints) : btwPoints;
    }
}
