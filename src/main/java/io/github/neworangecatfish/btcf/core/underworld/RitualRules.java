package io.github.neworangecatfish.btcf.core.underworld;

import java.util.ArrayList;
import java.util.List;

/**
 * The numbers of the Underworld ritual, from Nightmare Mode (elmi2305, MIT): the altar around a Portal Core, how long the ritual
 * takes and the three waves that attack it. No game classes, so JUnit checks them.
 */
public final class RitualRules {
    private RitualRules() {}

    /** Ticks a ritual takes (the source's 20 * 65). */
    public static final int DURATION = 20 * 65;
    /** Ticks between two checks that the altar still stands. */
    public static final int CHECK_INTERVAL = 40;
    /** Ticks the altar is dead after a failed ritual. */
    public static final int FAILED_COOLDOWN = 20 * 8;
    /** Height of the gathering storm above the core. */
    public static final double BLOB_HEIGHT = 12.0;
    /** When the waves come (ticks into the ritual) and how many mobs each has. */
    private static final int[] WAVE_TICKS = {20, 420, 820};
    private static final int[] WAVE_SIZES = {5, 7, 9};
    /** Ring around the core the wave mobs appear in. */
    public static final double WAVE_MIN_RADIUS = 9.0;
    public static final double WAVE_RADIUS_SPREAD = 5.0;

    public static int waves() {
        return WAVE_TICKS.length;
    }

    /** True when wave number {@code spawned} (0 is the first) is due at this tick. */
    public static boolean waveDue(int spawned, int ritualTicks) {
        return spawned < WAVE_TICKS.length && ritualTicks >= WAVE_TICKS[spawned];
    }

    public static int waveSize(int spawned) {
        return WAVE_SIZES[spawned];
    }

    /** The ritual is over: the time has passed and nothing of the waves is left alive. */
    public static boolean complete(int ritualTicks, int livingWaveMobs) {
        return ritualTicks >= DURATION && livingWaveMobs == 0;
    }

    /**
     * The blocks of soulforged steel the altar needs, as offsets from the core: a pillar of four under it, four bridges
     * diagonal to the pillar two down, and four corner posts two blocks high.
     */
    public static List<int[]> steelOffsets() {
        List<int[]> offsets = new ArrayList<>();
        for (int y = 1; y <= 4; y++) {
            offsets.add(new int[] {0, -y, 0});
        }
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                offsets.add(new int[] {x, -2, z});
            }
        }
        for (int x = -2; x <= 2; x += 4) {
            for (int z = -2; z <= 2; z += 4) {
                offsets.add(new int[] {x, -3, z});
                offsets.add(new int[] {x, -4, z});
            }
        }
        return offsets;
    }
}
