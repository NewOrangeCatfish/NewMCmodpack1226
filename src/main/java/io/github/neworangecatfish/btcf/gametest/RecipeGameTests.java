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

    /**
     * Hand-written recipes of these types (data/recipes_extra, not in the manifest): the saw and the axe chopping of the 7 woods BTW
     * 1.6.4 does not have (tools/gen_modern_woods.py): acacia, dark oak, mangrove, cherry, crimson, warped, bamboo.
     */
    private static int handWrittenExtras(String type) {
        return type.equals("btcf:saw") || type.equals("btcf:log_chopping") ? 7 : 0;
    }

    /** Every custom recipe of the manifest was loaded by its serializer: counts per type equal the manifest. */
    @GameTest(template = "empty")
    public static void everyCustomRecipeParses(GameTestHelper helper) {
        RecipeManager rm = helper.getLevel().getServer().getRecipeManager();
        int total = 0;
        for (Map.Entry<String, JsonElement> e : manifest().getAsJsonObject("systems").entrySet()) {
            JsonObject s = e.getValue().getAsJsonObject();
            String type = s.get("type").getAsString();
            if (!type.startsWith("btcf:") || type.equals("btcf:custom_crafting")) {
                continue;
            }
            RecipeType<?> rt = BtcfRecipeTypes.all().get(new ResourceLocation(type));
            helper.assertTrue(rt != null, "no recipe type registered for " + type);
            long loaded = ((java.util.List<Recipe<?>>) (java.util.List) rm.getAllRecipesFor((RecipeType) rt)).stream()
                    .filter(r -> !RealModTestSupport.packOwned(r.getId())).count();
            int expected = s.get("generated").getAsInt() + handWrittenExtras(type);
            helper.assertTrue(loaded == expected, type + ": loaded " + loaded + " of " + expected + " recipes");
            total += expected;
        }
        helper.assertTrue(total == 564, "expected 564 custom recipes, got " + total);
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
        java.util.Set<ResourceLocation> off = RealModTestSupport.disabledByPacks(helper.getLevel().getServer());
        List<String> notLoaded = new ArrayList<>();
        for (Map.Entry<String, JsonElement> e : manifest().getAsJsonObject("systems").entrySet()) {
            JsonObject s = e.getValue().getAsJsonObject();
            String stype = s.get("type").getAsString();
            if (stype.startsWith("btcf:") && !stype.equals("btcf:custom_crafting")) {
                continue;
            }
            JsonObject needs = s.getAsJsonObject("needs");
            for (JsonElement idEl : s.getAsJsonArray("ids")) {
                String id = idEl.getAsString();
                JsonObject n = needs.getAsJsonObject(id);
                if (off.contains(new ResourceLocation(id))) {
                    helper.assertTrue(rm.byKey(new ResourceLocation(id)).isEmpty(), id + " is switched off by a tech tree pack but loaded");
                    loaded++; // counted as checked
                    continue;
                }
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
                    if (notLoaded.size() < 8) {
                        notLoaded.add(id + " needs " + n);
                    }
                }
            }
        }
        helper.assertTrue(loaded + skipped > 820, "checked " + (loaded + skipped));
        helper.assertTrue(skipped == 0, "vanilla-typed recipes not loaded: " + skipped + " of " + (loaded + skipped) + ", e.g. " + notLoaded);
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
                if (RealModTestSupport.packOwned(r.getId())) {
                    continue;
                }
                RecipeSerializer ser = r.getSerializer();
                FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
                ser.toNetwork(buf, r);
                Recipe<?> back = (Recipe<?>) ser.fromNetwork(r.getId(), buf);
                helper.assertTrue(back.getId().equals(r.getId()) && back.getClass() == r.getClass(), "round trip " + r.getId());
                n++;
            }
        }
        helper.assertTrue(n == 564, "round-tripped " + n);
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
        var all = BtcfRecipes.ordered(helper.getLevel(), BtcfRecipeTypes.HOPPER_FILTERING).stream()
                .filter(r -> !RealModTestSupport.packOwned(r.getId())).toList();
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


    // ---- grid recipes with code: knitting, baiting, wool colours (synthetic JSON over vanilla items)

    private static net.minecraft.world.inventory.TransientCraftingContainer grid(ItemStack... stacks) {
        var g = new net.minecraft.world.inventory.TransientCraftingContainer(new net.minecraft.world.inventory.AbstractContainerMenu(null, 0) {
            @Override
            public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player p, int i) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(net.minecraft.world.entity.player.Player p) {
                return true;
            }
        }, 3, 3);
        for (int i = 0; i < stacks.length; i++) {
            g.setItem(i, stacks[i]);
        }
        return g;
    }

    // 1.20 has its own iron nugget (from an ingot) next to BTW's (from iron ore chunks): both must work
    @GameTest(template = "empty", batch = "btcf_iron_nuggets")
    public static void bothIronNuggetsMakeAChisel(GameTestHelper helper) {
        var level = helper.getLevel();
        var bt = BuiltInRegistries.ITEM.get(new ResourceLocation(BtcfInfo.MOD_ID, "iron_nugget"));
        for (var nugget : new net.minecraft.world.item.Item[]{Items.IRON_NUGGET, bt}) {
            var g = grid(new ItemStack(nugget), new ItemStack(nugget), ItemStack.EMPTY, new ItemStack(nugget), new ItemStack(nugget));
            var out = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, g, level)
                    .map(r -> r.assemble(g, level.registryAccess())).orElse(ItemStack.EMPTY);
            helper.assertTrue(BuiltInRegistries.ITEM.getKey(out.getItem()).getPath().equals("iron_chisel"),
                    "four " + nugget + " gave " + out);
        }
        helper.assertTrue(new ItemStack(bt).is(TagKey.create(Registries.ITEM, new ResourceLocation("forge", "nuggets/iron"))),
                "BTW's iron nugget is in forge:nuggets/iron, so Create and Tinkers recipes take it");
        helper.succeed();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Recipe<?> roundTrip(Recipe<?> r) {
        RecipeSerializer ser = r.getSerializer();
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        ser.toNetwork(buf, r);
        return (Recipe<?>) ser.fromNetwork(r.getId(), buf);
    }

    private static int colorOf(ItemStack s) {
        return s.getTagElement("display").getInt("color");
    }

    @GameTest(template = "empty")
    public static void knittingMakesAColouredKnittingItem(GameTestHelper helper) {
        JsonObject json = JsonParser.parseString("""
                {"type":"btcf:knitting","needles":{"item":"minecraft:shears"},
                 "wool":{"any":["minecraft:red_wool","minecraft:blue_wool","minecraft:white_wool"]},
                 "result":{"item":"minecraft:leather_helmet"},"damage":20}""").getAsJsonObject();
        var r = BtcfRecipeSerializers.KNITTING.fromJson(new ResourceLocation(BtcfInfo.MOD_ID, "test/knitting"), json);
        var level = helper.getLevel();
        ItemStack needles = new ItemStack(Items.SHEARS);
        var ok = grid(needles, new ItemStack(Items.RED_WOOL), new ItemStack(Items.BLUE_WOOL));
        helper.assertTrue(r.matches(ok, level), "needles + 2 wool must match");
        ItemStack out = r.assemble(ok, level.registryAccess());
        helper.assertTrue(out.is(Items.LEATHER_HELMET) && out.getDamageValue() == 20, "result " + out);
        // red + blue average to the purple blend point: the closest wool colour is purple
        helper.assertTrue(colorOf(out) == io.github.neworangecatfish.btcf.recipe.logic.WoolColors.RGB[5], "colour " + colorOf(out));
        helper.assertTrue(!r.matches(grid(needles, new ItemStack(Items.RED_WOOL)), level), "one wool is not enough");
        helper.assertTrue(!r.matches(grid(needles, new ItemStack(Items.RED_WOOL), new ItemStack(Items.RED_WOOL),
                new ItemStack(Items.BLUE_WOOL)), level), "three wool is too many");
        helper.assertTrue(!r.matches(grid(needles, new ItemStack(Items.RED_WOOL), new ItemStack(Items.BLUE_WOOL),
                new ItemStack(Items.STICK)), level), "an extra item blocks it");
        helper.assertTrue(!r.matches(grid(new ItemStack(Items.RED_WOOL), new ItemStack(Items.BLUE_WOOL)), level), "needles are required");
        helper.assertTrue(roundTrip(r) instanceof io.github.neworangecatfish.btcf.recipe.KnittingRecipe, "network round trip");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void baitingKeepsTheRodsDamage(GameTestHelper helper) {
        JsonObject json = JsonParser.parseString("""
                {"type":"btcf:fishing_rod_baiting","rod":{"item":"minecraft:fishing_rod"},
                 "bait":{"any":["minecraft:rotten_flesh","minecraft:spider_eye"]},
                 "result":{"item":"minecraft:carrot_on_a_stick"}}""").getAsJsonObject();
        var r = BtcfRecipeSerializers.FISHING_ROD_BAITING.fromJson(new ResourceLocation(BtcfInfo.MOD_ID, "test/baiting"), json);
        var level = helper.getLevel();
        ItemStack rod = new ItemStack(Items.FISHING_ROD);
        rod.setDamageValue(10);
        var ok = grid(rod, new ItemStack(Items.SPIDER_EYE));
        helper.assertTrue(r.matches(ok, level), "rod + bait must match");
        ItemStack out = r.assemble(ok, level.registryAccess());
        helper.assertTrue(out.is(Items.CARROT_ON_A_STICK) && out.getCount() == 1 && out.getDamageValue() == 10, "result " + out);
        helper.assertTrue(!r.matches(grid(rod, new ItemStack(Items.SPIDER_EYE), new ItemStack(Items.ROTTEN_FLESH)), level), "one bait only");
        helper.assertTrue(!r.matches(grid(rod, new ItemStack(Items.SPIDER_EYE), new ItemStack(Items.STICK)), level), "nothing else");
        helper.assertTrue(!r.matches(grid(rod), level), "no bait");
        helper.assertTrue(!r.matches(grid(rod, rod.copy(), new ItemStack(Items.SPIDER_EYE)), level), "two rods");
        helper.assertTrue(roundTrip(r) instanceof io.github.neworangecatfish.btcf.recipe.FishingRodBaitingRecipe, "network round trip");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void woolShapedRecipesTakeTheGridColour(GameTestHelper helper) {
        var level = helper.getLevel();
        String key = """
                "key":{"#":[{"item":"minecraft:red_wool"},{"item":"minecraft:blue_wool"}]}""";
        JsonObject armor = JsonParser.parseString("""
                {"type":"btcf:wool_shaped","colour_mode":"armor","category":"misc","pattern":["##"],""" + key + """
                 ,"result":{"item":"minecraft:leather_helmet"}}""").getAsJsonObject();
        var a = BtcfRecipeSerializers.WOOL_SHAPED.fromJson(new ResourceLocation(BtcfInfo.MOD_ID, "test/wool_armor"), armor);
        var g = grid(new ItemStack(Items.RED_WOOL), new ItemStack(Items.BLUE_WOOL));
        helper.assertTrue(a.matches(g, level), "shape matches");
        ItemStack helmet = a.assemble(g, level.registryAccess());
        int expected = io.github.neworangecatfish.btcf.recipe.logic.WoolColors.average(new int[]{1, 4});
        helper.assertTrue(helmet.is(Items.LEATHER_HELMET) && colorOf(helmet) == expected, "armor colour " + colorOf(helmet));
        helper.assertTrue(!a.matches(grid(new ItemStack(Items.RED_WOOL), new ItemStack(Items.STICK)), level), "shape needs wool");

        JsonObject block = JsonParser.parseString("""
                {"type":"btcf:wool_shaped","colour_mode":"block","category":"misc","pattern":["##"],""" + key + """
                 ,"result":{"item":"minecraft:white_wool"}}""").getAsJsonObject();
        var b = BtcfRecipeSerializers.WOOL_SHAPED.fromJson(new ResourceLocation(BtcfInfo.MOD_ID, "test/wool_block"), block);
        helper.assertTrue(b.assemble(g, level.registryAccess()).is(Items.PURPLE_WOOL), "red + blue gives purple wool");
        var two = grid(new ItemStack(Items.RED_WOOL), new ItemStack(Items.RED_WOOL));
        helper.assertTrue(b.assemble(two, level.registryAccess()).is(Items.RED_WOOL), "red + red gives red wool");
        helper.assertTrue(roundTrip(b) instanceof io.github.neworangecatfish.btcf.recipe.WoolShapedRecipe, "network round trip");
        helper.succeed();
    }

    /** The generated item tags are in the registry and mix vanilla members with optional btcf ones. */
    @GameTest(template = "empty")
    public static void generatedTagsLoad(GameTestHelper helper) {
        var bait = BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, new ResourceLocation(BtcfInfo.MOD_ID, "fishing_bait")));
        helper.assertTrue(bait.isPresent(), "tag btcf:fishing_bait missing");
        helper.assertTrue(bait.get().stream().anyMatch(h -> h.value() == Items.SPIDER_EYE)
                && bait.get().stream().anyMatch(h -> h.value() == Items.ROTTEN_FLESH), "vanilla members of the bait tag");
        int n = 0;
        for (JsonElement id : manifest().getAsJsonObject("tags").getAsJsonArray("ids")) {
            helper.assertTrue(BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, new ResourceLocation(id.getAsString()))).isPresent(),
                    "tag missing: " + id);
            n++;
        }
        helper.assertTrue(n == 276, "checked " + n + " tags");
        helper.succeed();
    }
}
