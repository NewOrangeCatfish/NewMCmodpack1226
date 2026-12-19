package io.github.neworangecatfish.btcf.mob;

/**
 * Difficulty parameters that the mob port reads, with the defaults listed in data/player-systems.json (difficulty.parameters).
 * The M1 core rules port owns the real difficulty modes; it can replace these constants with lookups.
 */
public final class MobRules {
    private MobRules() {}

    private static volatile boolean skeletonsSeekSpiderMounts;       // ShouldSkeletonsSeekSpiderMounts, default false
    private static volatile boolean zombiesBreakBlocks;              // CanZombiesBreakBlocks (zombie advanced AI), default false
    private static volatile boolean squidsAttackDryPlayers = true;   // ShouldSquidsAttackDryPlayers, default true

    public static boolean skeletonsSeekSpiderMounts() { return skeletonsSeekSpiderMounts; }
    public static void setSkeletonsSeekSpiderMounts(boolean v) { skeletonsSeekSpiderMounts = v; }
    public static boolean zombiesBreakBlocks() { return zombiesBreakBlocks; }
    public static void setZombiesBreakBlocks(boolean v) { zombiesBreakBlocks = v; }
    public static boolean squidsAttackDryPlayers() { return squidsAttackDryPlayers; }
    public static void setSquidsAttackDryPlayers(boolean v) { squidsAttackDryPlayers = v; }

    private static volatile boolean incorrectMilkingStartlesCows;       // ShouldIncorrectMilkingStartleCows, default false
    public static boolean incorrectMilkingStartlesCows() { return incorrectMilkingStartlesCows; }
    public static void setIncorrectMilkingStartlesCows(boolean v) { incorrectMilkingStartlesCows = v; }

    public static boolean animalsStarveToDeath() { return true; }          // ShouldAnimalsStarveToDeath, default true
    public static boolean burningAnimalsDropCookedMeat() { return false; } // ShouldBurningAnimalsDropCookedMeat, default false
    public static boolean jungleSpidersNeutral() { return false; }         // AreJungleSpidersNeutral, default false
    public static float jungleSpiderFoodPoisoningMultiplier() { return 1.0F; } // JungleSpiderFoodPoisoningDurationMultiplier, default 1.0
}
