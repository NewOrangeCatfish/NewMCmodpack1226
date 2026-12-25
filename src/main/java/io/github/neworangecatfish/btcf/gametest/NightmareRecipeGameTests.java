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

    private static boolean makesFlintAndSteel(GameTestHelper h, RecipeManager m, int flint, int nuggets) {
        ItemStack[] in = new ItemStack[flint + nuggets];
        for (int i = 0; i < flint; i++) {
            in[i] = new ItemStack(Items.FLINT);
        }
        for (int i = 0; i < nuggets; i++) {
            in[flint + i] = new ItemStack(BtcfItems.get("iron_nugget"));
        }
        return m.getRecipeFor(RecipeType.CRAFTING, grid(in), h.getLevel()).map(r -> r.getResultItem(h.getLevel().registryAccess()).is(Items.FLINT_AND_STEEL)).orElse(false);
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
            h.assertTrue(makesFlintAndSteel(h, m, 1, 1), "1 flint + 1 iron nugget makes flint and steel (BTW)");
            h.assertTrue(!makesFlintAndSteel(h, m, 2, 3), "2 flint + 3 nuggets does nothing with Nightmare off (BTW recipe takes 1 and 1)");
            long hidden = NightmareRecipeSwap.fullRecipes().stream().filter(r -> r.getId().getPath().startsWith("nightmare_")).count();
            h.assertTrue(hidden >= 9, "at least 9 Nightmare-only recipes exist in the full list, got " + hidden);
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
            h.assertTrue(makesFlintAndSteel(h, m, 2, 3), "2 flint + 3 iron nuggets makes flint and steel (Nightmare)");
            h.assertTrue(!makesFlintAndSteel(h, m, 1, 1), "1 flint + 1 iron nugget no longer works with Nightmare on");
            h.assertTrue(!makesFlintAndSteel(h, m, 2, 2) && !makesFlintAndSteel(h, m, 1, 3), "fewer than 2 flint or 3 nuggets do not work");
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
            h.assertTrue(off + NightmareRecipeSwap.fullRecipes().stream().filter(r -> r.getId().getPath().startsWith("nightmare_")).count()
                    - 1 == on, "on = off + Nightmare-only recipes - 1 replaced BTW recipe (off " + off + ", on " + on + ")");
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
                h.assertTrue(makesFlintAndSteel(h, client, on ? 2 : 1, on ? 3 : 1), "client crafts flint and steel with the right grid, Nightmare " + on);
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

    private static JsonElement shapeless(String result, String ingredient) {
        return JsonParser.parseString("{\"type\":\"minecraft:crafting_shapeless\",\"ingredients\":[{\"item\":\"" + ingredient + "\"}],\"result\":{\"item\":\"" + result + "\"}}");
    }
}
