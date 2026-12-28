package btcfshots;

import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * JEI and crafting table checks for the screenshot driver (needs JEI in the client's mods folder). Commands:
 * jeiwait | jei <item> [uses] [category] (logs every recipe JEI lists for the item and opens its page, or that category's) |
 * jeione <recipe> <output> (the page with that one crafting recipe) |
 * craftcheck <item> (lays out each crafting recipe JEI shows in the open crafting table, as JEI draws it, and takes the result) |
 * craftsweep (the same for every crafting recipe JEI lists; logs only differences) |
 * grid <9 ids, "-" for empty> (fills the open crafting table and logs the result) | offers (the nearest villager's trades)
 */
@JeiPlugin
public class JeiShots implements IModPlugin {
    private static IJeiRuntime runtime;

    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation("btcf", "shots");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime r) {
        runtime = r;
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }

    static boolean run(Minecraft mc, String command, String arg) {
        switch (command) {
            case "jeiwait" -> {
                return runtime != null;
            }
            case "jei" -> {
                String[] a = arg.split(" ");
                boolean uses = a.length > 1 && a[1].equals("uses");
                String only = a.length > (uses ? 2 : 1) ? a[uses ? 2 : 1] : null;
                List<IFocus<?>> focus = focus(stack(a[0]), uses ? RecipeIngredientRole.INPUT : RecipeIngredientRole.OUTPUT);
                List<IRecipeCategory<?>> cats = runtime.getRecipeManager().createRecipeCategoryLookup().limitFocus(focus).get().toList();
                System.out.println("JEI " + (uses ? "uses " : "recipes ") + a[0] + ": " + cats.size() + " categories");
                for (IRecipeCategory<?> c : cats) {
                    list(c, focus);
                }
                if (only != null) {
                    var types = cats.stream().filter(c -> c.getRecipeType().getUid().toString().endsWith(only))
                            .<mezz.jei.api.recipe.RecipeType<?>>map(IRecipeCategory::getRecipeType).toList();
                    if (!types.isEmpty()) {
                        show(focus, cats.stream().filter(c -> c.getRecipeType().equals(types.get(0))).findFirst().orElseThrow());
                    }
                } else if (!cats.isEmpty()) {
                    runtime.getRecipesGui().show(focus);
                }
            }
            case "jeione" -> { // jeione <recipe id> <output item>: opens the page with that one crafting recipe
                String[] a = arg.split(" ");
                var category = runtime.getRecipeManager().getRecipeCategory(RecipeTypes.CRAFTING);
                var one = runtime.getRecipeManager().createRecipeLookup(RecipeTypes.CRAFTING).get()
                        .filter(r -> r.getId().equals(new ResourceLocation(a[0]))).toList();
                System.out.println("JEI one " + a[0] + ": " + one.size());
                runtime.getRecipesGui().showRecipes(category, one, focus(stack(a[1]), RecipeIngredientRole.OUTPUT));
            }
            case "craftcheck" -> craftCheck(mc, arg);
            case "craftsweep" -> {
                return craftSweep(mc);
            }
            case "grid" -> {
                String[] ids = arg.split(" ");
                List<ItemStack> grid = new ArrayList<>();
                for (String id : ids) {
                    grid.add(id.equals("-") ? ItemStack.EMPTY : stack(id));
                }
                System.out.println("GRID " + arg + " -> " + onServer(mc, p -> {
                    CraftingMenu m = (CraftingMenu) p.containerMenu;
                    for (int i = 0; i < 9; i++) {
                        m.getSlot(i + 1).set(i < grid.size() ? grid.get(i).copy() : ItemStack.EMPTY);
                    }
                    return name(m.getSlot(0).getItem());
                }));
            }
            case "offers" -> System.out.println(onServer(mc, p -> {
                var box = p.getBoundingBox().inflate(12);
                StringBuilder out = new StringBuilder();
                for (var v : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, box)) {
                    out.append("OFFERS ").append(v.getVillagerData().getProfession()).append(" level ").append(v.getVillagerData().getLevel());
                    for (MerchantOffer o : v.getOffers()) {
                        out.append("\nOFFER ").append(name(o.getBaseCostA())).append(" + ").append(name(o.getCostB()))
                                .append(" -> ").append(name(o.getResult()));
                    }
                }
                return out.toString();
            }));
            default -> {
                return true;
            }
        }
        return true;
    }

    private static ItemStack stack(String id) {
        String[] a = id.split("\\*");
        var item = BuiltInRegistries.ITEM.getOptional(new ResourceLocation(a[0]))
                .orElseThrow(() -> new IllegalArgumentException("no item " + a[0]));
        return new ItemStack(item, a.length > 1 ? Integer.parseInt(a[1]) : 1);
    }

    private static List<IFocus<?>> focus(ItemStack s, RecipeIngredientRole role) {
        return List.of(runtime.getJeiHelpers().getFocusFactory().createFocus(role, VanillaTypes.ITEM_STACK, s));
    }

    private static String name(ItemStack s) {
        return s.isEmpty() ? "nothing" : BuiltInRegistries.ITEM.getKey(s.getItem()) + (s.getCount() > 1 ? " x" + s.getCount() : "");
    }

    private static <T> void show(List<IFocus<?>> focus, IRecipeCategory<T> c) {
        var recipes = runtime.getRecipeManager().createRecipeLookup(c.getRecipeType()).limitFocus(focus).get().toList();
        runtime.getRecipesGui().showRecipes(c, recipes, focus);
    }

    /** What JEI draws for a recipe: every item each input slot and output slot cycles through. */
    private static <T> List<List<List<ItemStack>>> layout(IRecipeCategory<T> c, T recipe, List<IFocus<?>> focus) {
        IFocusGroup group = runtime.getJeiHelpers().getFocusFactory().createFocusGroup(focus);
        var drawable = runtime.getRecipeManager().createRecipeLayoutDrawable(c, recipe, group);
        List<List<List<ItemStack>>> out = new ArrayList<>();
        for (RecipeIngredientRole role : new RecipeIngredientRole[] {RecipeIngredientRole.INPUT, RecipeIngredientRole.OUTPUT}) {
            List<List<ItemStack>> side = new ArrayList<>();
            if (drawable.isPresent()) {
                for (IRecipeSlotView slot : drawable.get().getRecipeSlotsView().getSlotViews(role)) {
                    side.add(slot.getItemStacks().toList());
                }
            }
            out.add(side);
        }
        return out;
    }

    /** The picture at step {@code k}: JEI moves every slot on together. */
    private static List<ItemStack> at(List<List<ItemStack>> slots, int k) {
        return slots.stream().map(s -> s.isEmpty() ? ItemStack.EMPTY : s.get(k % s.size())).toList();
    }

    private static <T> void list(IRecipeCategory<T> c, List<IFocus<?>> focus) {
        for (T r : runtime.getRecipeManager().createRecipeLookup(c.getRecipeType()).limitFocus(focus).get().toList()) {
            var l = layout(c, r, focus);
            System.out.println("JEI  [" + c.getRecipeType().getUid() + "] " + c.getRegistryName(r) + " : "
                    + at(l.get(0), 0).stream().map(s -> s.isEmpty() ? "-" : name(s)).toList() + " => "
                    + at(l.get(1), 0).stream().filter(s -> !s.isEmpty()).map(JeiShots::name).toList());
        }
    }

    /**
     * Needs an open crafting table. Every picture of the recipe (JEI cycles slots with several items) is laid out and the
     * result taken the way a click does. Returns "" if the table always gives what JEI shows, else the first difference.
     */
    private static String check(Minecraft mc, CraftingRecipe r, List<IFocus<?>> focus) {
        var l = layout(runtime.getRecipeManager().getRecipeCategory(RecipeTypes.CRAFTING), r, focus);
        if (l.get(0).isEmpty()) {
            return "JEI draws nothing";
        }
        int steps = Math.min(64, l.get(0).stream().mapToInt(List::size).max().orElse(1));
        return onServer(mc, p -> {
            if (!(p.containerMenu instanceof CraftingMenu m)) {
                return "NO TABLE OPEN";
            }
            for (int k = 0; k < steps; k++) {
                List<ItemStack> grid = at(l.get(0), k);
                ItemStack want = l.get(1).isEmpty() ? ItemStack.EMPTY : at(l.get(1), k).get(0);
                for (int i = 0; i < 9; i++) {
                    m.getSlot(i + 1).set(i < grid.size() ? grid.get(i).copy() : ItemStack.EMPTY);
                }
                m.setCarried(ItemStack.EMPTY);
                m.clicked(0, 0, ClickType.PICKUP, p);
                ItemStack got = m.getCarried();
                m.setCarried(ItemStack.EMPTY);
                for (int i = 0; i < 9; i++) {
                    m.getSlot(i + 1).set(ItemStack.EMPTY);
                }
                p.getInventory().clearContent();
                if (got.getItem() != want.getItem() || got.getCount() != want.getCount()) {
                    return "picture " + (k + 1) + " of " + steps + " " + grid.stream().map(s -> s.isEmpty() ? "-" : name(s)).toList()
                            + " JEI says " + name(want) + ", table gives " + name(got);
                }
            }
            return "";
        });
    }

    private static void craftCheck(Minecraft mc, String id) {
        List<IFocus<?>> focus = focus(stack(id), RecipeIngredientRole.OUTPUT);
        var recipes = runtime.getRecipeManager().createRecipeLookup(RecipeTypes.CRAFTING).limitFocus(focus).get().toList();
        System.out.println("CRAFT " + id + ": " + recipes.size() + " crafting recipes in JEI");
        for (var r : recipes) {
            String bad = check(mc, r, focus);
            System.out.println("CRAFT  " + (bad.isEmpty() ? "OK " : "BAD ") + r.getId() + " " + bad);
        }
    }

    private static List<CraftingRecipe> sweep;
    private static int swept;
    private static int sweptBad;

    /** Every crafting recipe JEI lists, a few per tick. */
    private static boolean craftSweep(Minecraft mc) {
        if (sweep == null) {
            sweep = runtime.getRecipeManager().createRecipeLookup(RecipeTypes.CRAFTING).get().toList();
            swept = 0;
            sweptBad = 0;
        }
        for (int n = 0; n < 20 && swept < sweep.size(); n++, swept++) {
            CraftingRecipe r = sweep.get(swept);
            String bad = check(mc, r, List.of());
            if (!bad.isEmpty()) {
                sweptBad++;
                System.out.println("SWEEP BAD " + r.getId() + " " + r.getClass().getSimpleName() + " " + bad);
            }
        }
        if (swept < sweep.size()) {
            return false;
        }
        System.out.println("SWEEP done: " + sweep.size() + " crafting recipes, " + sweptBad + " differ");
        sweep = null;
        return true;
    }

    private interface OnServer {
        String apply(ServerPlayer player);
    }

    private static String onServer(Minecraft mc, OnServer f) {
        var server = mc.getSingleplayerServer();
        return server.submit(() -> f.apply(server.getPlayerList().getPlayers().get(0))).join();
    }
}
