package io.github.neworangecatfish.btcf.endgame.logic;

/**
 * Pure rules of the infernal enchanter (read from InfernalEnchanterContainer, BTW CE 3.1.1).
 * The scroll names one enchantment. The player picks a power level 1 to maxPower; each level has a cost in player
 * levels. Costs depend on the highest power level the enchantment can reach on the item (max 5), grow with the number
 * of enchantments already on the item, and need as many bookshelves around the enchanter as the cost.
 */
public final class InfernalRules {
    private InfernalRules() {}

    public static final int MAX_POWER = 5;
    public static final int BOOKSHELF_RADIUS = 8;
    public static final double MAX_USE_DISTANCE_SQ = 64.0;
    public static final int ITEM_DEFAULT_MAX_COST = 0;

    private static final int[][] LADDER = {
            {},
            {30},
            {15, 30},
            {10, 20, 30},
            {8, 15, 23, 30},
            {6, 12, 18, 24, 30},
    };

    /**
     * The five button costs. A button is 0 when it is not offered. {@code maxPower} is the top power level of the
     * enchantment on this item (1 to 5), {@code existingEnchants} the number of enchantments the item already has,
     * {@code maxBaseCost} the item's infernal maximum enchantment cost (0 = the item cannot be enchanted here).
     */
    public static int[] costs(int maxPower, int existingEnchants, int maxBaseCost) {
        return costs(LADDER, 30, maxPower, existingEnchants, maxBaseCost);
    }

    /** Nightmare Mode's cheaper ladder (its InfernalEnchanterContainerMixin): the top button costs 20, not 30. */
    private static final int[][] NIGHTMARE_LADDER = {
            {},
            {20},
            {10, 20},
            {10, 15, 20},
            {8, 10, 15, 20},
            {6, 8, 10, 15, 20},
    };
    /** Levels added for each enchantment already on the item under Nightmare Mode; blood gear adds less. */
    public static final int NIGHTMARE_PER_ENCHANT = 20, NIGHTMARE_PER_ENCHANT_BLOOD = 10;

    public static int[] nightmareCosts(int maxPower, int existingEnchants, int maxBaseCost, boolean bloodItem) {
        return costs(NIGHTMARE_LADDER, bloodItem ? NIGHTMARE_PER_ENCHANT_BLOOD : NIGHTMARE_PER_ENCHANT, maxPower, existingEnchants, maxBaseCost);
    }

    /** The highest base cost Nightmare Mode can ask of an item with this limit. */
    public static int nightmareMaxCost(int maxBaseCost) {
        return Math.min(maxBaseCost, 20);
    }

    /** Nightmare Mode: blood gear needs the whole price in levels but only takes four tenths of it (rounded up). */
    public static int bloodLevelsTaken(int price) {
        return Math.max(1, -(int) Math.floor(-price * 0.4));
    }

    private static int[] costs(int[][] ladders, int perEnchant, int maxPower, int existingEnchants, int maxBaseCost) {
        int[] out = new int[MAX_POWER];
        if (maxPower < 1 || maxPower > MAX_POWER || maxBaseCost <= 0) return out;
        int[] ladder = ladders[maxPower];
        int increment = existingEnchants * perEnchant; // (multiplier - 1) * 30 with multiplier = existing + 1
        for (int i = 0; i < ladder.length; i++) {
            if (ladder[i] <= maxBaseCost) out[i] = ladder[i] + increment;
        }
        return out;
    }

    /** True when the item can take another enchantment: under its infernal limit. */
    public static boolean hasRoom(int existingEnchants, int maxNumEnchants) {
        return existingEnchants < maxNumEnchants;
    }

    /** Button i (0-based) can be pressed with this many player levels and bookshelves. */
    public static boolean canAfford(int cost, int playerLevels, int bookshelves) {
        return cost > 0 && cost <= playerLevels && cost <= bookshelves;
    }

    /** Level reached by a top-cost enchant of the highest slot of a steel item: BTW's "max infernal enchant" test. */
    public static boolean isMaxSpend(int xpSpent, int maxNumEnchants, int maxBaseCost) {
        return xpSpent == maxNumEnchants * maxBaseCost;
    }
}
