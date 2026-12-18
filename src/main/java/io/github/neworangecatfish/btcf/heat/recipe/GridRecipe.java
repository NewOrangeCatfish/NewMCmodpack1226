package io.github.neworangecatfish.btcf.heat.recipe;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * A shaped recipe for the soulforge 4x4 grid. {@code pattern} is a row-major grid of width x height ingredients
 * (Ingredient.EMPTY for a hole); it may sit anywhere in the 4x4 grid. Not mirrored.
 */
public record GridRecipe(int width, int height, List<Ingredient> pattern, ItemStack result) {
    public GridRecipe {
        if (pattern.size() != width * height) throw new IllegalArgumentException("pattern size");
        pattern = List.copyOf(pattern);
        result = result.copy();
    }

    /** @param grid row-major, gridW x gridH */
    public boolean matches(List<ItemStack> grid, int gridW, int gridH) {
        for (int ox = 0; ox <= gridW - width; ox++) {
            for (int oy = 0; oy <= gridH - height; oy++) {
                if (matchesAt(grid, gridW, gridH, ox, oy)) return true;
            }
        }
        return false;
    }

    private boolean matchesAt(List<ItemStack> grid, int gw, int gh, int ox, int oy) {
        for (int x = 0; x < gw; x++) {
            for (int y = 0; y < gh; y++) {
                int px = x - ox;
                int py = y - oy;
                ItemStack s = grid.get(x + y * gw);
                Ingredient want = (px >= 0 && py >= 0 && px < width && py < height)
                        ? pattern.get(px + py * width) : Ingredient.EMPTY;
                if (want.isEmpty()) {
                    if (!s.isEmpty()) return false;
                } else if (!want.test(s)) {
                    return false;
                }
            }
        }
        return true;
    }
}
