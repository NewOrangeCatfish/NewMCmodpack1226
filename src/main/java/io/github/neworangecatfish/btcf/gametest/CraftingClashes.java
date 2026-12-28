package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyModes;
import io.github.neworangecatfish.btcf.difficulty.DifficultyRecipeConditions;
import io.github.neworangecatfish.btcf.nightmare.NightmareRecipeSwap;
import io.github.neworangecatfish.btcf.recipe.BtcfRecipeTypes;
import io.github.neworangecatfish.btcf.recipe.ConditionalRecipe;
import io.github.neworangecatfish.btcf.recipe.FishingRodBaitingRecipe;
import io.github.neworangecatfish.btcf.recipe.ItemRef;
import io.github.neworangecatfish.btcf.recipe.KnittingRecipe;
import io.github.neworangecatfish.btcf.recipe.RecipeConditions;
import io.github.neworangecatfish.btcf.recipe.SoulforgeRecipe;
import io.github.neworangecatfish.btcf.recipe.WoolShapedRecipe;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.crafting.IShapedRecipe;

/**
 * Looks for grids that two recipes accept with different results, so that one of the two items cannot be made. The game
 * takes whichever recipe it happens to hold first and never says there was another.
 *
 * <p>Every loaded recipe is laid out in its own shape with each item its ingredients accept (all combinations, or a few
 * hundred samples of a big one), and every other recipe is asked whether it takes the same grid. Crafting table and
 * inventory recipes, then the Soulforge's 4x4 grid. It is run with Nightmare Mode off and on and for each set of
 * difficulty values that conditional recipes can see, with whatever mods are loaded.</p>
 */
final class CraftingClashes {
    private static final int MAX_FULL = 600;
    private static final int MIXED = 80;
    /** Vanilla's own pair: one gunpowder and paper make a flight 1 rocket by both, with and without the tag saying so. */
    private static final Set<String> VANILLAS_OWN = Set.of("minecraft:firework_rocket", "minecraft:firework_rocket_simple");

    /** One side of a clash: {@code loser} cannot be told apart from {@code other} on {@code grid}. */
    record Clash(String recipe, String other, String result, String otherResult, String grid) {}

    /** What one run found. Keys are recipe ids; a blocked recipe has no grid of its own at all. */
    static final class Report {
        final Map<String, Clash> blocked = new TreeMap<>();
        final Map<String, Clash> shared = new TreeMap<>();
        final Map<String, Set<String>> modes = new TreeMap<>();
        int recipes;
        int grids;

        void add(Map<String, Clash> into, String key, Clash c, String mode) {
            into.putIfAbsent(key, c);
            modes.computeIfAbsent(key, k -> new TreeSet<>()).add(mode);
        }

        List<String> lines() {
            List<String> out = new ArrayList<>();
            blocked.forEach((k, c) -> out.add("BLOCKED " + describe(k, c)));
            shared.forEach((k, c) -> {
                if (!blocked.containsKey(c.recipe()) && !blocked.containsKey(c.other())) {
                    out.add("SHARED " + describe(k, c));
                }
            });
            return out;
        }

        private String describe(String key, Clash c) {
            return c.recipe() + " (" + c.result() + ") vs " + c.other() + " (" + c.otherResult() + ") grid " + c.grid() + " in " + modes.get(key);
        }
    }

    private CraftingClashes() {}

    static Report check(ServerLevel level) {
        Report report = new Report();
        List<DifficultyMode> difficulties = distinctDifficulties();
        try {
            for (boolean nightmare : new boolean[] {false, true}) {
                List<Recipe<?>> recipes = NightmareRecipeSwap.visibleRecipes(nightmare);
                for (DifficultyMode mode : difficulties) {
                    for (String name : mode.booleanParamNames()) {
                        boolean value = mode.getBool(name);
                        RecipeConditions.register(name, l -> value);
                    }
                    String label = (nightmare ? "nightmare/" : "normal/") + mode.id();
                    crafting(level, recipes, label, report);
                    soulforge(recipes, label, report);
                }
            }
        } finally {
            DifficultyRecipeConditions.registerAll();
        }
        return report;
    }

    private static List<DifficultyMode> distinctDifficulties() {
        Map<String, DifficultyMode> out = new LinkedHashMap<>();
        for (DifficultyMode m : DifficultyModes.get().all()) {
            StringBuilder key = new StringBuilder();
            for (String name : new TreeSet<>(m.booleanParamNames())) {
                if (name.startsWith("CanMake") || name.startsWith("CanCraft")) {
                    key.append(name).append('=').append(m.getBool(name)).append(' ');
                }
            }
            out.putIfAbsent(key.toString(), m);
        }
        return new ArrayList<>(out.values());
    }

    // ---------- crafting table

    /** A recipe with its shape: {@code cells} row by row, an empty list for an empty cell. */
    private static final class Entry {
        final CraftingRecipe recipe;
        int width;
        List<List<ItemStack>> cells;
        /** Non-empty cells, or -1 when the recipe may take grids of any kind. */
        int count = -1;
        final Set<Item> accepted = new HashSet<>();
        int matched;
        int clean;
        Clash first;

        Entry(CraftingRecipe recipe) {
            this.recipe = recipe;
        }

        String id() {
            return recipe.getId().toString();
        }
    }

    private static void crafting(ServerLevel level, List<Recipe<?>> all, String mode, Report report) {
        RegistryAccess access = level.registryAccess();
        List<Entry> entries = new ArrayList<>();
        for (Recipe<?> r : all) {
            if (r.getType() != RecipeType.CRAFTING || !(r instanceof CraftingRecipe crafting)) {
                continue;
            }
            if (r instanceof ConditionalRecipe c && !c.active(level)) {
                continue;
            }
            entries.add(layout(crafting));
        }
        Map<Item, List<Entry>> byItem = new HashMap<>();
        List<Entry> anything = new ArrayList<>();
        for (Entry e : entries) {
            if (e.count < 0) {
                anything.add(e);
            } else {
                e.accepted.forEach(i -> byItem.computeIfAbsent(i, k -> new ArrayList<>()).add(e));
            }
        }
        report.recipes = Math.max(report.recipes, entries.size());
        TransientCraftingContainer grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(Player player, int slot) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return false;
            }
        }, 3, 3);
        Random random = new Random(1218);
        for (Entry e : entries) {
            if (e.cells == null) {
                continue;
            }
            for (List<ItemStack> filled : grids(e.cells, random)) {
                for (int i = 0; i < 9; i++) {
                    grid.setItem(i, ItemStack.EMPTY);
                }
                List<Item> items = new ArrayList<>();
                for (int i = 0; i < filled.size(); i++) {
                    ItemStack s = filled.get(i);
                    if (!s.isEmpty()) {
                        grid.setItem(i / e.width * 3 + i % e.width, s.copy());
                        items.add(s.getItem());
                    }
                }
                if (!e.recipe.matches(grid, level)) {
                    continue;
                }
                report.grids++;
                e.matched++;
                ItemStack mine = e.recipe.assemble(grid, access);
                List<Entry> candidates = null;
                for (Item i : items) {
                    List<Entry> l = byItem.getOrDefault(i, List.of());
                    if (candidates == null || l.size() < candidates.size()) {
                        candidates = l;
                    }
                }
                boolean clean = true;
                for (List<Entry> list : List.of(candidates == null ? List.<Entry>of() : candidates, anything)) {
                    for (Entry other : list) {
                        if (other == e || other.count >= 0 && other.count != items.size() || !other.recipe.matches(grid, level)) {
                            continue;
                        }
                        ItemStack theirs = other.recipe.assemble(grid, access);
                        if (ItemStack.isSameItemSameTags(mine, theirs) || VANILLAS_OWN.equals(Set.of(e.id(), other.id()))) {
                            continue;
                        }
                        clean = false;
                        Clash c = new Clash(e.id(), other.id(), name(mine), name(theirs), describe(filled, e.width));
                        if (e.first == null) {
                            e.first = c;
                        }
                        String a = e.id();
                        String b = other.id();
                        report.add(report.shared, a.compareTo(b) < 0 ? a + " | " + b : b + " | " + a, c, mode);
                    }
                }
                if (clean) {
                    e.clean++;
                }
            }
        }
        for (Entry e : entries) {
            if (e.matched > 0 && e.clean == 0) {
                report.add(report.blocked, e.id(), e.first, mode);
            }
        }
    }

    private static Entry layout(CraftingRecipe recipe) {
        Entry e = new Entry(recipe);
        CraftingRecipe inner = recipe instanceof ConditionalRecipe c ? c.inner() : recipe instanceof WoolShapedRecipe w ? w.inner() : recipe;
        List<List<ItemStack>> cells = new ArrayList<>();
        boolean strict = !inner.isSpecial();
        if (recipe instanceof KnittingRecipe k) {
            cells.add(options(k.needles()));
            cells.add(options(k.wool()));
            cells.add(options(k.wool()));
            e.width = 3;
            strict = true;
        } else if (recipe instanceof FishingRodBaitingRecipe f) {
            cells.add(options(f.rod()));
            cells.add(options(f.bait()));
            e.width = 3;
            strict = true;
        } else if (inner instanceof IShapedRecipe<?> shaped) {
            e.width = shaped.getRecipeWidth();
            if (e.width > 3 || shaped.getRecipeHeight() > 3) {
                return e;
            }
            for (Ingredient i : inner.getIngredients()) {
                cells.add(i.isEmpty() ? null : options(i));
            }
        } else {
            for (Ingredient i : inner.getIngredients()) {
                if (!i.isEmpty()) {
                    cells.add(options(i));
                }
            }
            e.width = 3;
            if (cells.isEmpty() || cells.size() > 9) {
                return e;
            }
        }
        int count = 0;
        for (List<ItemStack> options : cells) {
            if (options == null) {
                continue;
            }
            // A cell that wants an item nobody has (an empty tag) makes the recipe unmakeable; that is not a clash.
            if (options.isEmpty()) {
                return e;
            }
            count++;
            options.forEach(o -> e.accepted.add(o.getItem()));
        }
        cells.replaceAll(o -> o == null ? List.of() : o);
        e.cells = cells;
        if (strict) {
            e.count = count;
        }
        return e;
    }

    // ---------- Soulforge

    private static void soulforge(List<Recipe<?>> all, String mode, Report report) {
        List<SoulforgeRecipe> recipes = new ArrayList<>();
        for (Recipe<?> r : all) {
            if (r.getType() == BtcfRecipeTypes.SOULFORGE && r instanceof SoulforgeRecipe s) {
                recipes.add(s);
            }
        }
        Random random = new Random(1218);
        for (SoulforgeRecipe r : recipes) {
            List<List<ItemStack>> cells = new ArrayList<>();
            int width = SoulforgeRecipe.SIZE;
            if (r.isShaped()) {
                width = r.pattern().stream().mapToInt(String::length).max().orElse(0);
                for (String row : r.pattern()) {
                    for (int x = 0; x < width; x++) {
                        char c = x < row.length() ? row.charAt(x) : ' ';
                        cells.add(c == ' ' ? List.of() : options(r.key().get(c)));
                    }
                }
            } else {
                r.ingredients().forEach(i -> cells.add(options(i)));
            }
            int matched = 0;
            int clean = 0;
            Clash first = null;
            for (List<ItemStack> filled : grids(cells, random)) {
                List<ItemStack> grid = new ArrayList<>();
                for (int i = 0; i < 16; i++) {
                    grid.add(ItemStack.EMPTY);
                }
                for (int i = 0; i < filled.size(); i++) {
                    grid.set(i / width * 4 + i % width, filled.get(i));
                }
                if (!r.matches(grid)) {
                    continue;
                }
                matched++;
                report.grids++;
                ItemStack mine = r.outputs().isEmpty() ? ItemStack.EMPTY : r.outputs().get(0);
                boolean alone = true;
                for (SoulforgeRecipe other : recipes) {
                    if (other == r || !other.matches(grid)) {
                        continue;
                    }
                    ItemStack theirs = other.outputs().isEmpty() ? ItemStack.EMPTY : other.outputs().get(0);
                    if (ItemStack.isSameItemSameTags(mine, theirs)) {
                        continue;
                    }
                    alone = false;
                    Clash c = new Clash(r.getId().toString(), other.getId().toString(), name(mine), name(theirs), describe(filled, width));
                    first = first == null ? c : first;
                    String a = c.recipe();
                    String b = c.other();
                    report.add(report.shared, a.compareTo(b) < 0 ? a + " | " + b : b + " | " + a, c, mode);
                }
                if (alone) {
                    clean++;
                }
            }
            if (matched > 0 && clean == 0) {
                report.add(report.blocked, r.getId().toString(), first, mode);
            }
        }
    }

    // ---------- shared

    private static List<ItemStack> options(Ingredient ingredient) {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack s : ingredient.getItems()) {
            // An empty tag shows itself as a barrier.
            if (!s.isEmpty() && !s.is(Items.BARRIER)) {
                out.add(s.copyWithCount(1));
            }
        }
        return out;
    }

    private static List<ItemStack> options(ItemRef ref) {
        List<ItemStack> out = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack s = new ItemStack(item);
            if (!s.isEmpty() && ref.accepts(s)) {
                out.add(s);
            }
        }
        return out;
    }

    /**
     * Ways to fill a shape. Cells that accept the same items are first filled alike (every combination, or samples), then
     * mixed at random, so a recipe that only differs on mixed wood or colours still finds a grid of its own.
     */
    private static List<List<ItemStack>> grids(List<List<ItemStack>> cells, Random random) {
        Map<String, List<Integer>> groups = new LinkedHashMap<>();
        for (int i = 0; i < cells.size(); i++) {
            if (!cells.get(i).isEmpty()) {
                StringBuilder key = new StringBuilder();
                cells.get(i).forEach(s -> key.append(BuiltInRegistries.ITEM.getId(s.getItem())).append(s.getTag()).append(','));
                groups.computeIfAbsent(key.toString(), k -> new ArrayList<>()).add(i);
            }
        }
        List<List<Integer>> members = new ArrayList<>(groups.values());
        List<List<ItemStack>> out = new ArrayList<>();
        long combinations = 1;
        for (List<Integer> g : members) {
            combinations = Math.min(Long.MAX_VALUE / 100_000, combinations * cells.get(g.get(0)).size());
        }
        boolean full = combinations <= MAX_FULL;
        int[] pick = new int[members.size()];
        for (int n = 0; n < (full ? combinations : MAX_FULL); n++) {
            long rest = n;
            for (int g = 0; g < members.size(); g++) {
                int size = cells.get(members.get(g).get(0)).size();
                pick[g] = full ? (int) (rest % size) : random.nextInt(size);
                rest /= size;
            }
            List<ItemStack> filled = empty(cells.size());
            for (int g = 0; g < members.size(); g++) {
                for (int cell : members.get(g)) {
                    filled.set(cell, cells.get(cell).get(pick[g]));
                }
            }
            out.add(filled);
        }
        boolean mixable = members.stream().anyMatch(g -> g.size() > 1 && cells.get(g.get(0)).size() > 1);
        for (int n = 0; mixable && n < MIXED; n++) {
            List<ItemStack> filled = empty(cells.size());
            for (int i = 0; i < cells.size(); i++) {
                if (!cells.get(i).isEmpty()) {
                    filled.set(i, cells.get(i).get(random.nextInt(cells.get(i).size())));
                }
            }
            out.add(filled);
        }
        return out;
    }

    private static List<ItemStack> empty(int size) {
        List<ItemStack> out = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            out.add(ItemStack.EMPTY);
        }
        return out;
    }

    private static String name(ItemStack s) {
        return s.isEmpty() ? "nothing" : BuiltInRegistries.ITEM.getKey(s.getItem()) + (s.getCount() > 1 ? " x" + s.getCount() : "");
    }

    private static String describe(List<ItemStack> filled, int width) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < filled.size(); i++) {
            out.append(i == 0 ? "[" : i % width == 0 ? " / " : ", ").append(filled.get(i).isEmpty() ? "-" : name(filled.get(i)));
        }
        return out.append(']').toString();
    }
}
