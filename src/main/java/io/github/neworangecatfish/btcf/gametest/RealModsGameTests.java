package io.github.neworangecatfish.btcf.gametest;

import com.google.gson.JsonElement;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareRecipeRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareRecipeSwap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

/**
 * Checks of the tech tree against the real mods (tools/run_gametests.sh with REAL_MODS, docs/threads/real-mods.md): every
 * pack recipe loads and can actually be made, the gates hold in the live recipe list, and nothing else makes a gated item.
 * Without any of the mods these tests have nothing to check and pass; the script's REAL_MODS check of the
 * {@code REALMODS RAN WITH} lines is what proves a mod run really tested the mod.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class RealModsGameTests {
    private static final Logger LOG = com.mojang.logging.LogUtils.getLogger();
    private static final String BATCH = "realmods";
    static final List<String> MODS = List.of("tconstruct", "create", "mekanism", "iceandfire");

    private static List<String> loadedMods() {
        return MODS.stream().filter(m -> ModList.get().isLoaded(m)).toList();
    }

    private static List<Recipe<?>> allRecipes(MinecraftServer server) {
        return new ArrayList<>(server.getRecipeManager().getRecipes());
    }

    private static ItemStack result(MinecraftServer server, Recipe<?> r) {
        try {
            return r.getResultItem(server.registryAccess());
        } catch (RuntimeException e) {
            return ItemStack.EMPTY; // some mods' special recipes have no fixed result
        }
    }

    /** An ingredient that was written but matches no real item: an unknown or empty tag. */
    private static boolean matchesNothing(Ingredient ing) {
        if (ing == Ingredient.EMPTY) {
            return false;
        }
        ItemStack[] items = ing.getItems();
        return items.length == 0
                || items[0].is(Items.BARRIER) && items[0].getHoverName().getString().startsWith("Empty Tag");
    }

    private static void finish(GameTestHelper h, List<String> problems) {
        if (problems.isEmpty()) {
            h.succeed();
            return;
        }
        problems.forEach(p -> LOG.error("REALMODS PROBLEM: {}", p));
        h.fail(problems.size() + " problems: " + String.join("; ", problems.subList(0, Math.min(6, problems.size()))));
    }

    /** Every recipe file of the selected tech tree packs: switched off ones are gone, the rest are loaded and craftable. */
    @GameTest(template = "empty", batch = BATCH)
    public static void packRecipesLoadAndCanBeMade(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        if (loadedMods().isEmpty()) {
            h.succeed();
            return;
        }
        List<String> problems = new ArrayList<>();
        Set<ResourceLocation> off = RealModTestSupport.disabledByPacks(server);
        int checked = 0;
        for (var e : RealModTestSupport.packRecipes(server).entrySet()) {
            ResourceLocation id = e.getKey();
            java.util.Optional<? extends Recipe<?>> recipe = server.getRecipeManager().byKey(id);
            if (NightmareRecipeRules.nightmareOnly(id.getNamespace(), id.getPath())) {
                // hidden while Nightmare Mode is off, as it is here: look in everything the datapacks loaded
                recipe = NightmareRecipeSwap.fullRecipes().stream().filter(r -> r.getId().equals(id)).findFirst();
            }
            if (off.contains(id)) {
                if (recipe.isPresent()) {
                    problems.add(id + " is switched off but still loaded");
                }
                checked++;
                continue;
            }
            boolean modsHere = true;
            boolean otherConditions = false;
            for (JsonElement c : e.getValue()) {
                var cond = c.getAsJsonObject();
                if (cond.get("type").getAsString().equals("forge:mod_loaded")) {
                    modsHere &= ModList.get().isLoaded(cond.get("modid").getAsString());
                } else {
                    otherConditions = true;
                }
            }
            if (!modsHere) {
                continue;
            }
            if (recipe.isEmpty()) {
                if (!otherConditions) {
                    problems.add(id + " did not load");
                }
                continue;
            }
            checked++;
            for (Ingredient ing : recipe.get().getIngredients()) {
                if (matchesNothing(ing)) {
                    problems.add(id + " has an ingredient no item matches: " + ing.toJson());
                }
            }
            // crafting and cooking recipes must make something; the mods' machine recipes may answer differently
            if (recipe.get().getType() == net.minecraft.world.item.crafting.RecipeType.CRAFTING
                    && !recipe.get().isSpecial() && result(server, recipe.get()).isEmpty()) {
                problems.add(id + " makes nothing");
            }
        }
        LOG.info("REALMODS MEASURED: {} tech tree recipes checked with {}", checked, loadedMods());
        finish(h, problems);
    }

    /** No btcf recipe lost an ingredient because a mod changed a tag or an item. */
    @GameTest(template = "empty", batch = BATCH)
    public static void btcfRecipesStayCraftable(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        List<String> problems = new ArrayList<>();
        for (Recipe<?> r : allRecipes(server)) {
            if (!r.getId().getNamespace().startsWith(BtcfInfo.MOD_ID)) {
                continue;
            }
            for (Ingredient ing : r.getIngredients()) {
                if (matchesNothing(ing)) {
                    problems.add(r.getId() + " has an ingredient no item matches: " + ing.toJson());
                }
            }
        }
        finish(h, problems);
    }

    /**
     * A vanilla or Ice and Fire item whose own recipe the pack switches off must not come out of any other recipe (a gate
     * with a side door is no gate). Vanilla tools go only with Tinkers, Ice and Fire tools only with Ice and Fire.
     */
    @GameTest(template = "empty", batch = BATCH)
    public static void gatedItemsHaveNoOtherRecipe(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        if (loadedMods().isEmpty()) {
            h.succeed();
            return;
        }
        Map<net.minecraft.world.item.Item, ResourceLocation> gated = new HashMap<>();
        for (ResourceLocation id : RealModTestSupport.disabledByPacks(server)) {
            if (id.getNamespace().equals("minecraft") || id.getNamespace().equals("iceandfire")) {
                var item = ForgeRegistries.ITEMS.getValue(id);
                if (item != null && item != Items.AIR && ForgeRegistries.ITEMS.containsKey(id)) {
                    gated.put(item, id);
                }
            }
        }
        List<String> problems = new ArrayList<>();
        for (Recipe<?> r : allRecipes(server)) {
            ItemStack out = result(server, r);
            if (!out.isEmpty() && gated.containsKey(out.getItem())) {
                problems.add(r.getId() + " makes the gated item " + gated.get(out.getItem()));
            }
        }
        LOG.info("REALMODS MEASURED: {} gated items checked for side doors", gated.size());
        finish(h, problems);
    }

    private static Set<String> ingredientItems(Recipe<?> r) {
        Set<String> out = new LinkedHashSet<>();
        for (Ingredient ing : r.getIngredients()) {
            for (ItemStack s : ing.getItems()) {
                out.add(String.valueOf(ForgeRegistries.ITEMS.getKey(s.getItem())));
            }
        }
        return out;
    }

    /** Every recipe that makes {@code item} needs {@code key}. */
    private static void needs(MinecraftServer server, String item, String key, List<String> problems) {
        var target = ForgeRegistries.ITEMS.getValue(new ResourceLocation(item));
        if (target == null || target == Items.AIR) {
            problems.add(item + " is not registered");
            return;
        }
        int recipes = 0;
        for (Recipe<?> r : allRecipes(server)) {
            if (result(server, r).is(target) && !r.getId().getPath().endsWith("_from_conversion")) {
                recipes++;
                if (!ingredientItems(r).contains(key)) {
                    problems.add(r.getId() + " makes " + item + " without " + key);
                }
            }
        }
        if (recipes == 0) {
            problems.add("nothing makes " + item);
        }
    }

    /** The gates of each mod, read from the live recipe list. Also writes the marker the script looks for. */
    @GameTest(template = "empty", batch = BATCH)
    public static void modGatesHoldInTheLiveRecipeList(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        List<String> problems = new ArrayList<>();
        if (ModList.get().isLoaded("mekanism")) {
            // Mekanism opens with the energy core blueprint
            needs(server, "mekanism:metallurgic_infuser", "btcf:energy_core_blueprint", problems);
        }
        if (ModList.get().isLoaded("create")) {
            // both gearboxes take hemp rope; Create's own swaps between the two (from_conversion) stay, they start from a gearbox
            needs(server, "create:gearbox", "btcf:rope", problems);
            needs(server, "create:vertical_gearbox", "btcf:rope", problems);
            needs(server, "btcf:kinetic_dynamo", "btcf:energy_core_blueprint", problemsIf(ModList.get().isLoaded("mekanism"), problems));
            for (String off : List.of("btcf:crafting/shaped/0137_axle", "btcf:crafting/shaped/0173_saw")) {
                if (server.getRecipeManager().byKey(new ResourceLocation(off)).isPresent()) {
                    problems.add(off + " is still craftable with Create");
                }
            }
            var saw = server.getAdvancements().getAdvancement(new ResourceLocation(BtcfInfo.MOD_ID, "iron_age/craft_saw"));
            if (saw == null || !saw.getCriteria().get("unlock").getTrigger().serializeToJson(
                    net.minecraft.advancements.critereon.SerializationContext.INSTANCE).toString().contains("create:mechanical_saw")) {
                problems.add("the saw advancement does not watch create:mechanical_saw");
            }
        }
        if (ModList.get().isLoaded("tconstruct")) {
            for (String off : List.of("iron_pickaxe", "stone_axe", "wooden_shovel", "diamond_sword")) {
                if (server.getRecipeManager().byKey(new ResourceLocation(off)).isPresent()) {
                    problems.add("vanilla " + off + " is craftable next to Tinkers");
                }
            }
            if (ForgeRegistries.ITEMS.containsKey(new ResourceLocation("tconstruct", "foundry_controller"))) {
                var foundry = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tconstruct", "foundry_controller"));
                allRecipes(server).stream().filter(r -> result(server, r).is(foundry))
                        .forEach(r -> problems.add("the foundry controller is craftable: " + r.getId()));
            }
        }
        for (String mod : loadedMods()) {
            LOG.info("REALMODS RAN WITH {}", mod);
        }
        finish(h, problems);
    }

    /**
     * The Create saw stands in for the BTW saw: one recipe for a wooden input, never Create's generated extras (six planks
     * from a stripped log, a door from one plank), which the saw would cycle through.
     */
    @GameTest(template = "empty", batch = "btcf_create_saw")
    public static void createSawCutsWoodTheBtwWay(GameTestHelper h) {
        List<String> problems = new ArrayList<>();
        if (ModList.get().isLoaded("create")) {
            MinecraftServer server = h.getLevel().getServer();
            var cutting = net.minecraft.core.registries.BuiltInRegistries.RECIPE_TYPE.get(new ResourceLocation("create", "cutting"));
            var cuts = allRecipes(server).stream().filter(r -> r.getType() == cutting).toList();
            var expected = new java.util.LinkedHashMap<String, String>();
            for (String wood : List.of("oak", "acacia", "dark_oak", "mangrove", "cherry")) {
                expected.put("minecraft:" + wood + "_log", "minecraft:" + wood + "_planks");
            }
            expected.put("minecraft:crimson_stem", "minecraft:crimson_planks");
            expected.put("minecraft:warped_stem", "minecraft:warped_planks");
            expected.put("minecraft:bamboo_block", "minecraft:bamboo_planks");
            expected.put("btcf:blood_wood_log", "btcf:blood_wood_planks");
            expected.put("minecraft:oak_planks", "btcf:oak_siding");
            expected.put("minecraft:stripped_oak_log", "");
            expected.put("minecraft:acacia_planks", "");
            expected.put("minecraft:bamboo_planks", "");
            for (var e : expected.entrySet()) {
                var in = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(e.getKey())));
                var outs = cuts.stream().filter(r -> !r.getIngredients().isEmpty() && r.getIngredients().get(0).test(in))
                        .map(r -> ForgeRegistries.ITEMS.getKey(result(server, r).getItem()).toString()).toList();
                var want = e.getValue().isEmpty() ? List.<String>of() : List.of(e.getValue());
                if (in.isEmpty() || !outs.equals(want)) {
                    problems.add(e.getKey() + " on the saw gives " + outs + ", not " + want);
                }
            }
        }
        finish(h, problems);
    }

    private static List<String> problemsIf(boolean check, List<String> problems) {
        return check ? problems : new ArrayList<>();
    }
}
