package io.github.neworangecatfish.btcf.core.nightmare.bloodwither;

import java.util.List;

/**
 * Numbers and schedules of the Nightmare Mode Bloodwither (read from Nightmare Mode 1.1.6 by elmi2305, MIT; new code). No
 * Minecraft classes in here, so JUnit can test every number. Times are ticks.
 *
 * <p>The fight: three phases (0, 1, 2) of one 500 health bar. At the end of phase 0 and 1 the hit that would kill it is turned into
 * a revival: 600 ticks of healing 2 a tick while the Wither hides. Phase 2 is "armoured": arrows bounce and a hit is capped at 30.
 */
public final class BloodWitherRules {
    private BloodWitherRules() {
    }

    public static final double MAX_HEALTH = 500.0;
    public static final double ARMOR = 12.0;
    /** Experience dropped: 4954 x 7. */
    public static final int XP_REWARD = 4954 * 7;
    public static final int BASE_ATTACK_INTERVAL = 700;
    /** The Wither is invulnerable and builds the arena for this many ticks after it appears. */
    public static final int INTRO_TICKS = 240;
    public static final int REVIVE_TICKS = 600;
    public static final float REVIVE_INSTANT_HEAL = 21.0F;
    public static final int ATTACK_KINDS = 9;
    /** Placeholder "attack" index used while reviving. */
    public static final int REVIVE_ATTACK = 9;
    public static final int ARENA_SIZE = 60;
    public static final int MAX_PHASE = 2;

    public static final float SKULL_DAMAGE = 15.0F;
    public static final float LASER_SKULL_DAMAGE = 50.0F;

    /** What an attack looks like: the ticks between two actions, whether it keeps summoned mobs to track, and how long the Wither hides. */
    public record AttackDetails(int delayBetween, boolean summoning, int passivity) {
    }

    /** Attack numbers per index (0 anvils, 1 TNT, 2 lightning, 3 horde, 4 crystal storm, 5 dragon, 6 blazes, 7 golems, 8 skull laser). */
    public static AttackDetails details(int index, int phase, int reviveTimer) {
        return switch (index) {
            case 0 -> new AttackDetails(8, false, 400);
            case 1 -> new AttackDetails(14, false, 300 + phase * 40);
            case 2 -> new AttackDetails(21 - phase * 2, false, 600);
            case 3 -> new AttackDetails(300, false, 750 + phase * 50);
            case 4 -> new AttackDetails(-1, true, 1000);
            case 5, 6, 7 -> new AttackDetails(-1, true, -1);
            case 8 -> new AttackDetails(2, false, 700);
            default -> new AttackDetails(80, false, reviveTimer);
        };
    }

    /** A hit on the Wither: divided by 1.5, then a cap of 15 (30 when armoured); a hit under the cap is multiplied back, at most 30. */
    public static float damage(float amount, boolean armored) {
        amount /= 1.5F;
        float cap = armored ? 30.0F : 15.0F;
        if (amount > cap) {
            return cap;
        }
        return Math.min(amount * 1.5F, 30.0F);
    }

    /** True when this hit would bring the Wither to (or under) 1 health in a phase that still has a revival left. */
    public static boolean advancesPhase(int phase, float health, float cappedDamage) {
        return phase < MAX_PHASE && health <= cappedDamage + 1.0F;
    }

    /** Base attack interval after the Wither entered {@code newPhase}: minus (50 x phase + 50). */
    public static int intervalAfterPhase(int interval, int newPhase) {
        return interval - (newPhase * 50 + 50);
    }

    /** The attack counter jumps here on a phase change, so the revival begins at once. */
    public static int attackCounterAfterPhase(int interval) {
        return interval + 199;
    }

    /** The cycle length of the attack counter: an attack starts when the counter reaches {@code interval + 199} in this modulus. */
    public static int cycleLength(int interval) {
        return interval + 200;
    }

    public static boolean attackDue(int witherAttack, int interval) {
        return Math.floorMod(witherAttack, cycleLength(interval)) == cycleLength(interval) - 1;
    }

    /** The next attack number: {@code draw} is called until it gives a different one than the last. */
    public static int pickAttack(int last, java.util.function.IntUnaryOperator draw) {
        int i;
        do {
            i = draw.applyAsInt(ATTACK_KINDS);
        } while (i == last);
        return i;
    }

    public static boolean announcesAttack(long ticksExisted, int interval) {
        return ticksExisted % interval == interval - 1;
    }

    // ---- anvils, TNT, lightning ----

    /** Anvil rain: the columns run from -1-phase to phase+1 on one axis and -1 to 1 on the other. */
    public static int anvilColumnsX(int phase) {
        return 3 + 2 * phase;
    }

    /** Ticks an anvil takes to fall 20 blocks in the source, used to aim ahead of a walking player. */
    public static final double ANVIL_LEAD_TICKS = 31.62277660168379;

    public static int tntFuseTicks(int height) {
        return (int) Math.sqrt(800.0 * height / 16.0);
    }

    public static int tntFuse(int height, double multiplier) {
        return (int) (tntFuseTicks(height) * multiplier);
    }

    public enum LightningStep { TELEGRAPH, STRIKE, CROSS }

    /** Lightning attack cycles of 4: 1 and 2 telegraph with blasts in the sky, 3 strikes, 0 strikes four more around it. */
    public static LightningStep lightningStep(int cycle) {
        return switch (Math.floorMod(cycle, 4)) {
            case 3 -> LightningStep.STRIKE;
            case 0 -> LightningStep.CROSS;
            default -> LightningStep.TELEGRAPH;
        };
    }

    public static final int LIGHTNING_SPOTS = 10;
    public static final int LIGHTNING_SPREAD = 5;

    /** A lightning spot: 3 to 27 blocks from the arena centre on each axis, either side. */
    public static int lightningOffset(boolean negative, int draw0to24) {
        return (negative ? -1 : 1) * (3 + draw0to24);
    }

    // ---- the horde ----

    public enum Horde { ZOMBIE, SKELETON, CREEPER, SPIDER, ENDERMAN, WITCH, BLAZE, SLIME, MAGMA_CUBE, SHADOW_ZOMBIE, FIRE_CREEPER, SILVERFISH, PIGLIN, MINION, BLOOD_ZOMBIE }

    public static int hordeSize(int phase) {
        return 6 + phase * 3;
    }

    /** The standard horde table, a roll of 0 to 68. */
    public static Horde horde(int roll) {
        if (roll <= 9) return Horde.ZOMBIE;
        if (roll <= 17) return Horde.SKELETON;
        if (roll <= 24) return Horde.CREEPER;
        if (roll <= 30) return Horde.SPIDER;
        if (roll <= 32) return Horde.ENDERMAN;
        if (roll == 33) return Horde.WITCH;
        if (roll <= 35) return Horde.BLAZE;
        if (roll <= 39) return Horde.SLIME;
        if (roll <= 43) return Horde.MAGMA_CUBE;
        if (roll <= 49) return Horde.SHADOW_ZOMBIE;
        if (roll <= 56) return Horde.FIRE_CREEPER;
        if (roll <= 61) return Horde.SILVERFISH;
        if (roll <= 63) return Horde.PIGLIN;
        if (roll == 64) return Horde.MINION;
        if (roll <= 68) return Horde.BLOOD_ZOMBIE;
        return Horde.ZOMBIE;
    }

    // ---- scattered mobs ----

    public enum Pooled { MINION, ZOMBIE, SHADOW_ZOMBIE, CREEPER, SKELETON, SPIDER, LIGHTNING_CREEPER, FIRE_CREEPER, BLOOD_ZOMBIE, CAVE_SPIDER, OBSIDIAN_CREEPER, WITCH, BLAZE, PIGLIN, JUNGLE_SPIDER, NITRO_CREEPER }

    private static final List<Pooled> STANDARD = List.of(Pooled.MINION, Pooled.ZOMBIE, Pooled.SHADOW_ZOMBIE, Pooled.CREEPER, Pooled.SKELETON, Pooled.SPIDER);
    private static final List<Pooled> ADVANCED = List.of(Pooled.LIGHTNING_CREEPER, Pooled.FIRE_CREEPER, Pooled.BLOOD_ZOMBIE, Pooled.CAVE_SPIDER, Pooled.OBSIDIAN_CREEPER);
    private static final List<Pooled> EXTREME = List.of(Pooled.WITCH, Pooled.BLAZE, Pooled.PIGLIN, Pooled.JUNGLE_SPIDER, Pooled.NITRO_CREEPER);

    /** Every 120 ticks one in 8: a weight grows with the phase and the age of the fight (ticks / 100). */
    public static int scatterWeight(int draw, int phase, long ticksExisted) {
        return draw + (int) (ticksExisted / 100);
    }

    public static int scatterWeightBound(int phase) {
        return 20 * (phase + 1);
    }

    /** The weight used for the pool: raised to at least 11, at most 100. */
    public static int clampWeight(int weight) {
        return Math.max(11, Math.min(weight + 1, 100));
    }

    public static int scatterCount(int clampedWeight, int drawA, int drawB) {
        return drawA + drawB + 1;
    }

    public static int scatterCountBoundA(int clampedWeight) {
        return Math.max(clampedWeight / 20, 1);
    }

    public static int scatterBound(int clampedWeight) {
        return scatterCountBoundA(clampedWeight);
    }

    public static List<Pooled> pool(int weight) {
        if (weight < 20) return STANDARD;
        if (weight < 40) return ADVANCED;
        return EXTREME;
    }

    public static boolean speedEffect(int draw, int weight) {
        return draw > 20;
    }

    public static boolean strengthEffect(int draw) {
        return draw > 40;
    }

    // ---- crystal storm, golems, laser ----

    public static int stormMax(int phase) {
        return 30 + phase * 8;
    }

    public static boolean stormSpawns(int tracked, int phase, int passivityLeft) {
        return tracked < stormMax(phase) && passivityLeft > 50;
    }

    public static boolean stormClears(int passivityLeft) {
        return passivityLeft <= 50;
    }

    public static int golemCount(int phase) {
        return 4 + phase * 2;
    }

    public static int laserStep(int index, int phase, int direction) {
        return index + (2 + phase) * direction;
    }

    /** The laser turns around with a chance of one in this many per action. */
    public static int laserTurnOdds(int phase) {
        return 150 - phase * 50;
    }

    // ---- reviving ----

    public enum Revive { NONE, POTION_WARNING, LEARN_FIGHT, POTION_WIPE, GAPPLE_NOTICE, GAPPLE_PLAN, GAPPLE_EJECT }

    /** What the Wither does at this moment of a revival (the timer counts down from 600). Phase 1 punishes potions, phase 2 golden apples. */
    public static Revive reviveEvent(int phase, int reviveTimerAfterTick, boolean hasPotions, boolean hasGapples) {
        if (phase == 1 && hasPotions) {
            return switch (reviveTimerAfterTick) {
                case 500 -> Revive.POTION_WARNING;
                case 420 -> Revive.LEARN_FIGHT;
                case 400 -> Revive.POTION_WIPE;
                default -> Revive.NONE;
            };
        }
        if (phase == 2 && hasGapples) {
            return switch (reviveTimerAfterTick) {
                case 500 -> Revive.GAPPLE_NOTICE;
                case 420 -> Revive.GAPPLE_PLAN;
                case 400 -> Revive.GAPPLE_EJECT;
                default -> Revive.NONE;
            };
        }
        return Revive.NONE;
    }

    // ---- the arena ----

    /**
     * The order the arena floor is laid in: a square spiral from the middle cell outwards, as cell indexes {@code x + z * size}. Every
     * cell appears once. The source lays 20 cells a tick over the ticks 230 down to 51 of the intro.
     */
    public static int[] arenaOrder(int size) {
        int[] order = new int[size * size];
        int count = 0;
        int x = size / 2;
        int z = size / 2;
        if (x >= 0 && x < size && z >= 0 && z < size) {
            order[count++] = x + z * size;
        }
        int step = 1;
        while (count < order.length) {
            for (int i = 0; i < step && count < order.length; i++) {
                x++;
                if (x >= 0 && x < size && z >= 0 && z < size) order[count++] = x + z * size;
            }
            for (int i = 0; i < step && count < order.length; i++) {
                z--;
                if (x >= 0 && x < size && z >= 0 && z < size) order[count++] = x + z * size;
            }
            step++;
            for (int i = 0; i < step && count < order.length; i++) {
                x--;
                if (x >= 0 && x < size && z >= 0 && z < size) order[count++] = x + z * size;
            }
            for (int i = 0; i < step && count < order.length; i++) {
                z++;
                if (x >= 0 && x < size && z >= 0 && z < size) order[count++] = x + z * size;
            }
            step++;
        }
        return order;
    }

    /** Intro ticks left in which the floor is laid. */
    public static boolean laysFloor(int introLeft) {
        return introLeft >= 51 && introLeft <= 230;
    }

    /** Cells laid on this intro tick: [from, to) of the order array, 20 a tick. */
    public static int[] floorSlice(int introLeft, int cells) {
        int start = (230 - introLeft) * 20;
        return new int[] {Math.min(start, cells), Math.min(start + 20, cells)};
    }

    // ---- time ----

    /** Time of the next solar eclipse morning: the next even day count, shortly after dawn. Never the time we are in. */
    public static long nextEclipseTime(long currentTime) {
        int day = (int) Math.ceil(currentTime / 24000.0);
        int next = day % 2 == 0 ? day + 2 : day + 1;
        long t = (next - 1) * 24000L + 1000L;
        while (t <= currentTime) {
            next += 2;
            t = (next - 1) * 24000L + 1000L;
        }
        return t;
    }
}
