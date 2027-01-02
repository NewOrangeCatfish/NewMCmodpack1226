package io.github.neworangecatfish.btcf.techtree;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Rules of the modpack tech tree pack (techtree/pack/btcf_techtree), without a Minecraft bootstrap:
 * btcf alone must load none of it, so every recipe and advancement file needs a mod condition.
 */
class TechTreePackTest {
    private static final Path ROOT = Path.of("").toAbsolutePath();
    private static final Path PACK = ROOT.resolve("techtree/pack/btcf_techtree");
    private static final Set<String> MODS = Set.of("create", "tconstruct", "mekanism", "iceandfire");

    private static JsonObject json(Path p) throws IOException {
        try (Reader r = Files.newBufferedReader(p)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        }
    }

    private static Set<Path> files(String sub) throws IOException {
        Path dir = PACK.resolve(sub);
        if (!Files.exists(dir)) {
            return Set.of();
        }
        try (Stream<Path> s = Files.walk(dir)) {
            return s.filter(p -> p.toString().endsWith(".json")).collect(Collectors.toSet());
        }
    }

    @Test
    void packHasMetadataAndFiles() throws IOException {
        assertEquals(15, json(PACK.resolve("pack.mcmeta")).getAsJsonObject("pack").get("pack_format").getAsInt());
        assertTrue(files("data").size() >= 90, "pack is generated (run tools/gen_techtree.py)");
    }

    @Test
    void everyRecipeAndAdvancementIsConditional() throws IOException {
        Set<Path> all = new HashSet<>();
        for (Path p : files("data")) {
            if (p.toString().contains("/recipes/") || p.toString().contains("/advancements/")) {
                all.add(p);
            }
        }
        assertTrue(all.size() > 80, "recipes and advancements found: " + all.size());
        for (Path p : all) {
            JsonArray cs = json(p).getAsJsonArray("conditions");
            assertNotNull(cs, p + " has no conditions");
            assertTrue(cs.size() >= 1, p.toString());
            JsonObject c = cs.get(0).getAsJsonObject(); // ours first; a mod's own extra conditions (Mantle tag checks) may follow
            String type = c.get("type").getAsString();
            if (type.equals("forge:mod_loaded")) {
                assertTrue(MODS.contains(c.get("modid").getAsString()), p + " names an unknown mod");
            } else {
                assertEquals("forge:false", type, p.toString());
            }
        }
    }

    @Test
    void advancementTreeIsConnected() throws IOException {
        Set<String> ours = new HashSet<>();
        Path adv = PACK.resolve("data/btcf_techtree/advancements");
        for (Path p : files("data/btcf_techtree/advancements")) {
            ours.add("btcf_techtree:" + adv.relativize(p).toString().replace(".json", ""));
        }
        assertTrue(ours.size() >= 60, "advancements: " + ours.size());
        Path btcf = ROOT.resolve("src/main/resources/data/btcf/advancements");
        for (Path p : files("data/btcf_techtree/advancements")) {
            JsonObject j = json(p);
            String parent = j.get("parent").getAsString();
            if (parent.startsWith("btcf_techtree:")) {
                assertTrue(ours.contains(parent), p + " parent missing: " + parent);
            } else {
                assertTrue(parent.startsWith("btcf:"), p.toString());
                assertTrue(Files.exists(btcf.resolve(parent.substring(5) + ".json")), p + " btcf parent missing: " + parent);
            }
            JsonObject crit = j.getAsJsonObject("criteria").getAsJsonObject("unlock");
            JsonObject cond = crit.getAsJsonObject("conditions");
            // held items, or a named event our code fires
            assertEquals(cond.has("event") ? "btcf:event" : "btcf:item_obtained", crit.get("trigger").getAsString());
            for (JsonElement r : cond.has("requires") ? cond.getAsJsonArray("requires") : new JsonArray()) {
                assertTrue(Files.exists(btcf.resolve(r.getAsString().substring(5) + ".json")), p + " requires missing " + r);
            }
        }
    }

    @Test
    void everyModHasGatesAndAdvancements() throws IOException {
        for (String mod : MODS) {
            long adv = files("data/btcf_techtree/advancements/" + mod).size();
            assertTrue(adv >= 10, mod + " advancements: " + adv);
        }
        assertTrue(Files.exists(PACK.resolve("data/create/recipes/crafting/materials/andesite_alloy.json")));
        assertTrue(Files.exists(PACK.resolve("data/mekanism/recipes/metallurgic_infuser.json")));
        assertTrue(Files.exists(PACK.resolve("data/iceandfire/recipes/dragonforge/dragonsteel_fire_ingot.json")));
        assertTrue(Files.exists(PACK.resolve("data/tconstruct/recipes/smeltery/seared/seared_brick.json")));
    }

    @Test
    void searedSmelteryIsAllowedButSlowAndFoundryStaysOff() throws IOException {
        // the seared smeltery controller and its tanks are not overridden, so Tinkers' own recipes build them
        for (String off : new String[] {"casting/seared/smeltery_controller", "seared/fuel_tank", "seared/ingot_tank", "seared/seared_casting_tank"}) {
            assertFalse(Files.exists(PACK.resolve("data/tconstruct/recipes/smeltery/" + off + ".json")), off + " must not be disabled");
        }
        // the foundry controller and scorched tanks stay disabled
        for (String off : new String[] {"casting/scorched/foundry_controller", "scorched/fuel_tank", "scorched/ingot_tank", "scorched/proxy_tank"}) {
            JsonObject j = json(PACK.resolve("data/tconstruct/recipes/smeltery/" + off + ".json"));
            assertEquals("forge:false", j.getAsJsonArray("conditions").get(0).getAsJsonObject().get("type").getAsString(), off);
        }
        // lava in the smeltery: Tinkers' own is rate 10 / duration 100 per 50 mB, ours is slower and burns shorter
        JsonObject lava = json(PACK.resolve("data/tconstruct/recipes/smeltery/melting/fuel/lava.json"));
        assertEquals("tconstruct:melting_fuel", lava.get("type").getAsString());
        assertEquals(6, lava.get("rate").getAsInt());
        assertEquals(50, lava.get("duration").getAsInt());
        assertEquals(1000, lava.get("temperature").getAsInt());
        assertEquals(50, lava.getAsJsonObject("fluid").get("amount").getAsInt());
        assertEquals("tconstruct", lava.getAsJsonArray("conditions").get(0).getAsJsonObject().get("modid").getAsString());
    }

    @Test
    void soulforgedSteelIsNotOrdinarySteel() {
        // one shared tag let soulforged steel and other mods' steel stand in for each other (pickaxe ladder, 2027-01-02)
        for (String tag : new String[] {"ingots", "nuggets", "storage_blocks"}) {
            assertFalse(Files.exists(PACK.resolve("data/forge/tags/items/" + tag + "/steel.json")), tag);
        }
    }

    private static final Path TINKERS = ROOT.resolve("techtree/pack/btcf_techtree_tinkers");

    @Test
    void tinkersOnlyPackRemovesOtherTools() throws IOException {
        assertEquals(15, json(TINKERS.resolve("pack.mcmeta")).getAsJsonObject("pack").get("pack_format").getAsInt());
        int disabled = 0;
        try (Stream<Path> s = Files.walk(TINKERS.resolve("data"))) {
            for (Path p : s.filter(f -> f.toString().endsWith(".json")).collect(Collectors.toList())) {
                JsonObject j = json(p);
                String path = p.toString().replace('\\', '/');
                if (path.contains("/advancements/")) {
                    // tool achievements also take the Tinkers tool; a vanilla tool stays listed so found tools count
                    String conditions = j.getAsJsonObject("criteria").getAsJsonObject("unlock").getAsJsonObject("conditions").toString();
                    assertTrue(conditions.contains("tconstruct:") && conditions.contains("minecraft:"), p + " " + conditions);
                    continue;
                }
                boolean toolRecipe = path.contains("/recipes/") && !path.contains("/soulforge/") && !path.contains("/smeltery/")
                        && p.getFileName().toString().matches(".*(pickaxe|axe|shovel|hoe|sword).*");
                if (toolRecipe) {
                    assertEquals("forge:false", j.getAsJsonArray("conditions").get(0).getAsJsonObject().get("type").getAsString(), path);
                    disabled++;
                }
            }
        }
        assertTrue(disabled >= 30, "vanilla tools and BTW copies removed: " + disabled);
        assertTrue(Files.exists(TINKERS.resolve("data/minecraft/recipes/iron_pickaxe.json")));
    }

    /** The only Soulforge recipes the pack touches are the soulforged pickaxe and mattock, which take an adamantium head. */
    @Test
    void soulforgedPicksTakeAnAdamantiumHead() throws IOException {
        Path dir = TINKERS.resolve("data/btcf/recipes/soulforge");
        Set<String> names = new HashSet<>();
        try (Stream<Path> s = Files.walk(dir)) {
            for (Path p : s.filter(f -> f.toString().endsWith(".json")).collect(Collectors.toList())) {
                names.add(p.getFileName().toString());
                assertTrue(json(p).toString().contains("btcf:adamantium"), p.toString());
            }
        }
        assertEquals(Set.of("0044_steel_pickaxe.json", "0045_mattock.json"), names);
    }

    @Test
    void orePackageRulesAreInPlace() throws IOException {
        Path melt = PACK.resolve("data/tconstruct/recipes/smeltery/melting/metal");
        JsonObject dense = json(melt.resolve("iron/ore_dense.json"));
        assertEquals(30, dense.getAsJsonObject("result").get("amount").getAsInt(), "dense ore is three nuggets");
        assertFalse(dense.has("byproducts"), "no byproducts");
        JsonObject single = json(melt.resolve("gold/ore_singular.json"));
        assertEquals(10, single.getAsJsonObject("result").get("amount").getAsInt(), "one ore is one nugget");
        assertFalse(single.has("byproducts"));
        JsonObject diamond = json(PACK.resolve("data/tconstruct/recipes/tools/modifiers/upgrade/diamond.json"));
        assertEquals(3, diamond.getAsJsonArray("inputs").size());
        for (JsonElement e : diamond.getAsJsonArray("inputs")) {
            assertEquals(3, e.getAsJsonObject().get("amount_needed").getAsInt());
        }
        assertEquals(3, json(PACK.resolve("data/tconstruct/recipes/tools/modifiers/upgrade/emerald.json"))
                .getAsJsonArray("inputs").get(0).getAsJsonObject().get("amount_needed").getAsInt());
        // wood has no head stats (Tinkers merges stat files key by key, so the head must be an explicit null), copper and cactus are not craftable
        JsonObject woodStats = json(PACK.resolve("data/tconstruct/tinkering/materials/stats/wood.json")).getAsJsonObject("stats");
        assertTrue(woodStats.has("tconstruct:head") && woodStats.get("tconstruct:head").isJsonNull(), "a null removes the merged wood head stats");
        assertFalse(json(PACK.resolve("data/tconstruct/tinkering/materials/definition/copper.json")).get("craftable").getAsBoolean());
        assertFalse(json(PACK.resolve("data/tconstruct/tinkering/materials/definition/cactus.json")).get("craftable").getAsBoolean());
        // dragon lairs (Ice and Fire CE structure sets) wait for the Ender Dragon
        for (String k : new String[] {"roost", "cave"}) {
            JsonObject set = json(PACK.resolve("data/iceandfire/worldgen/structure_set/dragon_" + k + ".json"));
            assertEquals("btcf:dragon_defeated_spread", set.getAsJsonObject("placement").get("type").getAsString(), k);
            assertEquals(3, set.getAsJsonArray("structures").size(), k);
            assertTrue(set.toString().contains("forge:mod_loaded"), k + " must be skipped without Ice and Fire");
        }
        assertFalse(Files.exists(PACK.resolve("data/iceandfire/worldgen/placed_feature/fire_dragon_cave.json")), "CE has no lair placed features");
    }
}
