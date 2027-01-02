package io.github.neworangecatfish.btcf.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.BtcfInfo;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * BTW crafts a bucket, a compass or an anvil from far less metal than vanilla does, so Tinkers' own melting recipes would
 * turn them into metal from nothing (runs with REAL_MODS=tinkers; without Tinkers every test passes at once).
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class BugHunt4GameTests {
    private static final String BATCH = "bugHunt4Melting";
    private static final String[] METALS = {"iron", "gold", "copper"};

    /** One loaded Tinkers melting recipe: what goes in and how much of which fluid comes out. */
    private record Melt(ResourceLocation id, Ingredient input, String fluid, int amount) {}

    private static List<Melt> melts(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        List<Melt> out = new ArrayList<>();
        for (Recipe<?> r : server.getRecipeManager().getRecipes()) {
            ResourceLocation file = new ResourceLocation(r.getId().getNamespace(), "recipes/" + r.getId().getPath() + ".json");
            var resource = server.getResourceManager().getResource(file);
            if (resource.isEmpty()) {
                continue;
            }
            try (Reader reader = resource.get().openAsReader()) {
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                if (!json.has("type") || !json.get("type").getAsString().matches("tconstruct:(damagable_)?melting")) {
                    continue;
                }
                add(out, r.getId(), Ingredient.fromJson(json.get("ingredient")), json.getAsJsonObject("result"));
                if (json.has("byproducts")) {
                    for (JsonElement by : json.getAsJsonArray("byproducts")) {
                        add(out, r.getId(), Ingredient.fromJson(json.get("ingredient")), by.getAsJsonObject());
                    }
                }
            } catch (IOException | RuntimeException e) {
                h.fail("cannot read " + file + ": " + e);
            }
        }
        h.assertTrue(out.size() > 100, "only " + out.size() + " Tinkers melting recipes found");
        return out;
    }

    private static void add(List<Melt> out, ResourceLocation id, Ingredient input, JsonObject result) {
        JsonElement fluid = result.has("tag") ? result.get("tag") : result.get("fluid");
        if (fluid != null && result.has("amount")) {
            out.add(new Melt(id, input, fluid.getAsString(), result.get("amount").getAsInt()));
        }
    }

    /** Metal to amount for every item that melts; the best recipe wins, as a player would pick it. */
    private static Map<Item, Map<String, Integer>> yields(GameTestHelper h) {
        Map<Item, Map<String, Integer>> out = new HashMap<>();
        for (Melt melt : melts(h)) {
            for (String metal : METALS) {
                if (!melt.fluid().endsWith("molten_" + metal)) {
                    continue;
                }
                for (ItemStack stack : melt.input().getItems()) {
                    out.computeIfAbsent(stack.getItem(), i -> new HashMap<>()).merge(metal, melt.amount(), Math::max);
                }
            }
        }
        return out;
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation(id));
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void noCraftedItemMeltsIntoMoreMetalThanItCost(GameTestHelper h) {
        if (!ModList.get().isLoaded("tconstruct")) {
            h.succeed();
            return;
        }
        Map<Item, Map<String, Integer>> yields = yields(h);
        // Ingredients that hold metal without melting: BTW's nugget has no forge tag, mail is eight nuggets for two in the
        // soulforge, and the latch is at least the two gold nuggets the crucible gives back for it.
        Map<Item, Map<String, Integer>> value = new HashMap<>(yields);
        value.put(item("btcf:iron_nugget"), Map.of("iron", 10));
        value.put(item("btcf:mail"), Map.of("iron", 40));
        value.put(item("btcf:redstone_latch"), Map.of("gold", 20));
        // Where the metal enters the game: an ore or its pile is a nugget's worth.
        value.put(item("minecraft:iron_ore"), Map.of("iron", 10));
        value.put(item("btcf:iron_ore_pile"), Map.of("iron", 10));
        value.put(item("minecraft:gold_ore"), Map.of("gold", 10));
        value.put(item("btcf:gold_ore_pile"), Map.of("gold", 10));
        MinecraftServer server = h.getLevel().getServer();
        List<String> loops = new ArrayList<>();
        for (Recipe<?> r : server.getRecipeManager().getRecipes()) {
            // BTW's recipes and vanilla's; what another mod trades between its own metals is that mod's business
            if (r.getType() != RecipeType.CRAFTING || !r.getId().getNamespace().matches("btcf|btcf_techtree|minecraft")) {
                continue;
            }
            ItemStack result = r.getResultItem(server.registryAccess());
            Map<String, Integer> gives = yields.get(result.getItem());
            // Tinkers' own items are its business (its scorched table rounds gold bars up by itself)
            if (result.isEmpty() || gives == null
                    || BuiltInRegistries.ITEM.getKey(result.getItem()).getNamespace().equals("tconstruct")) {
                continue;
            }
            gives.forEach((metal, each) -> {
                int cost = 0;
                for (Ingredient ingredient : r.getIngredients()) {
                    int cheapest = Integer.MAX_VALUE;
                    for (ItemStack option : ingredient.getItems()) {
                        cheapest = Math.min(cheapest, value.getOrDefault(option.getItem(), Map.of()).getOrDefault(metal, 0));
                    }
                    cost += cheapest == Integer.MAX_VALUE ? 0 : cheapest;
                }
                if (each * result.getCount() > cost) {
                    loops.add(r.getId() + " costs " + cost + " mB of " + metal + " and melts into " + each * result.getCount());
                }
            });
        }
        loops.sort(String::compareTo);
        h.assertTrue(loops.isEmpty(), "metal from nothing: " + String.join("; ", loops));
        h.succeed();
    }

    /**
     * The amounts are the BTW crucible's, and Tinkers' own recipe for the same item is gone, not merely beside ours.
     * Found iron blocks and gear give no iron at all: the pickaxe ladder closed that (owner, 2027-01-02).
     */
    @GameTest(template = "empty", batch = BATCH)
    public static void btwItemsMeltForWhatTheCrucibleGives(GameTestHelper h) {
        if (!ModList.get().isLoaded("tconstruct")) {
            h.succeed();
            return;
        }
        Object[][] expect = {
                {"minecraft:clock", "gold", 30}, {"minecraft:powered_rail", "gold", 3},
                {"minecraft:golden_horse_armor", "gold", 360}};
        String[] noIron = {"minecraft:anvil", "minecraft:damaged_anvil", "minecraft:bucket", "minecraft:compass", "minecraft:rail",
                "minecraft:detector_rail", "minecraft:powered_rail", "minecraft:chainmail_helmet", "minecraft:chainmail_chestplate",
                "minecraft:chainmail_leggings", "minecraft:chainmail_boots", "minecraft:iron_horse_armor", "minecraft:flint_and_steel",
                "minecraft:activator_rail", "minecraft:piston", "minecraft:iron_trapdoor", "minecraft:iron_bars",
                "minecraft:iron_shovel", "minecraft:shield"};
        List<Melt> melts = melts(h);
        List<String> wrong = new ArrayList<>();
        for (Object[] e : expect) {
            ItemStack stack = new ItemStack(item((String) e[0]));
            List<Integer> got = melts.stream()
                    .filter(m -> m.fluid().endsWith("molten_" + e[1]) && m.input().test(stack))
                    .map(Melt::amount).toList();
            if (!got.equals(List.of((Integer) e[2]))) {
                wrong.add(e[0] + " gives " + got + " mB of " + e[1] + ", expected " + e[2]);
            }
        }
        for (String id : noIron) {
            ItemStack stack = new ItemStack(item(id));
            melts.stream().filter(m -> m.fluid().endsWith("molten_iron") && m.input().test(stack))
                    .forEach(m -> wrong.add(id + " still gives " + m.amount() + " mB of iron"));
        }
        h.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        h.succeed();
    }
}
