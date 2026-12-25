package io.github.neworangecatfish.btcf.create;

/**
 * Every number of the Create side in one place, no Minecraft or Create classes, so JUnit can pin them.
 *
 * Create counts stress in units that scale with rotation speed: a block has an impact (or a capacity) at 1 RPM and
 * the network total is that times the RPM. So "SU" below is {@code impact * rpm}. Values are balance choices, not
 * measured in play (needs-playtest).
 */
public final class CreateNumbers {
    private CreateNumbers() {}

    /** Hand cranks. The stone crank is the early BTW one: slow and weak. The andesite crank is Create's own (32 RPM). */
    public static final int STONE_CRANK_RPM = 16;
    public static final int ANDESITE_CRANK_RPM = 32;
    /** Capacity at 1 RPM: stone gives 4 x 16 = 64 SU, andesite 8 x 32 = 256 SU (a Create water wheel is about 256). */
    public static final double STONE_CRANK_CAPACITY = 4.0;
    public static final double ANDESITE_CRANK_CAPACITY = 8.0;
    /** Impact at 1 RPM of the BTW machines that run on Create power. */
    public static final double TURNTABLE_IMPACT = 1.0;
    public static final double HOPPER_IMPACT = 2.0;
    public static final double PULLEY_IMPACT = 4.0;

    /**
     * Impact at 1 RPM of the plain BTW machines next to a Create shaft. Owner's decision: they count toward the network's
     * limit. The numbers are first picks, next to Create's own (millstone 4, press and crushing wheel 8). One stone hand
     * crank (4 per RPM at its speed) runs one mill stone, or two bellows.
     */
    public static final double BELLOWS_IMPACT = 2.0;
    public static final double MILLSTONE_IMPACT = 4.0;
    public static final double SAW_IMPACT = 4.0;
    /** A cauldron or crucible that a shaft tips over. */
    public static final double TIPPED_VESSEL_IMPACT = 1.0;
    public static final double LOOM_IMPACT = 2.0;
    public static final double SCREW_PUMP_IMPACT = 4.0;
    public static final double ARCANE_VESSEL_IMPACT = 2.0;
    public static final double OTHER_MACHINE_IMPACT = 1.0;

    /** A BTW machine on Create power is on at or above this many RPM (either direction) and while not overstressed. */
    public static final float MIN_RPM = 4.0F;

    /** Kinetic dynamo: impact at 1 RPM. 64 RPM gives 256 SU. */
    public static final double DYNAMO_IMPACT = 4.0;
    /** Mekanism counts 1 J as 0.4 FE. One SU of work per tick is treated as 1 J, so 256 SU at 50 percent is 51 FE a tick. */
    public static final double FE_PER_SU = 0.4;
    public static final int EFFICIENCY_MIN = 5;
    public static final int EFFICIENCY_MAX = 50;
    public static final int EFFICIENCY_DEFAULT = 50; // was 20; raised to the cap on purpose (owner 2026-12-20). Spamming wheels is limited by stress and the cap, not by a harsh converter
    public static final int DYNAMO_BUFFER_FE = 4000;
    /** Most FE a dynamo hands to one neighbour per tick. */
    public static final int DYNAMO_PUSH_FE = 1000;

    /**
     * Anti water wheel spam: all running dynamos of the WORLD (every network, every dimension, see {@link DynamoWorldCap}) share a falling
     * curve. The first counts in full, every further one counts 75 percent of the one before, so a world of any size gives at most 4 dynamos'
     * worth (about 2.7 with 4 dynamos, 3.8 with 10). Stress is still taken in full, so extra dynamos only waste it. (Owner 2026-12-20: no
     * spamming wheels for endless power, and no dodging the cap with separate networks.)
     */
    public static final double DYNAMO_FALLOFF = 0.75;

    /** Share of its own output that each of {@code count} dynamos in the world keeps (1.0 for a lone dynamo). */
    public static double dynamoNetworkShare(int count) {
        if (count <= 1) {
            return 1.0;
        }
        double total = (1.0 - Math.pow(DYNAMO_FALLOFF, count)) / (1.0 - DYNAMO_FALLOFF);
        return total / count;
    }

    /** Most water wheels (small or large, one each) on one chain of connected Create blocks; the config key can change it (1 to 100). */
    public static final int WATER_WHEELS_DEFAULT = 10;
    public static final int WATER_WHEELS_MIN = 1;
    public static final int WATER_WHEELS_MAX = 100;
    /** Most blocks the placement check walks through; a chain bigger than this is only counted up to here. */
    public static final int WATER_WHEEL_SEARCH_LIMIT = 2048;

    /** True when a chain holds more wheels than the cap allows. */
    public static boolean waterWheelsOverLimit(int wheels, int max) {
        return wheels > max;
    }

    public static int clampWheelCap(int cap) {
        return Math.max(WATER_WHEELS_MIN, Math.min(WATER_WHEELS_MAX, cap));
    }

    public static int clampEfficiency(int percent) {
        return Math.max(EFFICIENCY_MIN, Math.min(EFFICIENCY_MAX, percent));
    }

    /** SU the dynamo takes from the network at this speed. */
    public static double dynamoSu(float rpm) {
        return DYNAMO_IMPACT * Math.abs(rpm);
    }

    /** FE per tick (fractional) at this speed and efficiency percent, for a dynamo that is alone on its network. */
    public static double dynamoFePerTick(float rpm, int efficiencyPercent) {
        return dynamoSu(rpm) * clampEfficiency(efficiencyPercent) / 100.0 * FE_PER_SU;
    }

    /** True when a machine at this speed counts as powered. */
    public static boolean machineRuns(float rpm) {
        return Math.abs(rpm) >= MIN_RPM;
    }
}
