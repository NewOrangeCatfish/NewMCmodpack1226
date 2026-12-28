package io.github.neworangecatfish.btcf.create;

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
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The Create pack (techtree/pack/btcf_techtree_create) and the assets of the three Create blocks, read as files. */
class CreatePackTest {
    private static final Path ROOT = Path.of("").toAbsolutePath();
    private static final Path PACK = ROOT.resolve("techtree/pack/btcf_techtree_create");
    private static final Path RES = ROOT.resolve("src/main/resources");

    private static JsonObject json(Path p) throws IOException {
        try (Reader r = Files.newBufferedReader(p)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        }
    }

    private static List<Path> jsonFiles(String sub) throws IOException {
        try (Stream<Path> s = Files.walk(PACK.resolve(sub))) {
            return s.filter(p -> p.toString().endsWith(".json")).collect(Collectors.toList());
        }
    }

    private static Set<String> createIds() throws IOException {
        return new HashSet<>(Files.readAllLines(ROOT.resolve("techtree/ids/create.txt")));
    }

    @Test
    void packHasMetadata() throws IOException {
        assertEquals(15, json(PACK.resolve("pack.mcmeta")).getAsJsonObject("pack").get("pack_format").getAsInt());
        assertTrue(Files.exists(PACK.resolve("data/btcf_techtree/recipes/create/stone_hand_crank.json")));
    }

    @Test
    void everyRecipeIsConditionalAndAdvancementsAreOnlyOverrides() throws IOException {
        int recipes = 0;
        for (Path p : jsonFiles("data")) {
            String name = p.toString().replace('\\', '/');
            if (name.contains("/recipes/")) {
                recipes++;
                JsonArray cs = json(p).getAsJsonArray("conditions");
                assertNotNull(cs, name + " needs conditions");
                assertTrue(cs.size() > 0, name);
            } else if (name.contains("/advancements/")) {
                // an override of a BTW advancement: same path as the one in src/main/resources, parent kept
                String rel = name.substring(name.indexOf("/data/") + 6);
                Path original = RES.resolve("data").resolve(rel);
                assertTrue(Files.exists(original), "advancement override without an original: " + rel);
                assertEquals(json(original).get("parent"), json(p).get("parent"), rel);
                assertEquals(json(original).getAsJsonArray("requirements"), json(p).getAsJsonArray("requirements"), rel);
            }
        }
        // 15 own recipes (the last is the saw from ingots) + 1 mill stone recipe off + 19 create:milling + 7 Create milling recipes off (same input as ours, incl. coal and charcoal)
        // + 4 Nightmare mill stone recipes replaced under their own id
        assertEquals(47, recipes);
        assertTrue(Files.exists(PACK.resolve("data/btcf/loot_tables/blocks/kinetic_dynamo.json")));
    }

    @Test
    void switchedOffRecipesPointAtRealOnes() throws IOException {
        assertTrue(Files.exists(RES.resolve("data/btcf/recipes/crafting/shaped/0140_hand_crank.json")), "BTW hand crank recipe exists");
        assertTrue(Files.exists(RES.resolve("data/btcf/recipes/crafting/shaped/0173_saw.json")), "BTW saw recipe exists");
        for (String off : List.of("data/btcf/recipes/crafting/shaped/0140_hand_crank.json", "data/btcf/recipes/crafting/shaped/0173_saw.json",
                "data/create/recipes/crafting/kinetics/hand_crank.json")) {
            JsonObject o = json(PACK.resolve(off));
            assertEquals("forge:false", o.getAsJsonArray("conditions").get(0).getAsJsonObject().get("type").getAsString(), off);
            assertEquals(1, o.size(), off + " holds nothing but the condition");
        }
    }

    /** The press needs an iron block, iron blocks need a piston and pistons need sawn sidings: the saw must not need the press. */
    @Test
    void theSawNeedsNothingFromThePress() throws IOException {
        String saw = json(PACK.resolve("data/create/recipes/crafting/kinetics/mechanical_saw.json")).toString();
        assertFalse(saw.contains("forge:plates"), "no iron sheets in the saw");
        assertTrue(saw.contains("forge:ingots/iron"), "iron ingots instead");
    }

    @Test
    void millstoneIsReplacedByTheCreateMillstone() throws IOException {
        assertTrue(Files.exists(RES.resolve("data/btcf/recipes/crafting/shaped/0141_millstone.json")), "BTW millstone recipe exists");
        JsonObject off = json(PACK.resolve("data/btcf/recipes/crafting/shaped/0141_millstone.json"));
        assertEquals("forge:false", off.getAsJsonArray("conditions").get(0).getAsJsonObject().get("type").getAsString());
        // every BTW mill stone recipe has a create:milling twin with the same inputs
        Path dir = RES.resolve("data/btcf/recipes/mill_stone");
        int n = 0;
        try (var files = Files.list(dir)) {
            for (Path src : (Iterable<Path>) files::iterator) {
                Path twin = PACK.resolve("data/btcf_techtree/recipes/create/millstone/" + src.getFileName());
                assertTrue(Files.exists(twin), "no milling recipe for " + src.getFileName());
                JsonObject o = json(twin);
                assertEquals("create:milling", o.get("type").getAsString());
                assertEquals(json(src).getAsJsonArray("inputs"), o.getAsJsonArray("ingredients"), src.getFileName().toString());
                assertTrue(o.getAsJsonArray("results").size() <= 4, "Create milling takes at most 4 result lines");
                n++;
            }
        }
        assertEquals(19, n);
        // and every mill stone recipe outside that folder (the Nightmare ones) is replaced under its own id
        int loose = 0;
        try (var files = Files.list(RES.resolve("data/btcf/recipes"))) {
            for (Path src : (Iterable<Path>) files::iterator) {
                if (!Files.isRegularFile(src) || !json(src).get("type").getAsString().equals("btcf:mill_stone")) {
                    continue;
                }
                JsonObject o = json(PACK.resolve("data/btcf/recipes/" + src.getFileName()));
                assertEquals("create:milling", o.get("type").getAsString());
                assertEquals(json(src).getAsJsonArray("inputs"), o.getAsJsonArray("ingredients"), src.getFileName().toString());
                loose++;
            }
        }
        assertEquals(5, loose);
        // Create's own recipe for wheat is off, so wheat gives BTW flour
        assertEquals("forge:false", json(PACK.resolve("data/create/recipes/milling/wheat.json")).getAsJsonArray("conditions").get(0).getAsJsonObject().get("type").getAsString());
        JsonArray items = json(PACK.resolve("data/btcf/advancements/getting_started/craft_millstone.json"))
                .getAsJsonObject("criteria").getAsJsonObject("unlock").getAsJsonObject("conditions").getAsJsonArray("items");
        assertEquals("create:millstone", items.get(0).getAsString());
        assertTrue(Files.readString(PACK.resolve("data/btcf/btcf_trades/farmer.json")).contains("create:millstone"));
        assertTrue(createIds().contains("millstone"));
    }

    @Test
    void sawAdvancementWatchesTheCreateSaw() throws IOException {
        JsonObject adv = json(PACK.resolve("data/btcf/advancements/iron_age/craft_saw.json"));
        JsonArray items = adv.getAsJsonObject("criteria").getAsJsonObject("unlock").getAsJsonObject("conditions").getAsJsonArray("items");
        assertEquals("create:mechanical_saw", items.get(0).getAsString());
        assertEquals(1, items.size());
        assertTrue(createIds().contains("mechanical_saw"));
        // the advancements after it still hang on it
        assertTrue(Files.readString(RES.resolve("data/btcf/advancements/iron_age/craft_hopper.json")).contains("btcf:iron_age/craft_saw"));
    }

    @Test
    void butcherBuysTheCreateSawInsteadOfTheBtwSaw() throws IOException {
        String text = Files.readString(PACK.resolve("data/btcf/btcf_trades/butcher.json"));
        assertTrue(text.contains("create:mechanical_saw"));
        assertFalse(text.contains("btcf:saw"));
        assertEquals(Files.readString(RES.resolve("data/btcf/btcf_trades/butcher.json")).replace("btcf:saw", "create:mechanical_saw").replaceAll("\\s+", ""),
                text.replaceAll("\\s+", ""), "only the saw changed");
    }

    @Test
    void crankAdvancementAcceptsBothCranks() throws IOException {
        JsonObject adv = json(PACK.resolve("data/btcf/advancements/getting_started/craft_hand_crank.json"));
        JsonArray items = adv.getAsJsonObject("criteria").getAsJsonObject("unlock").getAsJsonObject("conditions").getAsJsonArray("items");
        Set<String> got = new HashSet<>();
        items.forEach(e -> got.add(e.getAsString()));
        assertEquals(Set.of("btcf:stone_hand_crank", "btcf:hand_crank"), got);
    }

    @Test
    void recipesUseOnlyKnownCreateIds() throws IOException {
        Set<String> ids = createIds();
        for (Path p : jsonFiles("data")) {
            String text = Files.readString(p);
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"create:([a-z0-9_/]+)\"").matcher(text);
            while (m.find()) {
                String id = m.group(1);
                if (text.contains("\"item\": \"create:" + id + "\"") || text.contains("\"items\": [\n    \"create:" + id)) {
                    assertTrue(ids.contains(id), p + ": unknown Create item " + id);
                }
            }
        }
    }

    @Test
    void dynamoRecipeNeedsASecondBlueprintAndMekanism() throws IOException {
        JsonObject r = json(PACK.resolve("data/btcf_techtree/recipes/create/kinetic_dynamo.json"));
        String text = r.toString();
        assertTrue(text.contains("btcf:energy_core_blueprint"));
        assertTrue(text.contains("\"modid\":\"mekanism\"") && text.contains("\"modid\":\"create\""));
        assertEquals("btcf:kinetic_dynamo", r.getAsJsonObject("result").get("item").getAsString());
    }

    @Test
    void theThreeBlocksHaveStatesModelsLootAndNames() throws IOException {
        JsonObject lang = json(RES.resolve("assets/btcf/lang/en_us.json"));
        for (String name : List.of("stone_hand_crank", "andesite_hand_crank", "kinetic_dynamo")) {
            assertTrue(Files.exists(RES.resolve("assets/btcf/blockstates/" + name + ".json")), name + " blockstate");
            assertTrue(Files.exists(RES.resolve("assets/btcf/models/block/" + name + ".json")), name + " model");
            assertTrue(Files.exists(RES.resolve("assets/btcf/models/item/" + name + ".json")), name + " item model");
            assertTrue(Files.exists(PACK.resolve("data/btcf/loot_tables/blocks/" + name + ".json")), name + " loot (in the Create pack)");
            assertFalse(Files.exists(RES.resolve("data/btcf/loot_tables/blocks/" + name + ".json")), name + " loot must not be in the main data");
            assertTrue(lang.has("block.btcf." + name), name + " lang");
        }
        // cranks: 6 facings x waterlogged
        assertEquals(12, json(RES.resolve("assets/btcf/blockstates/stone_hand_crank.json")).getAsJsonObject("variants").size());
        assertEquals(3, json(RES.resolve("assets/btcf/blockstates/kinetic_dynamo.json")).getAsJsonObject("variants").size());
    }

    @Test
    void btwAxleNetworkRecipesAreSwitchedOff() throws IOException {
        for (String n : List.of("0137_axle", "0138_gear_box", "0139_redstone_clutch", "0197_water_wheel", "0199_windmill", "0218_vertical_windmill")) {
            assertTrue(Files.exists(RES.resolve("data/btcf/recipes/crafting/shaped/" + n + ".json")), n + " exists in the main data");
            JsonObject o = json(PACK.resolve("data/btcf/recipes/crafting/shaped/" + n + ".json"));
            assertEquals("forge:false", o.getAsJsonArray("conditions").get(0).getAsJsonObject().get("type").getAsString(), n);
            assertEquals(1, o.size(), n);
        }
        // the sail disassembly recipes (windmill -> sail) stay, sails are also boat parts
        assertFalse(Files.exists(PACK.resolve("data/btcf/recipes/crafting/shapeless/0178_sail.json")));
    }

    @Test
    void createGearboxesNeedHempRopeAndConvertOneToOne() throws IOException {
        for (String n : List.of("gearbox", "vertical_gearbox")) {
            JsonObject r = json(PACK.resolve("data/create/recipes/crafting/kinetics/" + n + ".json"));
            assertEquals("btcf:rope", r.getAsJsonObject("key").getAsJsonObject("R").get("item").getAsString(), n);
            assertEquals("create:" + n, r.getAsJsonObject("result").get("item").getAsString());
            // the rope letter is really used, twice
            long ropes = r.getAsJsonArray("pattern").toString().chars().filter(c -> c == 'R').count();
            assertEquals(2, ropes, n);
            assertTrue(r.toString().contains("forge:mod_loaded"));
        }
        // Create's own 1 to 1 conversion recipes are not touched by this pack
        assertFalse(Files.exists(PACK.resolve("data/create/recipes/crafting/kinetics/gearbox_from_conversion.json")));
        assertFalse(Files.exists(PACK.resolve("data/create/recipes/crafting/kinetics/vertical_gearbox_from_conversion.json")));
    }

    @Test
    void windmillAndWaterWheelAdvancementsWatchCreate() throws IOException {
        for (String[] a : new String[][] {{"craft_windmill", "create:windmill_bearing"}, {"craft_water_wheel", "create:water_wheel"}}) {
            JsonObject adv = json(PACK.resolve("data/btcf/advancements/iron_age/" + a[0] + ".json"));
            JsonArray items = adv.getAsJsonObject("criteria").getAsJsonObject("unlock").getAsJsonObject("conditions").getAsJsonArray("items");
            assertEquals(a[1], items.get(0).getAsString());
            assertTrue(createIds().contains(a[1].substring(7)), a[1]);
        }
    }

    @Test
    void farmerBuysTheCreateWaterWheel() throws IOException {
        String text = Files.readString(PACK.resolve("data/btcf/btcf_trades/farmer.json"));
        assertTrue(text.contains("create:water_wheel"));
        assertFalse(text.contains("btcf:water_wheel"));
    }

    /** The old second set of millstone recipes (btcf_techtree:create/milling) would give every input two recipes. */
    @Test
    void everyMillInputHasExactlyOneCreateMillingRecipe() throws IOException {
        Path old = ROOT.resolve("techtree/pack/btcf_techtree/data/btcf_techtree/recipes/create/milling");
        assertFalse(Files.exists(old), "the duplicate mill recipes are gone");
        Set<String> inputs = new HashSet<>();
        for (Path p : jsonFiles("data/btcf_techtree/recipes/create/millstone")) {
            JsonObject o = json(p);
            assertTrue(inputs.add(o.getAsJsonArray("ingredients").get(0).toString()), "second recipe for " + p.getFileName());
        }
        assertEquals(19, inputs.size());
    }

    /** Mekanism ore chains (purifying, injecting, dissolution) give at most 2 ingots per ore (owner 2026-12-20). */
    @Test
    void mekanismOreChainsAreCappedAtTwoTimes() throws IOException {
        Path root = ROOT.resolve("techtree/pack/btcf_techtree/data/mekanism/recipes/processing");
        int checked = 0;
        try (Stream<Path> s = Files.walk(root)) {
            for (Path p : s.filter(f -> f.toString().endsWith(".json")).collect(Collectors.toList())) {
                JsonObject o = json(p);
                if (o.has("type") && o.get("type").getAsString().equals("minecraft:crafting_shapeless")) {
                    continue; // the steel unpacking recipe: a plain grid, not an ore chain (tools/gen_techtree.py shared_grids)
                }
                JsonObject in = o.getAsJsonObject("itemInput");
                String tag = in.getAsJsonObject("ingredient").get("tag").getAsString();
                int units = (in.has("amount") ? in.get("amount").getAsInt() : 1) * (tag.startsWith("forge:storage_blocks/raw_") ? 9 : 1);
                JsonObject out = o.getAsJsonObject("output");
                double per = out.has("count") ? out.get("count").getAsInt() / (double) units : out.get("amount").getAsInt() / 200.0 / units;
                assertTrue(per <= 2.0 + 1e-9, p + " multiplies " + per);
                assertEquals("mekanism", o.getAsJsonArray("conditions").get(0).getAsJsonObject().get("modid").getAsString());
                checked++;
            }
        }
        assertEquals(49, checked);
    }
}
