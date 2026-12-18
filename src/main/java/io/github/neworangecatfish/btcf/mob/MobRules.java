package io.github.neworangecatfish.btcf.mob;

/**
 * Difficulty parameters that the mob port reads, with the defaults listed in data/player-systems.json (difficulty.parameters).
 * The M1 core rules port owns the real difficulty modes; it can replace these constants with lookups.
 */
public final class MobRules {
    private MobRules() {}

    public static boolean animalsStarveToDeath() { return true; }          // ShouldAnimalsStarveToDeath, default true
    public static boolean burningAnimalsDropCookedMeat() { return false; } // ShouldBurningAnimalsDropCookedMeat, default false
    public static boolean jungleSpidersNeutral() { return false; }         // AreJungleSpidersNeutral, default false
    public static float jungleSpiderFoodPoisoningMultiplier() { return 1.0F; } // JungleSpiderFoodPoisoningDurationMultiplier, default 1.0
}
