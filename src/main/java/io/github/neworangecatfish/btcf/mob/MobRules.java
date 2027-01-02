package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;

/**
 * Difficulty parameters that the mob port reads. The values are those of the world's mode: {@link #apply} runs when a
 * server starts and when the mode changes. Before that they are the standard mode's.
 */
public final class MobRules {
    private MobRules() {}

    private static volatile boolean skeletonsSeekSpiderMounts;       // ShouldSkeletonsSeekSpiderMounts
    private static volatile boolean zombiesBreakBlocks;              // CanZombiesBreakBlocks (zombie advanced AI)
    private static volatile boolean squidsAttackDryPlayers = true;   // ShouldSquidsAttackDryPlayers
    private static volatile boolean incorrectMilkingStartlesCows = true; // ShouldIncorrectMilkingStartleCows
    private static volatile boolean animalsStarveToDeath = true;     // ShouldAnimalsStarveToDeath
    private static volatile boolean burningAnimalsDropCookedMeat;    // ShouldBurningAnimalsDropCookedMeat
    private static volatile boolean jungleSpidersNeutral;            // AreJungleSpidersNeutral
    private static volatile float jungleSpiderPoisonMultiplier = 1.0F; // JungleSpiderFoodPoisoningDurationMultiplier

    public static boolean skeletonsSeekSpiderMounts() { return skeletonsSeekSpiderMounts; }
    public static void setSkeletonsSeekSpiderMounts(boolean v) { skeletonsSeekSpiderMounts = v; }
    public static boolean zombiesBreakBlocks() { return zombiesBreakBlocks; }
    public static void setZombiesBreakBlocks(boolean v) { zombiesBreakBlocks = v; }
    public static boolean squidsAttackDryPlayers() { return squidsAttackDryPlayers; }
    public static void setSquidsAttackDryPlayers(boolean v) { squidsAttackDryPlayers = v; }
    public static boolean incorrectMilkingStartlesCows() { return incorrectMilkingStartlesCows; }
    public static void setIncorrectMilkingStartlesCows(boolean v) { incorrectMilkingStartlesCows = v; }
    public static boolean animalsStarveToDeath() { return animalsStarveToDeath; }
    public static boolean burningAnimalsDropCookedMeat() { return burningAnimalsDropCookedMeat; }
    public static boolean jungleSpidersNeutral() { return jungleSpidersNeutral; }
    public static float jungleSpiderFoodPoisoningMultiplier() { return jungleSpiderPoisonMultiplier; }

    public static void apply(DifficultyMode mode) {
        skeletonsSeekSpiderMounts = mode.getBool("ShouldSkeletonsSeekSpiderMounts");
        zombiesBreakBlocks = mode.getBool("CanZombiesBreakBlocks");
        squidsAttackDryPlayers = mode.getBool("ShouldSquidsAttackDryPlayers");
        incorrectMilkingStartlesCows = mode.getBool("ShouldIncorrectMilkingStartleCows");
        animalsStarveToDeath = mode.getBool("ShouldAnimalsStarveToDeath");
        burningAnimalsDropCookedMeat = mode.getBool("ShouldBurningAnimalsDropCookedMeat");
        jungleSpidersNeutral = mode.getBool("AreJungleSpidersNeutral");
        jungleSpiderPoisonMultiplier = (float) mode.getDouble("JungleSpiderFoodPoisoningDurationMultiplier");
        io.github.neworangecatfish.btcf.difficulty.ModeRules.apply(mode);
    }
}
