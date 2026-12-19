package io.github.neworangecatfish.btcf.tool;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * BTW enchanting table rules (read from the patched {@code EnchantingScreenHandler} and {@code EnchantmentHelper}):
 * bookshelves count anywhere in the 7 x 5 x 7 box around the table (x and z -3..3, y -2..2) as long as one of their four
 * horizontal neighbours is air, up to 30 of them. The three options cost 1 level, a random 2..max-1 and max, where
 * max = shelves / 2 clamped to 1..15. Bows cannot be enchanted at the table and shears can, with iron enchantability.
 */
public final class EnchantRules {
    private EnchantRules() {}

    public static final int MAX_SHELVES = 30;
    public static final int MAX_LEVEL = 15;
    public static final int SHEARS_ENCHANTABILITY = 14; // ToolMaterial.IRON

    /** Level cost of table option {@code slot} (0..2). {@code nextInt(n)} is a uniform random int in [0, n). */
    public static int requiredLevel(IntUnaryOperator nextInt, int slot, int shelves) {
        if (slot == 0) return 1;
        int max = Math.min(shelves, MAX_SHELVES) >> 1;
        if (max <= 0) max = 1;
        else if (max > MAX_LEVEL) max = MAX_LEVEL;
        if (slot == 1) {
            int level = 1;
            if (max > 1) {
                level = 2;
                if (max > 3) level += nextInt.applyAsInt(max - 2);
            }
            return level;
        }
        return max;
    }

    /** Offsets (x, y, z) of every cell that may hold a bookshelf, the table cell excluded. */
    public static List<int[]> cubeOffsets() {
        List<int[]> out = new ArrayList<>();
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                for (int y = -2; y <= 2; y++) {
                    if (x == 0 && y == 0 && z == 0) continue;
                    out.add(new int[] {x, y, z});
                }
            }
        }
        return out;
    }
}
