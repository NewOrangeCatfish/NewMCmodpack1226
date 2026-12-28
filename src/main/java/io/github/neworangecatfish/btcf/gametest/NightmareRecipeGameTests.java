package io.github.neworangecatfish.btcf.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.NightmareRecipeSwap;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Nightmare-only recipes exist only while Nightmare Mode is on (data recipes load before the server config, so
 * {@link NightmareRecipeSwap} cuts the manager). Own batch: each test switches the server's recipes and puts them back in the same tick.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NightmareRecipeGameTests {
    private static final String BATCH = "nightmareRecipes";
    private static final ResourceLocation BLOOD_INGOT = new ResourceLocation(BtcfInfo.MOD_ID, "nightmare_blood_ingot");
    private static final ResourceLocation NM_FLINT = new ResourceLocation(BtcfInfo.MOD_ID, "nightmare_flint_and_steel");
    private static final ResourceLocation BTW_FLINT = new ResourceLocation(BtcfInfo.MOD_ID, "crafting/shapeless/0282_flint_and_steel");

    private static MinecraftServer server(GameTestHelper h) {
        return h.getLevel().getServer();
    }

    private static void mode(GameTestHelper h, boolean on) {
        NightmareState.forceEnabled(on);
        NightmareRecipeSwap.sync(server(h));
    }

    private static void restore(GameTestHelper h) {
        NightmareState.forceEnabled(null);
        NightmareRecipeSwap.sync(server(h));
    }

    private static TransientCraftingContainer grid(ItemStack... stacks) {
        var g = new TransientCraftingContainer(new AbstractContainerMenu(null, 0) {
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

    private static ItemStack stack(String id) {
        return new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new ResourceLocation(id)));
    }

    /** A 3x3 grid from three rows of characters: N iron nugget, F flint, B brick, V vine, W white wool, S soil planter, D soul sand planter, P water potion, space empty. */
    private static TransientCraftingContainer pattern(String... rows) {
        ItemStack[] in = new ItemStack[9];
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                char c = y < rows.length && x < rows[y].length() ? rows[y].charAt(x) : ' ';
                in[y * 3 + x] = switch (c) {
                    case 'N' -> stack("btcf:iron_nugget");
                    case 'F' -> new ItemStack(Items.FLINT);
                    case 'B' -> new ItemStack(Items.BRICK);
                    case 'V' -> new ItemStack(Items.VINE);
                    case 'W' -> new ItemStack(Items.WHITE_WOOL);
                    case 'S' -> stack("btcf:planter_with_soil");
                    case 'D' -> stack("btcf:planter_soul_sand");
                    case 'P' -> net.minecraft.world.item.alchemy.PotionUtils.setPotion(new ItemStack(Items.POTION), net.minecraft.world.item.alchemy.Potions.WATER);
                    default -> ItemStack.EMPTY;
                };
            }
        }
        return grid(in);
    }

    private static ItemStack crafted(GameTestHelper h, RecipeManager m, String... rows) {
        var g = pattern(rows);
        return m.getRecipeFor(RecipeType.CRAFTING, g, h.getLevel()).map(r -> r.assemble(g, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    /** BTW: one nugget and one flint, shapeless. */
    private static boolean btwFlintAndSteel(GameTestHelper h, RecipeManager m) {
        return crafted(h, m, "NF").is(Items.FLINT_AND_STEEL);
    }

    /** Nightmare: three nuggets and two flint in its shape. */
    private static boolean nightmareFlintAndSteel(GameTestHelper h, RecipeManager m) {
        return crafted(h, m, "NN ", "N  ", " FF").is(Items.FLINT_AND_STEEL);
    }

    private static Set<ResourceLocation> ids(List<Recipe<?>> recipes) {
        return recipes.stream().map(Recipe::getId).collect(Collectors.toSet());
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theMixinHandedOverTheFullRecipeList(GameTestHelper h) {
        h.assertTrue(NightmareRecipeSwap.loadedCount() > 800, "the RecipeManager mixin captured the loaded recipes, got " + NightmareRecipeSwap.loadedCount());
        Set<ResourceLocation> full = ids(NightmareRecipeSwap.fullRecipes());
        h.assertTrue(full.contains(BLOOD_INGOT) && full.contains(NM_FLINT) && full.contains(BTW_FLINT), "the full list holds both versions");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void nightmareOffKeepsPlainBtwRecipes(GameTestHelper h) {
        try {
            mode(h, false);
            RecipeManager m = server(h).getRecipeManager();
            h.assertTrue(m.byKey(BLOOD_INGOT).isEmpty(), "blood ingot recipe hidden with Nightmare off");
            h.assertTrue(m.byKey(NM_FLINT).isEmpty(), "Nightmare flint and steel hidden with Nightmare off");
            h.assertTrue(m.byKey(BTW_FLINT).isPresent(), "BTW flint and steel recipe stays with Nightmare off");
            h.assertTrue(btwFlintAndSteel(h, m), "1 flint + 1 iron nugget makes flint and steel (BTW)");
            h.assertTrue(!nightmareFlintAndSteel(h, m), "the Nightmare shape does nothing with Nightmare off");
            long hidden = NightmareRecipeSwap.fullRecipes().stream().filter(r -> r.getId().getPath().startsWith("nightmare_")).count();
            h.assertTrue(hidden >= 31, "at least 31 Nightmare-only recipes exist in the full list, got " + hidden);
            h.assertTrue(m.getRecipes().stream().noneMatch(r -> r.getId().getNamespace().equals(BtcfInfo.MOD_ID) && r.getId().getPath().startsWith("nightmare_")), "no Nightmare-only recipe left");
        } finally {
            restore(h);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void nightmareOnShowsNightmareRecipes(GameTestHelper h) {
        try {
            mode(h, true);
            RecipeManager m = server(h).getRecipeManager();
            h.assertTrue(m.byKey(BLOOD_INGOT).isPresent(), "blood ingot recipe exists with Nightmare on");
            h.assertTrue(m.byKey(NM_FLINT).isPresent(), "Nightmare flint and steel exists with Nightmare on");
            h.assertTrue(m.byKey(BTW_FLINT).isEmpty(), "BTW flint and steel recipe replaced with Nightmare on");
            h.assertTrue(nightmareFlintAndSteel(h, m), "3 iron nuggets + 2 flint in the Nightmare shape make flint and steel");
            h.assertTrue(!btwFlintAndSteel(h, m), "1 flint + 1 iron nugget no longer works with Nightmare on");
        } finally {
            restore(h);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void switchingBackAndForthLosesNothing(GameTestHelper h) {
        try {
            mode(h, false);
            int off = server(h).getRecipeManager().getRecipes().size();
            mode(h, true);
            int on = server(h).getRecipeManager().getRecipes().size();
            mode(h, false);
            int off2 = server(h).getRecipeManager().getRecipes().size();
            h.assertTrue(off == off2, "same recipe count after on and off again: " + off + " vs " + off2);
            h.assertTrue(on > off - 5 && on != off, "Nightmare adds more recipes than it hides: off " + off + ", on " + on);
            long replaced = NightmareRecipeSwap.fullRecipes().stream().map(Recipe::getId)
                    .filter(id -> !id.getPath().startsWith("nightmare_")
                            && !io.github.neworangecatfish.btcf.core.nightmare.NightmareRecipeRules.visible(id.getNamespace(), id.getPath(), true))
                    .count();
            h.assertTrue(off + NightmareRecipeSwap.fullRecipes().stream().filter(r -> r.getId().getPath().startsWith("nightmare_")).count()
                    - replaced == on,
                    "on = off + Nightmare-only recipes - the replaced recipes (off " + off + ", on " + on + ")");
        } finally {
            restore(h);
        }
        h.succeed();
    }

    /** What a joined client receives: encode the packet, decode it, load it into a fresh manager like ClientPacketListener does. */
    @GameTest(template = "empty", batch = BATCH)
    public static void aJoinedClientAndJeiSeeTheSameRecipesAsTheServer(GameTestHelper h) {
        try {
            for (boolean on : new boolean[] {false, true}) {
                mode(h, on);
                var send = new ClientboundUpdateRecipesPacket(new java.util.ArrayList<>(server(h).getRecipeManager().getRecipes()));
                FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
                send.write(buf);
                var got = new ClientboundUpdateRecipesPacket(buf);
                RecipeManager client = new RecipeManager();
                client.replaceRecipes(got.getRecipes());
                h.assertTrue(client.byKey(BLOOD_INGOT).isPresent() == on, "client: blood ingot recipe present == " + on);
                h.assertTrue(client.byKey(NM_FLINT).isPresent() == on, "client: Nightmare flint recipe present == " + on);
                h.assertTrue(client.byKey(BTW_FLINT).isPresent() != on, "client: BTW flint recipe present == " + !on);
                h.assertTrue(nightmareFlintAndSteel(h, client) == on && btwFlintAndSteel(h, client) != on, "client crafts flint and steel with the right grid, Nightmare " + on);
                h.assertTrue(ids(new java.util.ArrayList<>(client.getRecipes())).equals(ids(new java.util.ArrayList<>(server(h).getRecipeManager().getRecipes()))), "client and server hold the same ids, Nightmare " + on);
            }
        } finally {
            restore(h);
        }
        h.succeed();
    }

    /** /reload: a fresh RecipeManager runs the real apply (with the mixin) over JSON, and ends up cut to the current mode. */
    @GameTest(template = "empty", batch = BATCH)
    public static void aReloadCutsTheNewRecipesToTheCurrentMode(GameTestHelper h) throws Exception {
        MinecraftServer server = server(h);
        RecipeManager realManager = server.getRecipeManager();
        List<Recipe<?>> realFull = NightmareRecipeSwap.fullRecipes();
        try {
            Map<ResourceLocation, JsonElement> json = new HashMap<>();
            json.put(new ResourceLocation(BtcfInfo.MOD_ID, "nightmare_test_only"), shapeless("minecraft:stick", "minecraft:cobblestone"));
            json.put(new ResourceLocation(BtcfInfo.MOD_ID, "plain_test"), shapeless("minecraft:stone", "minecraft:cobblestone"));
            json.put(BTW_FLINT, shapeless("minecraft:flint_and_steel", "minecraft:flint"));
            for (boolean on : new boolean[] {false, true}) {
                NightmareState.forceEnabled(on);
                RecipeManager fresh = new RecipeManager();
                var apply = ObfuscationReflectionHelper.findMethod(RecipeManager.class, "m_5787_", Map.class, net.minecraft.server.packs.resources.ResourceManager.class,
                        net.minecraft.util.profiling.ProfilerFiller.class);
                apply.invoke(fresh, json, null, net.minecraft.util.profiling.InactiveProfiler.INSTANCE);
                h.assertTrue(fresh.byKey(new ResourceLocation(BtcfInfo.MOD_ID, "plain_test")).isPresent(), "plain recipe survives a reload, Nightmare " + on);
                h.assertTrue(fresh.byKey(new ResourceLocation(BtcfInfo.MOD_ID, "nightmare_test_only")).isPresent() == on, "Nightmare-only recipe after reload present == " + on);
                h.assertTrue(fresh.byKey(BTW_FLINT).isPresent() != on, "replaced BTW recipe after reload present == " + !on);
                h.assertTrue(NightmareRecipeSwap.loadedCount() == 3, "full list of the reload is kept, got " + NightmareRecipeSwap.loadedCount());
            }
        } finally {
            NightmareRecipeSwap.adopt(realManager, realFull);
            restore(h);
        }
        h.succeed();
    }

    /** The recipes Nightmare Mode adds back: empty planters, potion to bottle, vine trap, carpet (only while it is on). */
    @GameTest(template = "empty", batch = BATCH)
    public static void nightmareAddsPlanterBottleVineTrapAndCarpetRecipes(GameTestHelper h) {
        try {
            for (boolean on : new boolean[] {false, true}) {
                mode(h, on);
                RecipeManager m = server(h).getRecipeManager();
                expect(h, on, crafted(h, m, "B B", "B B", "BBB"), "btcf:planter", 1, "planter from 7 bricks");
                expect(h, on, crafted(h, m, "S"), "btcf:planter", 1, "soil planter emptied");
                expect(h, on, crafted(h, m, "D"), "btcf:planter", 1, "soul sand planter emptied");
                expect(h, on, crafted(h, m, "P"), "minecraft:glass_bottle", 1, "potion poured out");
                expect(h, on, crafted(h, m, "VVV"), "btcf:vine_trap", 1, "vine trap from 3 vines");
                expect(h, on, crafted(h, m, "WW"), "minecraft:white_carpet", 3, "carpet from 2 wool");
                var melt = io.github.neworangecatfish.btcf.recipe.BtcfRecipes.findBulk(h.getLevel(), io.github.neworangecatfish.btcf.recipe.BulkSystem.STOKED_CRUCIBLE,
                        List.of(new ItemStack(Items.FLINT_AND_STEEL)));
                h.assertTrue(melt.isPresent() == on, "stoked crucible melts flint and steel == " + on);
            }
        } finally {
            restore(h);
        }
        h.succeed();
    }

    private static void expect(GameTestHelper h, boolean on, ItemStack got, String id, int count, String what) {
        if (on) {
            h.assertTrue(got.is(stack(id).getItem()) && got.getCount() == count, what + ": expected " + count + " " + id + ", got " + got);
        } else {
            h.assertTrue(got.isEmpty(), what + " must not exist with Nightmare off, got " + got);
        }
    }

    /** Nightmare crops: raw carrot and potato 1 point (BTW 3), cooked carrot and potatoes 3 (BTW 6). */
    @GameTest(template = "empty", batch = BATCH)
    public static void nightmareCropsFeedLess(GameTestHelper h) {
        String[] foods = {"minecraft:carrot", "btcf:carrot", "minecraft:potato", "btcf:cooked_carrot", "btcf:boiled_potato", "minecraft:baked_potato"};
        int[] btw = {3, 3, 3, 6, 6, 6};
        int[] nightmare = {1, 1, 1, 3, 3, 3};
        try {
            for (boolean on : new boolean[] {false, true}) {
                NightmareState.forceEnabled(on);
                for (int i = 0; i < foods.length; i++) {
                    var data = new io.github.neworangecatfish.btcf.player.BtcfPlayerData();
                    data.hunger.setFood(10);
                    var item = stack(foods[i]).getItem();
                    new io.github.neworangecatfish.btcf.player.BtcfFoodData(data).eat(item, new ItemStack(item));
                    int gained = data.hunger.food() - 10;
                    int want = on ? nightmare[i] : btw[i];
                    h.assertTrue(gained == want, foods[i] + " gives " + want + " points with Nightmare " + on + ", got " + gained);
                }
            }
        } finally {
            NightmareState.forceEnabled(null);
        }
        h.succeed();
    }

    /** A grid from item ids, row by row; an empty string is an empty slot. */
    private static ItemStack craft(GameTestHelper h, String... slots) {
        ItemStack[] in = new ItemStack[9];
        for (int i = 0; i < 9; i++) {
            in[i] = i < slots.length && !slots[i].isEmpty() ? stack(slots[i]) : ItemStack.EMPTY;
        }
        var g = grid(in);
        return h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, g, h.getLevel())
                .map(r -> r.assemble(g, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static void gives(GameTestHelper h, ItemStack got, String id, int count, String what) {
        if (id == null) {
            h.assertTrue(got.isEmpty(), what + ": expected nothing, got " + got);
        } else {
            h.assertTrue(got.is(stack(id).getItem()) && got.getCount() == count, what + ": expected " + count + " " + id + ", got " + got);
        }
    }

    private static ItemStack melted(GameTestHelper h, String id) {
        return io.github.neworangecatfish.btcf.recipe.BtcfRecipes.findBulk(h.getLevel(), io.github.neworangecatfish.btcf.recipe.BulkSystem.STOKED_CRUCIBLE,
                List.of(stack(id))).map(r -> r.outputs().get(0)).orElse(ItemStack.EMPTY);
    }

    /** The five changes that move tech mod gates (owner's yes, 2026-12-28). */
    @GameTest(template = "empty", batch = BATCH)
    public static void nightmareMovesTheGearObsidianAndNetherrackGates(GameTestHelper h) {
        String fine = "btcf:nm_refined_diamond_ingot";
        String plain = "btcf:diamond_ingot";
        String plate = "btcf:diamond_armor_plate";
        boolean tinkers = net.minecraftforge.fml.ModList.get().isLoaded("tconstruct");
        try {
            for (boolean on : new boolean[] {false, true}) {
                mode(h, on);
                String mode = " with Nightmare " + on;
                gives(h, craft(h, fine, fine, fine, fine, "", fine), on ? "minecraft:diamond_helmet" : null, 1, "helmet from refined diamonds" + mode);
                gives(h, craft(h, plain, plain, plain, plain, plate, plain), on ? null : "minecraft:diamond_helmet", 1, "BTW helmet" + mode);
                gives(h, craft(h, fine, "", fine, fine, "", fine), on ? "minecraft:diamond_boots" : null, 1, "boots from refined diamonds" + mode);
                gives(h, craft(h, fine, "", "", fine, "", "", "minecraft:stick"), on && !tinkers ? "minecraft:diamond_sword" : null, 1,
                        "sword from refined diamonds" + mode);
                ItemStack helmet = melted(h, "minecraft:diamond_helmet");
                gives(h, helmet, on ? fine : plain, on ? 5 : 6, "melted helmet" + mode);

                String stick = "minecraft:stick";
                String planks = "minecraft:oak_planks";
                gives(h, craft(h, "", stick, "", stick, planks, stick, "", stick), on ? "btcf:gear" : null, 2, "gears from planks" + mode);
                gives(h, craft(h, "", stick, "", stick, "minecraft:oak_log", stick, "", stick), on ? null : "btcf:gear", 4, "gears from a log" + mode);

                gives(h, craft(h, "minecraft:obsidian"), on ? "btcf:nm_obsidian_shard" : null, 4, "obsidian broken up" + mode);

                String dust = "btcf:ground_netherrack";
                gives(h, craft(h, dust, dust, dust, dust, dust, dust, dust), null, 1, "seven dust are not enough" + mode);
                gives(h, craft(h, dust, dust, dust, dust, dust, dust, dust, dust), on ? "minecraft:netherrack" : null, 1, "netherrack from dust" + mode);
                RecipeManager m = h.getLevel().getRecipeManager();
                var nm = m.byKey(new ResourceLocation(BtcfInfo.MOD_ID, "nightmare_ground_netherrack"));
                h.assertTrue(nm.isPresent() == on, "eight-for-one grinding" + mode);
                if (on) {
                    ItemStack out = nm.get() instanceof io.github.neworangecatfish.btcf.recipe.BulkRecipe bulk ? bulk.outputs().get(0)
                            : nm.get().getResultItem(h.getLevel().registryAccess());
                    gives(h, out, dust, 8, "netherrack ground" + mode);
                }
                h.assertTrue(m.byKey(new ResourceLocation(BtcfInfo.MOD_ID, "mill_stone/0017_ground_netherrack")).isPresent() != on, "one-for-one grinding" + mode);
                h.assertTrue(!on || m.byKey(new ResourceLocation("btcf_techtree", "create/millstone/0017_ground_netherrack")).isEmpty(),
                        "the Create one-for-one grinding is gone too");
            }
        } finally {
            restore(h);
        }
        h.succeed();
    }

    private static JsonElement shapeless(String result, String ingredient) {
        return JsonParser.parseString("{\"type\":\"minecraft:crafting_shapeless\",\"ingredients\":[{\"item\":\"" + ingredient + "\"}],\"result\":{\"item\":\"" + result + "\"}}");
    }
}
