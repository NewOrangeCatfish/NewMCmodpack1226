package io.github.neworangecatfish.btcf.heat.recipe;

import io.github.neworangecatfish.btcf.recipe.BtcfRecipes;
import io.github.neworangecatfish.btcf.recipe.BulkSystem;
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

    public static List<VesselRecipe> local(BulkSystem system) {
        return switch (system) {
            case CAULDRON -> CAULDRON;
            case STOKED_CAULDRON -> STOKED_CAULDRON;
            case CRUCIBLE -> CRUCIBLE;
            case STOKED_CRUCIBLE -> STOKED_CRUCIBLE;
            default -> List.of();
        };
    }

    public static Optional<VesselMatch> findVessel(Level level, BulkSystem system, List<ItemStack> contents) {
        for (VesselRecipe r : local(system)) if (r.matches(contents)) return Optional.of(r);
        boolean nightmare = system == BulkSystem.STOKED_CRUCIBLE && io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled();
        if (nightmare) {
            Optional<VesselMatch> nm = io.github.neworangecatfish.btcf.nightmare.NightmareRecipes.find(contents);
            if (nm.isPresent()) return nm;
        }
        return BtcfRecipes.findBulk(level, system, contents)
                .filter(r -> !nightmare || !io.github.neworangecatfish.btcf.nightmare.NightmareRecipes.removed(contents, r.outputs()))
                .map(r -> new VesselMatch() {
            @Override public List<ItemStack> outputs() { return r.outputs(); }
            @Override public boolean consume(List<ItemStack> c) { return r.consume(c); }
        });
    }

    /** Kiln match: cook time multiplier and the items the block turns into. */
    public record KilnMatch(int multiplier, List<ItemStack> outputs) {}

    public static Optional<KilnMatch> findKiln(Level level, BlockState state) {
        for (KilnRecipe r : KILN) if (r.input().test(state)) return Optional.of(new KilnMatch(r.multiplier(), r.copyOutputs()));
        return BtcfRecipes.findKiln(level, state).map(r -> new KilnMatch(r.cookTimeMultiplier(), r.outputs()));
    }

    /** Result of a soulforge grid (16 cells, row by row), or empty. */
    public static Optional<ItemStack> findSoulforge(Level level, List<ItemStack> grid, int w, int h) {
        for (GridRecipe r : SOULFORGE) if (r.matches(grid, w, h)) return Optional.of(r.result().copy());
        return BtcfRecipes.findSoulforge(level, grid).flatMap(r -> r.outputs().stream().findFirst());
    }

    /** Cooked result of a campfire: vanilla campfire cooking recipes (BTW's own 9 rows come with the recipe types). */
    public static Optional<ItemStack> findCampfire(Level level, ItemStack in) {
        if (in.isEmpty()) return Optional.empty();
        return level.getRecipeManager()
                .getRecipeFor(RecipeType.CAMPFIRE_COOKING, new SimpleContainer(in), level)
                .map(r -> r.getResultItem(level.registryAccess()).copy());
    }

    public static Optional<net.minecraft.world.item.crafting.SmeltingRecipe> findSmeltingRecipe(Level level, ItemStack in) {
        if (in.isEmpty()) return Optional.empty();
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SimpleContainer(in), level);
    }

    /** Result of a furnace-type smelting recipe, used by the cauldron to cook one food item. */
    public static Optional<ItemStack> findSmelting(Level level, ItemStack in) {
        if (in.isEmpty()) return Optional.empty();
        return level.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SimpleContainer(in), level)
                .map(r -> r.getResultItem(level.registryAccess()).copy());
    }
}
