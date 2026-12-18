package io.github.neworangecatfish.btcf.heat.recipe;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.SimpleContainer;

/**
 * Recipe lookup used by the heat machines. This is the single seam to the recipe-type work: until the recipe types
 * land, recipes are plain in-code lists filled by {@link #registerBuiltIn()} or by tests. To wire the real
 * recipe types, replace the bodies of the {@code find*} methods (the machines only call these).
 * Order matters: the first matching recipe wins, as in BTW.
 */
public final class HeatRecipes {
    private HeatRecipes() {}

    public static final List<VesselRecipe> CAULDRON = new CopyOnWriteArrayList<>();
    public static final List<VesselRecipe> STOKED_CAULDRON = new CopyOnWriteArrayList<>();
    public static final List<VesselRecipe> CRUCIBLE = new CopyOnWriteArrayList<>();
    public static final List<VesselRecipe> STOKED_CRUCIBLE = new CopyOnWriteArrayList<>();
    public static final List<KilnRecipe> KILN = new CopyOnWriteArrayList<>();
    public static final List<GridRecipe> SOULFORGE = new CopyOnWriteArrayList<>();

    /** Cleared by tests so they do not depend on each other. */
    public static void clearAll() {
        CAULDRON.clear(); STOKED_CAULDRON.clear(); CRUCIBLE.clear(); STOKED_CRUCIBLE.clear(); KILN.clear(); SOULFORGE.clear();
    }

    public static Optional<VesselRecipe> findVessel(List<VesselRecipe> list, List<ItemStack> contents) {
        for (VesselRecipe r : list) if (r.matches(contents)) return Optional.of(r);
        return Optional.empty();
    }

    public static Optional<KilnRecipe> findKiln(BlockState state) {
        for (KilnRecipe r : KILN) if (r.input().test(state)) return Optional.of(r);
        return Optional.empty();
    }

    public static Optional<GridRecipe> findSoulforge(List<ItemStack> grid, int w, int h) {
        for (GridRecipe r : SOULFORGE) if (r.matches(grid, w, h)) return Optional.of(r);
        return Optional.empty();
    }

    /** Cooked result of a campfire: vanilla campfire cooking recipes (BTW's own 9 rows come with the recipe types). */
    public static Optional<ItemStack> findCampfire(Level level, ItemStack in) {
        if (in.isEmpty()) return Optional.empty();
        return level.getRecipeManager()
                .getRecipeFor(RecipeType.CAMPFIRE_COOKING, new SimpleContainer(in), level)
                .map(r -> r.getResultItem(level.registryAccess()).copy());
    }

    /** Result of a furnace-type smelting recipe, used by the cauldron to cook one food item. */
    public static Optional<ItemStack> findSmelting(Level level, ItemStack in) {
        if (in.isEmpty()) return Optional.empty();
        return level.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SimpleContainer(in), level)
                .map(r -> r.getResultItem(level.registryAccess()).copy());
    }
}
