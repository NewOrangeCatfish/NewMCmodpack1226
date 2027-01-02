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

    /** M.E.A. SwellGoal: squared distance (4 blocks) from which a creeper behind a wall starts its fuse, 3 blocks (9) when it sees its target. */
    public static final double CREEPER_START_RANGE_SQ_BEHIND_WALL = 16.0D;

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

    /** Bones a skeleton drops: a roll of 0 to 1 plus one more per level of Looting (vanilla gives 0 to 2). {@code roll} is below {@link #boneBound}. */
    public static int boneBound(int looting) {
        return 2 + Math.max(0, looting);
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

    /**
     * A hit silverfish splits when it survives the hit; each half gets half the health rounded up. Only when the halves
     * come out weaker than the whole, or a hit that does no damage would double a one health silverfish for ever.
     */
    public static boolean silverfishSplits(float amount, float health) {
        return amount < health && silverfishHalfHealth(health) < health;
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
    /** Keep-distance numbers: skeleton backs off from 6 blocks while it has 6 health or more, a witch from 8 blocks with 9 or more. */
    public static final double SKELETON_KEEP_DISTANCE = 6.0;
    public static final int SKELETON_KEEP_HEALTH = 6;
    public static final double WITCH_KEEP_DISTANCE = 8.0;
    public static final int WITCH_KEEP_HEALTH = 9;
    /** The mob must have seen the target this many ticks before it backs off. */
    public static final int KEEP_SEEN_TICKS = 10;

    /** A ranged mob backs off from a player (or from anything hunting it) that is too close, if it is healthy and has had it in sight. */
    public static boolean shouldKeepDistance(float health, int minHealth, boolean threat, double distanceSq, double range, int seenTicks) {
        return threat && health >= minHealth && distanceSq <= range * range && seenTicks >= KEEP_SEEN_TICKS;
    }

    /** Primed TNT is feared from 1.5 times as far. */
    public static final double TNT_FEAR_FACTOR = 1.5;

    /** Skeletons (6) and witches (9) below this health hold their fire at a player, or at whatever hunts them. */
    public static final int WITCH_HOLD_FIRE_BELOW = 9;
    public static final int SKELETON_HOLD_FIRE_BELOW = 6;
    public static boolean holdsFire(float health, int minHealth, boolean threat) {
        return threat && health < minHealth;
    }

    /** Skeleton: a shot every 60 ticks from 20 blocks. Witch: 15 blocks. Wither: 30 blocks. */
    public static final int SKELETON_SHOT_CYCLE = 60;
    public static final float SKELETON_SHOT_RANGE = 20.0F;
    public static final float WITCH_SHOT_RANGE = 15.0F;
    public static final float WITHER_SHOT_RANGE = 30.0F;
    public static final float WITCH_POTION_SPEED = 1.2F;
    public static final float WITCH_POTION_LIFT = 0.1F;
    public static final float WITCH_POTION_SPREAD = 8.0F;

    /** Path speeds, as factors of the mob's own speed (the add-on gives blocks per tick). */
    public static final double FLEE_SPEED_ARMED = 1.0;
    public static final double FLEE_SPEED_VILLAGER = 0.7;
    public static final double FLEE_SPEED_PIG = 1.5;
    public static final double VILLAGER_AVOID_RANGE = 20.0;
    public static final double VILLAGER_AVOID_SPEED_FAR = 0.6;
    public static final double VILLAGER_AVOID_SPEED_NEAR = 0.7;

    /** An enderman drops its target a little toward itself. */
    public static final double ENDERMAN_PULL = 0.8;

    /** The Wither shows smoke at the spots for 2 seconds before its skeletons step out. */
    public static final int WITHER_SUMMON_WINDUP = 40;

    /** A zombie breaks only a block this close (squared, from the block's middle) and this near its line of sight. */
    public static final double BREAK_RANGE_SQ = 2.25;
    public static final double BREAK_HALF_ANGLE = 45.0;

    public static double slimeHealth(int size, int level) {
        int s = size + (level > 0 ? 1 : 0);
        return s * s;
    }

    /** Only the smallest slimes are worth experience. */
    public static int slimeXp(int size) {
        return size == 1 ? 2 : 0;
    }

    /** One child of a big slime (size 4) or of a core slime is a core. */
    public static boolean splitMakesCore(int parentSize, boolean parentCore) {
        return parentSize == 4 || parentCore;
    }
    /** A torch-breaking skeleton looks for torches within about 12 blocks every 40 ticks and acts on 1 in 4 of those checks. */
    public static final int TORCH_SCAN_RADIUS = 12;
    public static final int TORCH_SCAN_INTERVAL = 40;

    /** Breaking a spawner curses players within 6 blocks sideways, 7 below and 5 above: blindness 60 ticks, wither II 240 ticks. */
    public static final double SPAWNER_CURSE_HORIZONTAL = 6.0;
    public static final double SPAWNER_CURSE_DOWN = 7.0;
    public static final double SPAWNER_CURSE_UP = 5.0;
    public static final int SPAWNER_BLINDNESS_TICKS = 60;
    public static final int SPAWNER_WITHER_TICKS = 240;
    public static final int SPAWNER_WITHER_AMPLIFIER = 1;

    /** An enderman fighting a target that stays 2.5 to 8 blocks away moves it after 120 ticks; closer than 16 resets the count. */
    public static final int ENDERMAN_TELEPORT_DELAY = 120;

    /** 0 = keep counting, 1 = reset the count (target close or far but near enough), 2 = ready to teleport the target. */
    public static int endermanCount(double distSq, int counter) {
        if (distSq > 6.0 && distSq < 64.0) {
            return counter >= ENDERMAN_TELEPORT_DELAY ? 2 : 0;
        }
        return distSq < 256.0 ? 1 : 0;
    }

    /** A Wither above half health with a target summons wither skeletons every 160 to 239 ticks. */
    public static int witherSummonDelay(int roll80) {
        return 160 + roll80;
    }

    public static boolean witherMaySummon(float health, float maxHealth, boolean hasTarget, int invulnerableTicks) {
        return hasTarget && invulnerableTicks <= 0 && health > maxHealth / 2.0F;
    }

    public static final int WITHER_SUMMON_COUNT = 3;
    /** What a Wither's touch does in its dash (WitherEntityMixin.meleeAttack): damage 10 and knockback 2. */
    public static final double WITHER_HIT_DAMAGE = 10.0;
    public static final double WITHER_HIT_KNOCKBACK = 2.0;
    /** One summoned wither skeleton in this many carries a soulforged steel sword instead of a stone one. */
    public static final int WITHER_SUMMON_STEEL_ODDS = 3;

    /** Core slimes: 1 in 4 slimes smaller than size 4 spawn as a core. After 40 ticks a core calls ordinary slimes of its size from 12x6x12 blocks; with two of them next to it they merge into it and it doubles in size. */
    public static final int SLIME_CORE_ODDS = 4;
    public static final int SLIME_MERGE_COOLDOWN = 40;
    public static final double SLIME_CALL_RANGE = 12.0;
    public static final double SLIME_CALL_HEIGHT = 6.0;

    public static boolean slimeMayBeCore(int size) {
        return size < 4;
    }

    public static double slimeMergeRange(int size) {
        return size == 1 ? 0.75 : 1.0;
    }

    /** Gloom near the End's creatures: a dragon within 8 blocks, an Enderman within 4, or an Enderman stared at (within 64 blocks) puts the player in gloom, and the gloom counter climbs 3 extra ticks a tick. */
    public static final double GLOOM_DRAGON_RANGE = 8.0;
    public static final double GLOOM_ENDERMAN_RANGE = 4.0;
    public static final double GLOOM_STARE_RANGE = 64.0;
    public static final int GLOOM_EXTRA_COUNTER = 3;

    /** The look direction points at a target {@code distance} blocks away closely enough (a cone that narrows with distance). */
    public static boolean staringAt(double lookDot, double distance) {
        return distance > 0.0 && lookDot > 1.0 - 0.025 / distance;
    }

    /** Below half health a Wither with a target dashes at it: aims for 25 ticks, then flies 1.25 blocks a tick for 15 ticks, smashing blocks and hitting what it touches. */
    public static final int DASH_TICKS = 40;
    public static final int DASH_FLIGHT_START = 15;
    public static final double DASH_SPEED = 1.25;

    public static int dashDelay(double y, int roll40) {
        return (y > 256.0 ? 40 : 80) + roll40;
    }

    public static boolean witherMayDash(float health, float maxHealth, boolean hasTarget, int invulnerableTicks) {
        return hasTarget && invulnerableTicks <= 0 && health <= maxHealth / 2.0F;
    }

    /** Ticks a zombie needs to break a block: hardness times 2560, divided by 15 when its tool is right for the block. */
    public static int breakTicks(float hardness, boolean rightTool) {
        return Math.max(1, (int) (hardness * 2560.0F / (rightTool ? 15.0F : 1.0F)));
    }

    /** Without a right tool a mob only breaks soft blocks (hardness above 0 up to 1.5). */
    public static boolean softEnough(float hardness) {
        return hardness > 0.0F && hardness <= 1.5F;
    }

    /** Pause in ticks between two block breaks. */
    public static final int BREAK_COOLDOWN = 20;
    /** Blaze fireballs explode (power 1, with fire) after the first Wither. */
    public static boolean blazeFireballExplodes(int level) {
        return level > 1;
    }

    /** Pigs hit for 3, cows for 4. A pig fights while it has more than 6 health; half the cows while above 4, the rest while above 15 (they run before). */
    public static final double PIG_ATTACK = 3.0;
    public static final double COW_ATTACK = 4.0;
    public static final int PIG_FIGHT_ABOVE = 6;

    public static int cowFightAbove(boolean aggressive) {
        return aggressive ? 4 : 15;
    }

    /** An animal that stays against a player for 10 ticks (boxes 0.35 apart) turns on them. */
    public static final int PUSH_TICKS = 10;
    public static final double PUSH_MARGIN = 0.35;

    /** A villager refuses to trade once a player has hit villagers 6 times (reputation under minus 5); each hit is minus 1. */
    public static final int REPUTATION_REFUSE_BELOW = -5;

    public static boolean refusesToTrade(int reputation) {
        return reputation < REPUTATION_REFUSE_BELOW;
    }

    /** Skeletons and witches walk at 0.375 instead of 0.25 (EntitySkeletonMixin / EntityWitchMixin moveSpeed). */
    public static final double SKELETON_SPEED = 0.375D;
    public static final double WITCH_SPEED = 0.375D;
    /** Skeletons and witches hunt villagers they can see within 24 blocks. */
    public static final double VILLAGER_HUNT_RANGE = 24.0D;
    /** A creeper blows up from half its height, not from its feet. */
    public static final double CREEPER_BLAST_HEIGHT = 0.5D;
    /** The Wither stops closing in at 8 blocks (vanilla 3) and closes in two thirds as fast (EntityWitherMixin.keepFartherDistance). */
    public static final double WITHER_STOP_DISTANCE_SQ = 64.0D;
    public static final double WITHER_APPROACH_SCALE = 1.0D / 1.5D;
    /** Ghast alpha of the M.E.A. texture (191 of 255). */
    public static final float GHAST_ALPHA = 191.0F / 255.0F;
}
