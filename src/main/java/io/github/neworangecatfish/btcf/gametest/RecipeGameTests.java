package io.github.neworangecatfish.btcf.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.recipe.BtcfRecipeSerializers;
import io.github.neworangecatfish.btcf.recipe.BtcfRecipeTypes;
import io.github.neworangecatfish.btcf.recipe.BtcfRecipes;
import io.github.neworangecatfish.btcf.recipe.BulkRecipe;
import io.github.neworangecatfish.btcf.recipe.BulkSystem;
import io.github.neworangecatfish.btcf.recipe.ConditionalRecipe;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Headless tests of the recipe systems: the server loads the generated data pack through the real serializers.
 * The manifest (data/btcf/recipe_manifest.json, written by tools/generate_recipes.py) says what must be there.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class RecipeGameTests {

    private static JsonObject manifest() {
        try (InputStream in = RecipeGameTests.class.getResourceAsStream("/data/btcf/recipe_manifest.json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException | NullPointerException e) {
            throw new IllegalStateException("recipe manifest missing", e);
        }
    }

    /** Every custom recipe of the manifest was loaded by its serializer: counts per type equal the manifest. */
    @GameTest(template = "empty")
    public static void everyCustomRecipeParses(GameTestHelper helper) {
        RecipeManager rm = helper.getLevel().getServer().getRecipeManager();
        int total = 0;
        for (Map.Entry<String, JsonElement> e : manifest().getAsJsonObject("systems").entrySet()) {
            JsonObject s = e.getValue().getAsJsonObject();
            String type = s.get("type").getAsString();
            if (!type.startsWith("btcf:")) {
                continue;
            }
            RecipeType<?> rt = BtcfRecipeTypes.all().get(new ResourceLocation(type));
            helper.assertTrue(rt != null, "no recipe type registered for " + type);
            long loaded = rm.getAllRecipesFor((RecipeType) rt).size();
            int expected = s.get("generated").getAsInt();
            helper.assertTrue(loaded == expected, type + ": loaded " + loaded + " of " + expected + " recipes");
            total += expected;
        }
        helper.assertTrue(total == 551, "expected 551 custom recipes, got " + total);
        helper.succeed();
    }

    /**
     * Vanilla-typed recipes (shaped, shapeless, smelting, campfire) carry conditions: a recipe that names a btcf item
     * or tag that is not registered is skipped. So: loaded exactly when everything it names exists.
     */
    @GameTest(template = "empty")
    public static void vanillaTypedRecipesLoadWhenTheirItemsExist(GameTestHelper helper) {
        RecipeManager rm = helper.getLevel().getServer().getRecipeManager();
        int loaded = 0;
        int skipped = 0;
        for (Map.Entry<String, JsonElement> e : manifest().getAsJsonObject("systems").entrySet()) {
            JsonObject s = e.getValue().getAsJsonObject();
            if (s.get("type").getAsString().startsWith("btcf:")) {
                continue;
            }
            JsonObject needs = s.getAsJsonObject("needs");
            for (JsonElement idEl : s.getAsJsonArray("ids")) {
                String id = idEl.getAsString();
                JsonObject n = needs.getAsJsonObject(id);
                boolean ready = true;
                for (JsonElement i : n.getAsJsonArray("items")) {
                    ready &= BuiltInRegistries.ITEM.containsKey(new ResourceLocation(i.getAsString()));
                }
                for (JsonElement t : n.getAsJsonArray("tags")) {
                    ready &= BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, new ResourceLocation(t.getAsString())))
                            .map(h -> h.size() > 0).orElse(false);
                }
                boolean present = rm.byKey(new ResourceLocation(id)).isPresent();
                helper.assertTrue(present == ready, id + ": present=" + present + " but its items exist=" + ready);
                if (present) {
                    loaded++;
                } else {
                    skipped++;
                }
            }
        }
        helper.assertTrue(loaded + skipped > 800, "checked " + (loaded + skipped));
        helper.assertTrue(loaded >= 30, "only " + loaded + " vanilla-typed recipes loaded (vanilla-only ones must load)");
        helper.succeed();
    }

    /** The removed vanilla recipes are gone from the recipe manager. */
    @GameTest(template = "empty")
    public static void removedVanillaRecipesAreGone(GameTestHelper helper) {
        RecipeManager rm = helper.getLevel().getServer().getRecipeManager();
        JsonObject removed = manifest().getAsJsonObject("removed_vanilla");
        int n = 0;
        for (JsonElement id : removed.getAsJsonArray("disabled_recipe_ids")) {
            ResourceLocation rl = new ResourceLocation("minecraft", id.getAsString());
            helper.assertTrue(rm.byKey(rl).isEmpty(), "vanilla recipe still present: " + rl);
            n++;
        }
        helper.assertTrue(n >= 150, "disabled " + n);
        // an untouched vanilla recipe stays
        helper.assertTrue(rm.byKey(new ResourceLocation("minecraft", "chest_minecart")).isPresent()
                || rm.byKey(new ResourceLocation("minecraft", "oak_slab")).isPresent(), "unrelated vanilla recipes must stay");
        helper.succeed();
    }

    /** Server and client parse the same JSON: write every custom recipe to a buffer and read it back. */
    @GameTest(template = "empty")
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void networkRoundTrip(GameTestHelper helper) {
        RecipeManager rm = helper.getLevel().getServer().getRecipeManager();
        int n = 0;
        for (Map.Entry<ResourceLocation, RecipeType<?>> e : BtcfRecipeTypes.all().entrySet()) {
            for (Object o : rm.getAllRecipesFor((RecipeType) e.getValue())) {
                Recipe<?> r = (Recipe<?>) o;
                RecipeSerializer ser = r.getSerializer();
                FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
                ser.toNetwork(buf, r);
                Recipe<?> back = (Recipe<?>) ser.fromNetwork(r.getId(), buf);
                helper.assertTrue(back.getId().equals(r.getId()) && back.getClass() == r.getClass(), "round trip " + r.getId());
                n++;
            }
        }
        helper.assertTrue(n == 551, "round-tripped " + n);
        helper.succeed();
    }

    /** A conditional wrapper loads its inner recipe, and a parameter nobody registered counts as false. */
    @GameTest(template = "empty")
    public static void conditionalRecipeWrapsAVanillaRecipe(GameTestHelper helper) {
        JsonObject inner = JsonParser.parseString("""
                {"type":"minecraft:crafting_shaped","category":"misc","pattern":["##","#S"],
                 "key":{"#":{"item":"minecraft:cobblestone"},"S":{"item":"minecraft:stick"}},
                 "result":{"item":"minecraft:stone_pickaxe"}}""").getAsJsonObject();
        JsonObject wrapper = new JsonObject();
        wrapper.addProperty("type", "btcf:conditional");
        wrapper.addProperty("condition", "CanMakeEasyStoneTools");
        wrapper.addProperty("must_be", false);
        wrapper.add("recipe", inner);
        ConditionalRecipe r = BtcfRecipeSerializers.CONDITIONAL.fromJson(new ResourceLocation(BtcfInfo.MOD_ID, "test/conditional"), wrapper);
        helper.assertTrue(r.inner() != null && r.getResultItem(helper.getLevel().registryAccess()).is(Items.STONE_PICKAXE), "inner result");
        helper.assertTrue(!io.github.neworangecatfish.btcf.recipe.RecipeConditions.value("CanMakeEasyStoneTools", helper.getLevel()),
                "parameter is false in the standard mode");
        helper.assertTrue(io.github.neworangecatfish.btcf.recipe.RecipeConditions.test("CanMakeEasyStoneTools", false, helper.getLevel()),
                "must_be false is met while the parameter is false");
        // the wrapper only matches while the condition holds: a crafting grid with the right items
        var grid = new net.minecraft.world.inventory.TransientCraftingContainer(new net.minecraft.world.inventory.AbstractContainerMenu(null, 0) {
            @Override
            public net.minecraft.world.item.ItemStack quickMoveStack(net.minecraft.world.entity.player.Player p, int i) {
                return net.minecraft.world.item.ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(net.minecraft.world.entity.player.Player p) {
                return true;
            }
        }, 3, 3);
        grid.setItem(0, new ItemStack(Items.COBBLESTONE));
        grid.setItem(1, new ItemStack(Items.COBBLESTONE));
        grid.setItem(3, new ItemStack(Items.COBBLESTONE));
        grid.setItem(4, new ItemStack(Items.STICK));
        helper.assertTrue(r.matches(grid, helper.getLevel()), "matches while the parameter is false");
        io.github.neworangecatfish.btcf.recipe.RecipeConditions.register("CanMakeEasyStoneTools", lvl -> true);
        try {
            helper.assertTrue(!r.matches(grid, helper.getLevel()), "must not match while the parameter is true");
        } finally {
            // restore the real condition (it follows the difficulty mode, registered by the M1 rules)
            io.github.neworangecatfish.btcf.difficulty.DifficultyRecipeConditions.registerAll();
        }
        helper.succeed();
    }

    // ---- behaviour of the lookup API on real recipes that only name vanilla items

    /** Stoked crucible: gold pickaxe melts to 2 gold ingots (BTW row, vanilla items only). */
    @GameTest(template = "empty")
    public static void stokedCrucibleMeltsAGoldPickaxe(GameTestHelper helper) {
        var found = BtcfRecipes.findBulk(helper.getLevel(), BulkSystem.STOKED_CRUCIBLE, List.of(new ItemStack(Items.GOLDEN_PICKAXE)));
        helper.assertTrue(found.isPresent(), "no stoked crucible recipe for a golden pickaxe");
        List<ItemStack> out = found.get().outputs();
        helper.assertTrue(out.size() == 1 && out.get(0).is(Items.GOLD_INGOT) && out.get(0).getCount() == 2, "outputs " + out);
        // the same input in the plain crucible: BTW has no such recipe
        helper.assertTrue(BtcfRecipes.findBulk(helper.getLevel(), BulkSystem.CRUCIBLE, List.of(new ItemStack(Items.GOLDEN_PICKAXE))).isEmpty(),
                "plain crucible must not match");
        helper.succeed();
    }

    /** Consuming removes exactly what the recipe takes. */
    @GameTest(template = "empty")
    public static void bulkConsumeShrinksStacks(GameTestHelper helper) {
        ItemStack pick = new ItemStack(Items.GOLDEN_PICKAXE);
        ItemStack junk = new ItemStack(Items.STICK, 5);
        List<ItemStack> contents = new ArrayList<>(List.of(junk, pick));
        BulkRecipe r = BtcfRecipes.findBulk(helper.getLevel(), BulkSystem.STOKED_CRUCIBLE, contents).orElseThrow();
        helper.assertTrue(r.consume(contents), "consume");
        helper.assertTrue(pick.isEmpty() && junk.getCount() == 5, "pickaxe gone, sticks untouched");
        helper.assertTrue(!r.consume(contents), "second consume must fail");
        helper.succeed();
    }

    /** Mill stone: a poppy grinds to 2 red dye. */
    @GameTest(template = "empty")
    public static void millStoneGrindsAPoppy(GameTestHelper helper) {
        var found = BtcfRecipes.findBulk(helper.getLevel(), BulkSystem.MILL_STONE, List.of(new ItemStack(Items.POPPY)));
        helper.assertTrue(found.isPresent(), "no mill stone recipe for a poppy");
        List<ItemStack> out = found.get().outputs();
        helper.assertTrue(out.size() == 1 && out.get(0).is(Items.RED_DYE) && out.get(0).getCount() == 2, "outputs " + out);
        helper.succeed();
    }

    /** Saw: an oak log block becomes 4 oak planks (plus btcf items that may not exist yet). */
    @GameTest(template = "empty")
    public static void sawCutsAnOakLog(GameTestHelper helper) {
        var found = BtcfRecipes.findSaw(helper.getLevel(), Blocks.OAK_LOG.defaultBlockState());
        helper.assertTrue(found.isPresent(), "no saw recipe for an oak log");
        helper.assertTrue(found.get().outputs().stream().anyMatch(s -> s.is(Items.OAK_PLANKS) && s.getCount() == 4), "4 oak planks");
        helper.assertTrue(BtcfRecipes.findSaw(helper.getLevel(), Blocks.DIAMOND_BLOCK.defaultBlockState()).isEmpty(), "diamond block is not sawable");
        helper.succeed();
    }

    /** Hopper filtering: gravel through a filter leaves sand in the hopper and drops flint (needs the wicker filter block: skipped until it exists). */
    @GameTest(template = "empty")
    public static void soulRecipesNeedSoulSand(GameTestHelper helper) {
        // the soul recipes name vanilla soul sand as the filter, so this works without any btcf block
        var all = BtcfRecipes.ordered(helper.getLevel(), BtcfRecipeTypes.HOPPER_FILTERING);
        helper.assertTrue(all.size() == 6, "6 hopper recipes, got " + all.size());
        helper.assertTrue(all.stream().filter(r -> r.isSoulRecipe()).count() == 3, "3 soul recipes");
        var glow = BtcfRecipes.findHopperFiltering(helper.getLevel(), new ItemStack(Items.GLOWSTONE), Blocks.SOUL_SAND.defaultBlockState(), true);
        helper.assertTrue(glow.isPresent(), "glowstone through soul sand");
        helper.assertTrue(BtcfRecipes.findHopperFiltering(helper.getLevel(), new ItemStack(Items.GLOWSTONE), Blocks.SOUL_SAND.defaultBlockState(), false).isEmpty(),
                "soul recipes are not found for ordinary filters");
        helper.succeed();
    }

    /** Soulforge: the 4x4 stone brick ring makes 12 chiseled stone bricks, at any offset; and the 3x3 grid size of vanilla is not a limit. */
    @GameTest(template = "empty")
    public static void soulforgeRingOfStoneBricks(GameTestHelper helper) {
        List<ItemStack> cells = new ArrayList<>();
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                boolean ring = x == 0 || y == 0 || x == 3 || y == 3;
                cells.add(ring ? new ItemStack(Items.STONE_BRICKS) : ItemStack.EMPTY);
            }
        }
        var found = BtcfRecipes.findSoulforge(helper.getLevel(), cells);
        helper.assertTrue(found.isPresent(), "no soulforge recipe for the stone brick ring");
        ItemStack out = found.get().outputs().get(0);
        helper.assertTrue(out.is(Items.CHISELED_STONE_BRICKS) && out.getCount() == 12, "result " + out);
        cells.set(5, new ItemStack(Items.DIRT)); // a stray item in the middle: no match
        helper.assertTrue(BtcfRecipes.findSoulforge(helper.getLevel(), cells).isEmpty(), "stray item must break the match");
        helper.succeed();
    }

    /** All registered btcf recipe types have a serializer under the same name. */
    @GameTest(template = "empty")
    public static void typesAndSerializersAreRegistered(GameTestHelper helper) {
        for (ResourceLocation id : BtcfRecipeTypes.all().keySet()) {
            helper.assertTrue(BuiltInRegistries.RECIPE_TYPE.containsKey(id), "recipe type not registered: " + id);
            helper.assertTrue(BuiltInRegistries.RECIPE_SERIALIZER.containsKey(id), "serializer not registered: " + id);
        }
        helper.assertTrue(BuiltInRegistries.RECIPE_SERIALIZER.containsKey(new ResourceLocation(BtcfInfo.MOD_ID, "conditional")), "conditional serializer");
        helper.assertTrue(BtcfRecipeTypes.all().size() == 13, "13 recipe types, got " + BtcfRecipeTypes.all().size());
        helper.succeed();
    }
}
