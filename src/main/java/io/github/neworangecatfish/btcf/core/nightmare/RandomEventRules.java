package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Nightmare Mode's Random Events (read from Nightmare Mode 1.1.6 by elmi2305, MIT, {@code NMEvents}; new code): on certain day
 * numbers something happens for that day or night. The first match in the order below wins. Pure Java.
 */
public final class RandomEventRules {
    private RandomEventRules() {}

    public enum Event {
        NONE(0, false, false, false),
        /** Days whose number ends in 33: it rains and slimes spawn in the rain. */
        SLIME_RAIN(33, false, true, true),
        /** Days ending in 76: new slimes are bigger and count as eclipsed. */
        JELLY_SLIMES(76, false, true, false),
        /** Every 37th day: crops grow very fast and lose their weeds. */
        GREAT_HARVEST(37, false, false, true),
        /** The night of every 100th day (handled by the Hell rules). */
        HELL(100, true, false, true),
        /** Every 50th day: leaves tick faster (not ported). */
        TREE_HARVEST(50, false, false, false),
        /** Nights whose day number ends in 42: rain, and two new zombies, skeletons or creepers in three come as spiders. */
        SPIDER_RAIN(42, true, true, true);

        public final int number;
        public final boolean atNight;
        /** True: the day number ends with {@link #number}; false: it is a multiple of it. */
        public final boolean endsWith;
        /** True: only from hardmode (the Nether) on. */
        public final boolean hardmodeOnly;

        Event(int number, boolean atNight, boolean endsWith, boolean hardmodeOnly) {
            this.number = number;
            this.atNight = atNight;
            this.endsWith = endsWith;
            this.hardmodeOnly = hardmodeOnly;
        }
    }

    /** The event running at this moment, or NONE. */
    public static Event at(NightmareStage stage, long dayTime) {
        if (Math.floorMod(dayTime, 24000L) == 0) {
            return Event.NONE;
        }
        boolean night = NightmareRules.isNight(dayTime);
        int day = NightmareRules.dayCount(dayTime);
        for (Event e : Event.values()) {
            if (e == Event.NONE || e.atNight != night || e.hardmodeOnly && stage == NightmareStage.PRE_HARDMODE || day <= 0) {
                continue;
            }
            boolean match = e.endsWith ? Integer.toString(day).endsWith(Integer.toString(e.number)) : day % e.number == 0;
            if (match) {
                return e;
            }
        }
        return Event.NONE;
    }

    /** During Spider Rain a new zombie, skeleton or creeper is a spider instead unless this roll of 0 to 2 is 0. */
    public static boolean becomesSpider(int roll3) {
        return roll3 != 0;
    }

    /** Spider Rain spiders have 16 more health and see 32 blocks. */
    public static final double SPIDER_RAIN_HEALTH = 16.0;
    public static final double SPIDER_RAIN_RANGE = 32.0;
}
