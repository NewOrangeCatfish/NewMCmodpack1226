package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Pure numbers of the Hell event and its achievement "Day of Reckoning" (read from Nightmare Mode 1.1.6 by elmi2305, MIT; new code).
 * The event itself (night of every 100th day) is {@link NightmareRules#isHell}. On that night most hostile spawns turn into zombified
 * piglins, a few into magma cubes or ghasts, the piglins hunt from 50 blocks, and one kill in 50 by a player drops a Hell Gem. The
 * advancement comes when a Hell Gem is in the inventory on day 100 or later.
 */
public final class HellRules {
    private HellRules() {}

    /** What a hostile spawn becomes during Hell. */
    public enum Replacement { NONE, PIGLIN, MAGMA_CUBE, GHAST }

    /** Follow range and hunting range of a Hell piglin, and the anger it gets when it picks a player (ticks). */
    public static final double HUNT_RANGE = 50.0;
    public static final int ANGER_TICKS = 1200;
    /** A hunted target is looked for once a second (the source throttles per entity id). */
    public static final int HUNT_PERIOD = 20;
    /** One kill by a player in this many drops a Hell Gem instead of the normal drops. */
    public static final int GEM_ODDS = 50;
    /** The Hell Gem counts for the achievement from this world time on (day 100). */
    public static final long RECKONING_WORLD_TIME = 2_400_000L;
    /** A Hell ghast appears this many blocks above the spawn spot, and not with a player closer than 16 or liquid within 8. */
    public static final int GHAST_LIFT = 60;
    /** Overworld skeletons of Hell become wither skeletons one time in this many. */
    public static final int WITHER_SKELETON_ODDS = 3;
    /** Client fog during Hell: colour and far plane (blocks). */
    public static final float FOG_RED = 0.7F;
    public static final float FOG_GREEN = 0.1F;
    public static final float FOG_BLUE = 0.15F;
    public static final float FOG_FAR = 120.0F;
    /** Sky tint of the source (0xAA2020) as 0 to 1 channels. */
    public static final float[] SKY_TINT = {0xAA / 255.0F, 0x20 / 255.0F, 0x20 / 255.0F};

    /**
     * The three draws of the source, in order: 1 in 4 keeps the natural mob, then 1 in 64 magma cube, then 1 in 256 ghast, otherwise a
     * zombified piglin. The magma cube roll comes first, so the ghast is reached only when it failed.
     */
    public static Replacement replacement(int draw4, int draw64, int draw256) {
        if (draw4 == 0) {
            return Replacement.NONE;
        }
        if (draw64 == 0) {
            return Replacement.MAGMA_CUBE;
        }
        if (draw256 == 0) {
            return Replacement.GHAST;
        }
        return Replacement.PIGLIN;
    }

    /** One chance in {@link #GEM_ODDS} (draw 0 to 49 is 0). */
    public static boolean gemDrops(int draw0to49) {
        return draw0to49 == 0;
    }

    /** A skeleton that stays a skeleton during Hell is a wither skeleton one time in three (draw 0 to 2). */
    public static boolean skeletonIsWither(int draw0to2) {
        return draw0to2 == 0;
    }

    /** The achievement: the player holds a Hell Gem and the world is at least a hundred days old. */
    public static boolean reckoningDue(boolean hasGem, long worldTime) {
        return hasGem && worldTime > RECKONING_WORLD_TIME;
    }
}
