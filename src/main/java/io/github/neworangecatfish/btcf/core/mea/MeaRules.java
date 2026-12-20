package io.github.neworangecatfish.btcf.core.mea;

/**
 * Numbers of the Mobs Enhancement Addon (M.E.A. 0.3.1 by Pot_Tx, MIT as declared in its fabric.mod.json; read from its
 * source, new code here). The addon's "mob level" is the world milestone: 1 after the first Nether portal, 2 after the first
 * Wither, 3 after the End was reached. Health numbers are the same units as 1.20.1 hit points (20 = a player).
 */
public final class MeaRules {
    private MeaRules() {
    }

    /** End reached is level 3 (even without a Wither), Wither summoned 2, Nether reached 1. */
    public static int level(boolean netherReached, boolean witherSummoned, boolean endReached) {
        return endReached ? 3 : witherSummoned ? 2 : netherReached ? 1 : 0;
    }

    public static double zombieHealth(int level) {
        return level > 1 ? 24 : level > 0 ? 20 : 16;
    }

    public static double skeletonHealth(int level) {
        return level > 1 ? 20 : level > 0 ? 16 : 12;
    }

    public static double witchHealth(int level) {
        return level > 0 ? 28 : 24;
    }

    public static double spiderHealth(int level) {
        return level > 0 ? 20 : 16;
    }

    public static double creeperHealth(int level) {
        return level > 0 ? 20 : 16;
    }

    public static double blazeHealth(int level) {
        return level > 1 ? 24 : 20;
    }

    public static double ghastHealth(int level) {
        return level > 1 ? 16 : 10;
    }

    public static double silverfishHealth(int level) {
        return level > 0 ? 12 : 8;
    }

    /** Magma cube health is the square of its size, one size more after the first Wither. */
    public static double magmaCubeHealth(int size, int level) {
        int s = size + (level > 1 ? 1 : 0);
        return s * s;
    }

    /** Creeper fuse in ticks: 25 (1.25 s), 20 after the first Nether portal (vanilla 30). */
    public static int creeperFuse(int level) {
        return level > 0 ? 20 : 25;
    }

    /** A new creeper is charged 1 in 8 after the first Nether portal. */
    public static boolean creeperCharged(int level, int roll8) {
        return level > 0 && roll8 == 0;
    }

    /** Shears: odds 1 in 8, 1 in 2 when charged; blast power 3, charged 6. */
    public static int shearsOdds(boolean charged) {
        return charged ? 2 : 8;
    }

    public static float shearsBlast(boolean charged) {
        return charged ? 6.0F : 3.0F;
    }

    /** Zombified piglins get angry at a player this close: 1.5 blocks, 6 after the first Wither. */
    public static double pigmanAngerRadius(int level) {
        return level > 1 ? 6.0 : 1.5;
    }

    /** A mob holding a tool reaches 2 blocks further (added to the width sum before squaring). */
    public static double toolReachBonus(boolean holdingTool) {
        return holdingTool ? 2.0 : 0.0;
    }

    public static boolean canReach(double distSq, double mobWidth, double targetWidth, boolean holdingTool) {
        double r = mobWidth + targetWidth + toolReachBonus(holdingTool);
        return distSq <= r * r;
    }

    /** Uses left on a new skeleton's bow: 2 plus a roll of 0 to 4 (level 0), 0 to 8 (1) or 0 to 14 (2 and up). */
    public static int bowUsesBound(int level) {
        return level > 1 ? 15 : level > 0 ? 9 : 5;
    }

    /** One skeleton in 8 gets a melee weapon: a stone axe 1 in 4, else a bone club. */
    public static boolean skeletonMelee(int roll8) {
        return roll8 == 0;
    }

    public static boolean meleeIsAxe(int roll4) {
        return roll4 == 0;
    }

    /** After the first Nether portal an overworld skeleton below Y 32 is a wither skeleton 1 in 4. */
    public static boolean lowSkeletonIsWither(int level, double y, int roll4) {
        return level > 0 && y < 32 && roll4 == 0;
    }

    /** Spider natural effect after the first Nether portal: 0 speed, 1 strength, 2 invisibility, else none (roll 0 to 15). */
    public static int spiderEffect(int level, int roll16) {
        if (level <= 0 || roll16 > 2) {
            return -1;
        }
        return roll16;
    }

    /** Ghast fireballs get power 2 after the first Wither. */
    public static int ghastExplosionPower(int level) {
        return level > 1 ? 2 : 1;
    }

    /** One in four mobs senses through opaque blocks (a creeper rerolls it, so 1 in 8). */
    public static boolean xray(int roll4) {
        return roll4 == 0;
    }

    /** A hit silverfish splits when it survives the hit; each half gets half the health rounded up. */
    public static boolean silverfishSplits(float amount, float health) {
        return amount < health;
    }

    public static float silverfishHalfHealth(float health) {
        return (float) Math.ceil(health * 0.5);
    }

    /** Target acquisition range in blocks: skeletons 24, creepers and witches 32 (zombies keep the vanilla 35). */
    public static double skeletonTargetRange() {
        return 24.0;
    }

    public static double creeperTargetRange() {
        return 32.0;
    }

    public static double witchTargetRange() {
        return 32.0;
    }

    /** A mob sees what is within 75 degrees of where it looks, or anything closer than 4 blocks (2 if the target sneaks). */
    public static final double SIGHT_HALF_ANGLE = 75.0;
    public static final double CLOSE_SENSE_RANGE = 4.0;

    public static boolean inSightCone(double angleOffDegrees, double distSq, boolean targetSneaking) {
        double close = targetSneaking ? CLOSE_SENSE_RANGE * 0.5 : CLOSE_SENSE_RANGE;
        return distSq < close * close || Math.abs(angleOffDegrees) < SIGHT_HALF_ANGLE;
    }

    /**
     * Seconds-of-flight style intercept time: smallest positive t with |rel + motion * t| = speed * t, where rel is target minus
     * shooter. Returns -1 when the target cannot be caught (it outruns the projectile).
     */
    public static double interceptTime(double relX, double relY, double relZ, double mx, double my, double mz, double speed) {
        double a = mx * mx + my * my + mz * mz - speed * speed;
        double b = 2.0 * (relX * mx + relY * my + relZ * mz);
        double c = relX * relX + relY * relY + relZ * relZ;
        if (Math.abs(a) < 1.0E-9) {
            return b < 0 ? -c / b : -1.0;
        }
        double disc = b * b - 4.0 * a * c;
        if (disc < 0) {
            return -1.0;
        }
        double root = Math.sqrt(disc);
        double t1 = (-b - root) / (2.0 * a);
        double t2 = (-b + root) / (2.0 * a);
        double best = -1.0;
        for (double t : new double[] {t1, t2}) {
            if (t > 0 && (best < 0 || t < best)) {
                best = t;
            }
        }
        return best;
    }

    /** Skeleton arrow inaccuracy: 8, 6, 4, then 2 once the End was reached (vanilla uses 14 minus 4 per difficulty). */
    public static float arrowSpread(int level) {
        return level > 2 ? 2.0F : level > 1 ? 4.0F : level > 0 ? 6.0F : 8.0F;
    }

    /** A skeleton runs from players when its health is 5 or less (24 blocks); skeletons, witches, villagers and pigs run from blasts. */
    public static final int SKELETON_FLEE_HEALTH = 5;
    public static final double SKELETON_FLEE_DISTANCE = 24.0;
    public static final double BLAST_FLEE_DISTANCE = 4.0;
    /** Primed TNT is feared from 1.5 times as far. */
    public static final double TNT_FEAR_FACTOR = 1.5;
    /** A torch-breaking skeleton looks for torches within about 12 blocks every 40 ticks and acts on 1 in 4 of those checks. */
    public static final int TORCH_SCAN_RADIUS = 12;
    public static final int TORCH_SCAN_INTERVAL = 40;
}
