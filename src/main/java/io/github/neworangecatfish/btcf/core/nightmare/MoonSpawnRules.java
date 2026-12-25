package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Nightmare Mode rules for where monsters appear and vanish on a Blood Moon, in a Hell event and in a Solar Eclipse, and for how
 * fast a zombie breaks blocks (read from Nightmare Mode 1.1.6 by elmi2305, MIT; new code). Pure Java.
 */
public final class MoonSpawnRules {
    private MoonSpawnRules() {}

    /** Vanilla 1.6.4 darkens the sky by (1 - brightness) x 11; an eclipse leaves 0.4 of the brightness. */
    public static int eclipsedSkyDarken(int normalDarken) {
        double brightness = 1.0 - Math.min(Math.max(normalDarken, 0), 11) / 11.0;
        return (int) ((1.0 - brightness * 0.4) * 11.0);
    }

    /** During an eclipse a monster spawns where the light is at most 8 plus a roll of 0 to 7. */
    public static boolean eclipseLightAllows(int skyLight, int blockLight, int normalDarken, int roll8) {
        return Math.max(skyLight - eclipsedSkyDarken(normalDarken), blockLight) <= 8 + roll8;
    }

    /** Every 300 ticks on a Blood Moon or in Hell a monster is checked for removal. */
    public static boolean despawnCheckDue(int tickCount) {
        return tickCount % 300 == 299;
    }

    public static final double DESPAWN_PLAYER_RANGE = 128.0;
    public static final double DESPAWN_HEIGHT = 20.0;

    /**
     * No survival player within 128 blocks: gone. A player more than 20 blocks above or below: gone one time in three, unless the
     * monster stands on wood.
     */
    public static boolean despawns(boolean playerNear, double heightDifference, boolean onWood, int roll3) {
        if (!playerNear) {
            return true;
        }
        return heightDifference > DESPAWN_HEIGHT && roll3 == 0 && !onWood;
    }

    public static final int BREAK_TICKS_SPENT_MAX = 178;

    /**
     * Break progress a zombie adds in one tick (1 without Nightmare): 8 more on a Blood Moon or for a Blood Zombie, up to 4 more as
     * it keeps at it, 1 more with a fast tool and 3 more again for a shovel in soft ground.
     */
    public static int breakStep(boolean fury, int ticksSpent, boolean fastTool, boolean shovelInGround) {
        int step = 1 + (fury ? 8 : 0) + (ticksSpent > 50 ? (ticksSpent - 50) / 32 : 0);
        if (fastTool) {
            step += shovelInGround ? 4 : 1;
        }
        return step;
    }

    /** Squared reach of a mob holding a weapon Nightmare Mode counts as long (10), or a short one or held by a baby (5). */
    public static double heldReachSq(boolean longRange, boolean lesser, boolean baby) {
        if (!longRange) {
            return 0.0;
        }
        return lesser || baby ? 5.0 : 10.0;
    }

    /** Witch potion speed by squared distance (0.75 without Nightmare). */
    public static float witchPotionSpeed(double distSq) {
        float dist = (float) Math.sqrt(distSq);
        if (distSq > 225.0) {
            return 0.6F + dist / 27.0F;
        }
        if (distSq > 64.0) {
            return 0.6F + dist / 30.0F;
        }
        return distSq < 25.0 ? 0.6F : 0.75F;
    }

    /** Shadow Zombie with nothing to hunt: one in this many goes for high ground (else it wanders), by world progress. */
    public static int shadowSeekOdds(int progress) {
        return switch (progress) {
            case 0 -> 12;
            case 1 -> 6;
            case 2 -> 4;
            case 3 -> 3;
            default -> 2;
        };
    }

    /** Odds (one in this) that a wandering Shadow Zombie jumps to a spot that far above it. */
    public static int shadowExploreOdds(double heightAbove, boolean wood) {
        int chance = (int) Math.max(30 - Math.min(Math.max(heightAbove, 0) * 2, 24), 2);
        return wood ? Math.max(chance - 16, 2) : chance;
    }

    /** Ticks between two melee blows: 13, 11, 9, 7 by progress; an eclipsed mob right on top of its target hits as often as it can land. */
    public static int meleeCooldown(int progress, boolean eclipsedAndTouching) {
        return eclipsedAndTouching ? 10 : 13 - 2 * progress;
    }
}
