package io.github.neworangecatfish.btcf.villager;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.IntUnaryOperator;

/**
 * Pure BTW villager trade rules (no Minecraft classes), from data/trades.json system.rules (BTW CE 3.1.1, CC BY 4.0):
 * 5 levels, experience needed 5, 7, 10, 15, 20, at most 8 offers, offers drawn by weight x trade level / current level.
 */
public final class TradeRules {
    private TradeRules() {}

    public static final int MAX_LEVEL = 5;
    public static final int MAX_OFFERS = 8;
    public static final int MAX_PICK_ATTEMPTS = 50;
    /** Experience needed to level up, indexed by level (index 0 unused). */
    public static final int[] XP_NEEDED = {0, 5, 7, 10, 15, 20};

    /** One pool entry as the picker sees it. */
    public record Entry(String id, int level, double weight, boolean mandatory, boolean levelUp) {}

    /**
     * The experience the client is told so that the vanilla trade screen's progress bar (it uses vanilla's thresholds 10, 70, 150,
     * 250 per level) fills at BTW's thresholds (5, 7, 10, 15, 20 per level): the same fraction of the level, on vanilla's scale.
     */
    public static int clientXp(int level, int xp) {
        int[] vanillaMin = {0, 0, 10, 70, 150, 250};
        int lvl = Math.max(1, Math.min(MAX_LEVEL, level));
        if (lvl >= MAX_LEVEL) {
            return xp;
        }
        int min = vanillaMin[lvl];
        int max = vanillaMin[lvl + 1];
        int need = xpNeeded(lvl);
        return min + Math.min(xp, need) * (max - min) / need;
    }

    public static int xpNeeded(int level) {
        return XP_NEEDED[Math.max(1, Math.min(MAX_LEVEL, level))];
    }

    /** Offers a villager has at a level: level plus the mandatory trades at or below it, capped at 8. */
    public static int maxOffers(int level, int mandatoryAtOrBelow) {
        return Math.min(level + mandatoryAtOrBelow, MAX_OFFERS);
    }

    /** Weight used when drawing: trade weight x trade level / current level, so higher level trades are favoured. */
    public static double adjustedWeight(Entry e, int currentLevel) {
        return e.weight() * e.level() / currentLevel;
    }

    /**
     * Ids to add to a villager of {@code level} that already offers {@code present}. Order: the level-up trade of the
     * level (levels 1 to 4), mandatory trades at or below the level, then weighted draws until the offer cap is met.
     * {@code uniform} gives a double in [0,1). Entries must already be the playable ones.
     */
    public static List<String> select(List<Entry> pool, int level, Set<String> present, java.util.function.DoubleSupplier uniform,
                                      IntUnaryOperator nextInt) {
        List<String> added = new ArrayList<>();
        Set<String> have = new java.util.HashSet<>(present);
        int mandatory = 0;
        for (Entry e : pool) {
            if (e.mandatory() && e.level() <= level) {
                mandatory++;
            }
        }
        int target = maxOffers(level, mandatory);
        if (level < MAX_LEVEL) {
            for (Entry e : pool) {
                if (e.levelUp() && e.level() == level && have.add(e.id())) {
                    added.add(e.id());
                }
            }
        }
        for (Entry e : pool) {
            if (e.mandatory() && e.level() <= level && have.add(e.id())) {
                added.add(e.id());
            }
        }
        List<Entry> candidates = new ArrayList<>();
        for (Entry e : pool) {
            if (!e.mandatory() && !e.levelUp() && e.level() <= level) {
                candidates.add(e);
            }
        }
        int attempts = 0;
        while (have.size() < target && !candidates.isEmpty() && attempts++ < MAX_PICK_ATTEMPTS) {
            double total = 0;
            for (Entry e : candidates) {
                total += adjustedWeight(e, level);
            }
            double r = uniform.getAsDouble() * total;
            Entry pick = candidates.get(candidates.size() - 1);
            for (Entry e : candidates) {
                r -= adjustedWeight(e, level);
                if (r < 0) {
                    pick = e;
                    break;
                }
            }
            if (have.add(pick.id())) {
                added.add(pick.id());
            }
        }
        // shuffle what was added now (Fisher-Yates)
        for (int i = added.size() - 1; i > 0; i--) {
            int j = nextInt.applyAsInt(i + 1);
            String t = added.get(i);
            added.set(i, added.get(j));
            added.set(j, t);
        }
        return added;
    }
}
