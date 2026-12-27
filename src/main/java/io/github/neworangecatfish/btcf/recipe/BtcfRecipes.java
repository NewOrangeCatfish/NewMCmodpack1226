package io.github.neworangecatfish.btcf.recipe;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The lookup API the machine code calls. One finder per BTW crafting system. All finders return the FIRST match in BTW's
 * own order (the "order" field of the recipe), because BTW lists are first-match-wins.
 *
 * <pre>
 * cauldron, stoked cauldron, crucible, stoked crucible, mill stone, loom: findBulk(level, system, contents)
 * kiln: findKiln(level, blockState)               saw: findSaw(level, blockState)
 * turntable: findTurntable(level, blockState)     piston packing: findPistonPacking(level, items)
 * hopper filtering: findHopperFiltering(level, item, filterBlock, soulFilter)
 * soulforge: findSoulforge(level, sixteenSlots)   log chopping: findLogChopping(level, item)
 * campfire: findCampfire(level, item)             furnace: findSmelting(level, item)   (vanilla recipe types)
 * </pre>
 */
public final class BtcfRecipes {
    private BtcfRecipes() {
    }

    /** A sorted list, with the recipes it was sorted from. */
    private record Sorted(List<?> from, List<?> sorted) {
    }

    /**
     * Sorting builds two id strings per comparison, and machines look recipes up every tick, so the sorted list is kept. It is
     * used again only while the recipe manager still holds the very same recipe objects in the same order, so a data pack
     * reload or a runtime recipe swap is picked up at once.
     */
    private static final Map<RecipeType<?>, Sorted> SORTED = new ConcurrentHashMap<>();

    /** All recipes of a type in BTW order (lowest "order" first, then by id). */
    @SuppressWarnings("unchecked")
    public static <T extends BtcfRecipe> List<T> ordered(Level level, RecipeType<T> type) {
        List<T> now = level.getRecipeManager().getAllRecipesFor(type);
        Sorted kept = SORTED.get(type);
        if (kept != null && sameObjects(kept.from(), now)) {
            return (List<T>) kept.sorted();
        }
        List<T> sorted = now.stream()
                .sorted(Comparator.comparingInt((T r) -> r.order()).thenComparing(r -> r.getId().toString()))
                .toList();
        SORTED.put(type, new Sorted(now, sorted));
        return sorted;
    }

    private static boolean sameObjects(List<?> a, List<?> b) {
        if (a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            if (a.get(i) != b.get(i)) {
                return false;
            }
        }
        return true;
    }

    public static Optional<BulkRecipe> findBulk(Level level, BulkSystem system, List<ItemStack> contents) {
        // Every bulk recipe needs at least one item, so an empty machine has no recipe: idle machines ask every tick.
        if (contents.stream().allMatch(ItemStack::isEmpty)) {
            return Optional.empty();
        }
        return ordered(level, BtcfRecipeTypes.BULK.get(system)).stream().filter(r -> r.matches(contents)).findFirst();
    }

    public static Optional<KilnRecipe> findKiln(Level level, BlockState state) {
        return ordered(level, BtcfRecipeTypes.KILN).stream().filter(r -> r.matches(state)).findFirst();
    }

    public static Optional<SawRecipe> findSaw(Level level, BlockState state) {
        return ordered(level, BtcfRecipeTypes.SAW).stream().filter(r -> r.matches(state)).findFirst();
    }

    public static Optional<TurntableRecipe> findTurntable(Level level, BlockState state) {
        return ordered(level, BtcfRecipeTypes.TURNTABLE).stream().filter(r -> r.matches(state)).findFirst();
    }

    public static Optional<PistonPackingRecipe> findPistonPacking(Level level, List<ItemStack> items) {
        return ordered(level, BtcfRecipeTypes.PISTON_PACKING).stream().filter(r -> r.matches(items)).findFirst();
    }

    /**
     * @param soulFilter true when the filter is the soul sand kind (soul recipes), false for ordinary filters
     */
    public static Optional<HopperFilteringRecipe> findHopperFiltering(Level level, ItemStack item, BlockState filter, boolean soulFilter) {
        return ordered(level, BtcfRecipeTypes.HOPPER_FILTERING).stream()
                .filter(r -> r.isSoulRecipe() == soulFilter && r.matches(item, filter)).findFirst();
    }

    /** @param cells the 16 slots of the soulforge grid, row by row */
    public static Optional<SoulforgeRecipe> findSoulforge(Level level, List<ItemStack> cells) {
        return ordered(level, BtcfRecipeTypes.SOULFORGE).stream().filter(r -> r.matches(cells)).findFirst();
    }

    public static Optional<LogChoppingRecipe> findLogChopping(Level level, ItemStack input) {
        return ordered(level, BtcfRecipeTypes.LOG_CHOPPING).stream().filter(r -> r.matches(input)).findFirst();
    }

    /** Campfire cooking uses the vanilla recipe type: BTW's campfire recipes are generated as minecraft:campfire_cooking. */
    public static Optional<CampfireCookingRecipe> findCampfire(Level level, ItemStack item) {
        return level.getRecipeManager().getRecipeFor(RecipeType.CAMPFIRE_COOKING, single(item), level);
    }

    /** Furnace recipes use the vanilla smelting type; cookingtime already carries BTW's 400 << shift rule. */
    public static Optional<SmeltingRecipe> findSmelting(Level level, ItemStack item) {
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, single(item), level);
    }

    private static Container single(ItemStack item) {
        SimpleContainer c = new SimpleContainer(1);
        c.setItem(0, item);
        return c;
    }

    /** Every recipe of every btcf type, for tools and tests. */
    public static int countAll(Level level) {
        int n = 0;
        for (RecipeType<? extends Recipe<?>> t : BtcfRecipeTypes.all().values()) {
            n += level.getRecipeManager().getAllRecipesFor(cast(t)).size();
        }
        return n;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static RecipeType<Recipe<Container>> cast(RecipeType<?> t) {
        return (RecipeType) t;
    }
}
