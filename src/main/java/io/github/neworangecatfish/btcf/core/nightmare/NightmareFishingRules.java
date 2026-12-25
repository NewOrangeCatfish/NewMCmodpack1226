package io.github.neworangecatfish.btcf.core.nightmare;

import java.util.List;
import java.util.Map;

/**
 * Nightmare Mode's fishing catches (its EntityFishHookMixin, 1.1.6 by elmi2305, MIT), written as tables. When the bobber bites,
 * a number is rolled below {@code cap * (5 - progress) / phase}; it names a special catch if it lands inside the table of the
 * world stage, and a fish otherwise. A full moon halves the range. Entries are item ids; the source's calamari, creeper chop,
 * magic arrow and blood milk are not ported, so their slots ({@link #NOT_PORTED}) give a fish.
 */
public final class NightmareFishingRules {
    private NightmareFishingRules() {}

    public record Entry(String item, int count) {}

    public static final String NOT_PORTED = "";

    private static final Map<Integer, Integer> CAPS = Map.of(0, 800, 1, 905, 2, 600, 3, 740);

    private static final List<List<Entry>> TABLES = List.of(
            List.of(e("minecraft:sugar_cane", 3), e("btcf:tangled_web", 9), e("btcf:iron_ore_chunk", 3), e("minecraft:melon_seeds", 1),
                    e("minecraft:bone", 10), e(NOT_PORTED, 3), e("btcf:hemp_seeds", 2), e("minecraft:ink_sac", 10), e("minecraft:clay_ball", 12),
                    e("btcf:sugar_cane_roots", 3), e("minecraft:golden_carrot", 1), e("btcf:mysterious_gland", 7)),
            List.of(e("minecraft:iron_nugget", 7), e("btcf:gold_ore_chunk", 4), e("minecraft:gold_nugget", 2), e("minecraft:melon_seeds", 5),
                    e("minecraft:arrow", 10), e("btcf:tanned_leather", 8), e("minecraft:enchanted_book", 2), e("btcf:witch_wart", 2),
                    e("btcf:emerald_pile", 6), e("btcf:gear", 12), e("btcf:mysterious_gland", 8), e(NOT_PORTED, 8), e("btcf:nethercoal", 3),
                    e("minecraft:glowstone_dust", 3), e("minecraft:book", 4), e("minecraft:diamond", 1), e("btcf:nm_blood_orb", 2)),
            List.of(e("minecraft:gold_nugget", 6), e("btcf:steel_nugget", 4), e("btcf:broadhead_arrow_head", 2), e("btcf:rope", 6),
                    e(NOT_PORTED, 8), e("minecraft:diamond", 1), e("btcf:soul_flux", 4), e("minecraft:experience_bottle", 7),
                    e("minecraft:book", 8), e("minecraft:emerald", 9)),
            List.of(e("btcf:nm_magic_feather", 4), e(NOT_PORTED, 3), e(NOT_PORTED, 5), e(NOT_PORTED, 2), e(NOT_PORTED, 9),
                    e("btcf:nm_silver_lump", 7), e("btcf:soul_flux", 9), e("btcf:nm_void_membrane", 1), e("btcf:nm_void_sack", 8),
                    e("btcf:nm_charred_flesh", 3), e("btcf:nm_ghast_tentacle", 4), e("btcf:nm_creeper_tear", 1), e("btcf:nm_spider_fangs", 6),
                    e("btcf:nm_speed_coil", 3), e("btcf:nm_water_rod", 9), e("btcf:nm_elemental_rod", 1)));

    private static Entry e(String item, int count) {
        return new Entry(item, count);
    }

    private static int stage(int progress) {
        return Math.max(0, Math.min(3, progress));
    }

    public static List<Entry> table(int progress) {
        return TABLES.get(stage(progress));
    }

    /** A full moon (moon phase 0) makes special catches twice as likely. */
    public static int phaseMultiplier(int moonPhase) {
        return moonPhase == 0 ? 2 : 1;
    }

    /** The range the roll is made in, for the plain baited rod (the source's iron fishing pole is not ported). */
    public static int range(int progress, int moonPhase) {
        int p = stage(progress);
        return (int) (CAPS.get(p) * ((double) (5 - p) / phaseMultiplier(moonPhase)));
    }

    /** The special catch for a roll in {@code [0, range)}, or null for a fish. */
    public static String catchAt(int progress, int roll) {
        int end = 0;
        for (Entry entry : table(progress)) {
            end += entry.count();
            if (roll < end) {
                return entry.item().isEmpty() ? null : entry.item();
            }
        }
        return null;
    }

    /** The percentage the announcement shows: the item's slots over the cap (halved on a full moon). */
    public static double rarityPercent(String item, int progress, int moonPhase) {
        int slots = table(progress).stream().filter(x -> x.item().equals(item)).mapToInt(Entry::count).sum();
        return slots * 100.0 / (CAPS.get(stage(progress)) / phaseMultiplier(moonPhase));
    }

    public static String rarityName(double percent) {
        double r = percent / 100.0;
        if (r >= 0.011) return "Common";
        if (r > 0.0073) return "Uncommon";
        if (r > 0.0035) return "Rare";
        if (r > 0.0025) return "Epic";
        if (r > 0.002) return "Legendary";
        return "Mythical";
    }

    /** The percentage with at most three decimals. */
    public static String format(double percent) {
        return new java.math.BigDecimal(Double.toString(percent)).setScale(3, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
