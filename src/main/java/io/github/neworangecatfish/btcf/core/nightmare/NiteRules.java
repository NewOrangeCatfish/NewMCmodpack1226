package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Numbers of the Nightmare Mode challenge NITE, "Nightmare Is Too Easy" (read from Nightmare Mode 1.1.6 by elmi2305, MIT; new code):
 * players start with 3 hearts and 3 shanks and gain one of each for every 3 levels, and mobs grow stronger the longer the world
 * has existed. Pure Java.
 */
public final class NiteRules {
    private NiteRules() {
    }

    /** Hunger points of one shank on the BTW 0 to 60 scale (60 points are 10 shanks). */
    public static final int POINTS_PER_BTW_SHANK = 6;
    public static final int START_FOOD = 18;
    public static final int MAX_FOOD = 60;
    public static final int START_HEALTH = 6;
    public static final int MAX_HEALTH = 20;
    public static final int LEVELS_PER_STEP = 3;
    /** Experience a monster gives under NITE (5 otherwise). */
    public static final int MOB_XP = 10;

    /** Most food points a player can hold at the given experience level: 18 plus 6 for every 3 levels, at most 60. */
    public static int foodCap(int level) {
        return (int) Math.min(Math.floor((double) Math.max(level, 0) / LEVELS_PER_STEP) * POINTS_PER_BTW_SHANK + START_FOOD, MAX_FOOD);
    }

    /** Most health a player can have at the given level: 6 plus 2 for every 3 levels, at most 20. */
    public static int maxHealth(int level) {
        return Math.min((Math.max(level, 0) / LEVELS_PER_STEP) * 2 + START_HEALTH, MAX_HEALTH);
    }

    /** Exhaustion is paid in proportion to the food pool: a player with 3 shanks pays 0.3 of what a full one pays. */
    public static float exhaustionScale(int foodCap) {
        return Math.max(0, Math.min(foodCap, MAX_FOOD)) / (float) MAX_FOOD;
    }

    /**
     * What mob health and damage are multiplied by: 1 plus 1 percent for every {@code interval} ticks of world time. The interval
     * shrinks from 20000 before hardmode to 14000 after the dragon, so mobs grow faster the further the world got.
     */
    public static double mobMultiplier(long worldTime, int progress) {
        double interval = 14000.0 + 6000.0 * Math.log(Math.max(4 - progress, 1)) / Math.log(4.0);
        return 1.0 + ((double) Math.max(worldTime, 0L) / interval) * 0.01;
    }

    /** Raw food is safe: these effects of a food are taken off the player who ate it. */
    public static boolean isFoodPoison(String effectId) {
        return "minecraft:hunger".equals(effectId) || "minecraft:poison".equals(effectId);
    }
}
