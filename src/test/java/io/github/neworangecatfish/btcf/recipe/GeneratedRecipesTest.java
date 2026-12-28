package io.github.neworangecatfish.btcf.recipe;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Plain JVM test (no Minecraft bootstrap) of the data pack that tools/generate_recipes.py wrote: every recipe file
 * exists, parses, has the fields its serializer needs, and the counts agree with data/recipes/*.json. The serializers
 * themselves run in the GameTests (RecipeGameTests).
 */
class GeneratedRecipesTest {
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9/._-]+");

    static JsonObject resource(String path) throws IOException {
        try (InputStream in = GeneratedRecipesTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing resource " + path + " (run python3 -I tools/generate_recipes.py)");
            return JsonParser.parseReader(new java.io.InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    static JsonObject manifest() throws IOException {
        return resource("/data/btcf/recipe_manifest.json");
    }

    static String pathOf(String recipeId) {
        return "/data/btcf/recipes/" + recipeId.substring("btcf:".length()) + ".json";
    }

    @Test
    void everySourceRowIsGeneratedOrSkippedWithAReason() throws IOException {
        JsonObject systems = manifest().getAsJsonObject("systems");
        assertEquals(18, systems.size(), "number of systems");
        int generatedTotal = 0;
        for (Map.Entry<String, JsonElement> e : systems.entrySet()) {
            JsonObject s = e.getValue().getAsJsonObject();
            Path src = Path.of("data", "recipes", e.getKey() + ".json");
            JsonObject data;
            try (Reader r = Files.newBufferedReader(src, StandardCharsets.UTF_8)) {
                data = JsonParser.parseReader(r).getAsJsonObject();
            }
            int rows = data.get("row_count").getAsInt();
            assertEquals(rows, s.get("source_rows").getAsInt(), e.getKey() + " source rows");
            int skipped = 0;
            for (Map.Entry<String, JsonElement> sk : s.getAsJsonObject("skipped").entrySet()) {
                assertFalse(sk.getKey().isBlank());
                skipped += sk.getValue().getAsInt();
            }
            int generated = s.getAsJsonArray("ids").size();
            assertEquals(generated, s.get("generated").getAsInt());
            assertEquals(rows, generated + skipped, e.getKey() + ": rows = generated + skipped");
            generatedTotal += generated;
        }
        assertEquals(manifest().getAsJsonObject("totals").get("recipe_files").getAsInt(), generatedTotal);
        assertTrue(generatedTotal > 1300, "expected over 1300 recipes, got " + generatedTotal);
    }

    @Test
    void everyRecipeFileParsesAndHasItsFields() throws IOException {
        JsonObject systems = manifest().getAsJsonObject("systems");
        int checked = 0;
        for (Map.Entry<String, JsonElement> e : systems.entrySet()) {
            JsonObject s = e.getValue().getAsJsonObject();
            String type = s.get("type").getAsString();
            Set<Integer> orders = new HashSet<>();
            for (JsonElement idEl : s.getAsJsonArray("ids")) {
                String id = idEl.getAsString();
                assertTrue(ID.matcher(id).matches(), "bad id " + id);
                JsonObject r = resource(pathOf(id));
                String actualType = r.get("type").getAsString();
                boolean wrapped = actualType.equals("btcf:conditional");
                boolean woolShaped = actualType.equals("btcf:wool_shaped") && type.equals("minecraft:crafting_shaped");
                if (type.equals("btcf:custom_crafting")) {
                    checkCustomGrid(id, r);
                    checkIds(id, r);
                    checked++;
                    continue;
                }
                assertEquals(wrapped ? "btcf:conditional" : woolShaped ? "btcf:wool_shaped" : type, actualType, id);
                if (woolShaped) {
                    assertTrue(Set.of("armor", "block").contains(r.get("colour_mode").getAsString()), id);
                    checkVanillaGrid(id, r);
                } else if (type.startsWith("btcf:")) {
                    assertTrue(orders.add(r.get("order").getAsInt()), id + ": duplicate order");
                    checkCustom(type, id, r);
                } else if (wrapped) {
                    assertTrue((r.has("condition") && r.has("must_be") || r.has("unless_only")) && r.has("recipe"), id);
                    checkVanillaGrid(id, r.getAsJsonObject("recipe"));
                } else if (type.equals("minecraft:crafting_shaped") || type.equals("minecraft:crafting_shapeless")) {
                    checkVanillaGrid(id, r);
                } else {
                    assertTrue(r.has("ingredient") && r.has("result") && r.get("cookingtime").getAsInt() > 0, id);
                }
                checkIds(id, r);
                checked++;
            }
        }
        assertTrue(checked > 1300);
    }

    private static void checkVanillaGrid(String id, JsonObject r) {
        assertTrue(r.has("result"), id);
        String t = r.get("type").getAsString();
        if (t.equals("minecraft:crafting_shaped") || t.equals("btcf:wool_shaped")) {
            JsonArray pattern = r.getAsJsonArray("pattern");
            assertTrue(pattern.size() >= 1 && pattern.size() <= 3, id + " pattern height");
            Set<Character> used = new HashSet<>();
            for (JsonElement row : pattern) {
                assertTrue(row.getAsString().length() >= 1 && row.getAsString().length() <= 3, id + " pattern width");
                for (char c : row.getAsString().toCharArray()) {
                    if (c != ' ') {
                        used.add(c);
                    }
                }
            }
            JsonObject key = r.getAsJsonObject("key");
            for (char c : used) {
                assertTrue(key.has(String.valueOf(c)), id + " key " + c);
            }
            assertEquals(used.size(), key.size(), id + " unused key");
        } else {
            int n = r.getAsJsonArray("ingredients").size();
            assertTrue(n >= 1 && n <= 9, id + " ingredients");
        }
    }

    private static void checkCustomGrid(String id, JsonObject r) {
        switch (r.get("type").getAsString()) {
            case "btcf:knitting" -> {
                assertTrue(r.has("needles") && r.has("wool") && r.has("result"), id);
                assertEquals(599, r.get("damage").getAsInt(), id);
            }
            case "btcf:fishing_rod_baiting" -> assertTrue(r.has("rod") && r.has("bait") && r.has("result"), id);
            default -> throw new AssertionError(id + ": unknown custom crafting type " + r.get("type"));
        }
        assertTrue(r.has("conditions"), id + " must wait for its items");
    }

    private static void checkCustom(String type, String id, JsonObject r) {
        switch (type) {
            case "btcf:kiln", "btcf:saw" -> {
                assertTrue(r.getAsJsonObject("input").has("blocks") || r.getAsJsonObject("input").has("tags"), id);
                assertFalse(r.getAsJsonArray("outputs").isEmpty(), id);
            }
            case "btcf:turntable" -> {
                assertTrue(r.get("rotations").getAsInt() > 0, id);
                assertTrue(r.has("output_block") || !r.getAsJsonArray("ejected_items").isEmpty(), id + " does nothing");
            }
            case "btcf:piston_packing" -> {
                assertFalse(r.getAsJsonArray("inputs").isEmpty(), id);
                assertTrue(r.has("output_block"), id);
            }
            case "btcf:hopper_filtering" -> {
                assertTrue(r.has("input") && r.has("filter"), id);
                assertTrue(r.has("hopper_output") || r.has("filtered_output"), id);
            }
            case "btcf:soulforge" -> {
                assertTrue(r.has("result"), id);
                if (r.get("shaped").getAsBoolean()) {
                    JsonArray pattern = r.getAsJsonArray("pattern");
                    assertTrue(pattern.size() >= 1 && pattern.size() <= 4, id);
                    JsonObject key = r.getAsJsonObject("key");
                    for (JsonElement row : pattern) {
                        assertTrue(row.getAsString().length() <= 4, id);
                        for (char c : row.getAsString().toCharArray()) {
                            assertTrue(c == ' ' || key.has(String.valueOf(c)), id + " key " + c);
                        }
                    }
                } else {
                    int n = r.getAsJsonArray("ingredients").size();
                    assertTrue(n >= 1 && n <= 16, id);
                }
            }
            case "btcf:log_chopping" -> assertTrue(r.has("input") && r.has("result"), id);
            default -> { // bulk systems
                assertFalse(r.getAsJsonArray("inputs").isEmpty(), id);
                assertFalse(r.getAsJsonArray("outputs").isEmpty(), id);
            }
        }
    }

    /** every item/block/tag id string in the file is a valid resource location, none is a placeholder */
    private static void checkIds(String id, JsonElement e) {
        if (e.isJsonObject()) {
            for (Map.Entry<String, JsonElement> en : e.getAsJsonObject().entrySet()) {
                String k = en.getKey();
                JsonElement v = en.getValue();
                if (v.isJsonPrimitive() && v.getAsJsonPrimitive().isString()
                        && (k.equals("item") || k.equals("tag") || k.equals("output_block") || k.equals("result"))
                        && !v.getAsString().startsWith("{")) {
                    check(id, v.getAsString());
                } else if (k.equals("blocks") || k.equals("tags") || k.equals("any")) {
                    v.getAsJsonArray().forEach(x -> check(id, x.getAsString()));
                } else if (!k.equals("btcf") && !k.equals("conditions")) {
                    checkIds(id, v);
                }
            }
        } else if (e.isJsonArray()) {
            e.getAsJsonArray().forEach(x -> checkIds(id, x));
        }
    }

    private static void check(String recipe, String id) {
        assertTrue(ID.matcher(id).matches(), recipe + ": bad id " + id);
        assertFalse(id.contains("unmapped"), recipe + ": placeholder id " + id);
    }

    @Test
    void noUnresolvedIds() throws IOException {
        assertEquals(0, manifest().getAsJsonObject("unresolved_ids").size(), "ids the generator could not map");
    }

    @Test
    void removedVanillaRecipesAreSwitchedOffAndExist() throws IOException {
        JsonObject removed = manifest().getAsJsonObject("removed_vanilla");
        assertEquals(174, removed.get("source_rows").getAsInt());
        Set<String> vanilla = new HashSet<>(Files.readAllLines(Path.of("tools", "recipes", "vanilla_recipe_ids_1_20_1.txt")));
        assertTrue(vanilla.size() > 1000);
        assertEquals(0, removed.getAsJsonArray("unknown_rows").size());
        JsonArray ids = removed.getAsJsonArray("disabled_recipe_ids");
        assertTrue(ids.size() >= 150, "disabled " + ids.size());
        for (JsonElement id : ids) {
            assertTrue(vanilla.contains(id.getAsString()), "not a 1.20.1 recipe: " + id);
            JsonObject o = resource("/data/minecraft/recipes/" + id.getAsString() + ".json");
            JsonObject cond = o.getAsJsonArray("conditions").get(0).getAsJsonObject();
            assertEquals("forge:false", cond.get("type").getAsString());
        }
    }

    @Test
    void customClassesAreAllImplemented() throws IOException {
        JsonArray d = manifest().getAsJsonArray("custom_classes");
        assertTrue(d.size() >= 5, "custom recipe classes must be listed, not dropped silently");
        List<String> names = new java.util.ArrayList<>();
        d.forEach(x -> names.add(x.getAsJsonObject().get("class").getAsString()));
        assertTrue(names.contains("KnittingRecipe") && names.contains("FishingRodBaitingRecipe"));
        // the five shaped rows with a result class are emitted as btcf:wool_shaped, not as plain shaped recipes
        long woolShaped = d.asList().stream().filter(x -> x.getAsJsonObject().has("colour_mode")).count();
        assertEquals(5, woolShaped);
        JsonObject systems = manifest().getAsJsonObject("systems");
        int found = 0;
        for (JsonElement id : systems.getAsJsonObject("shaped-crafting").getAsJsonArray("ids")) {
            if (resource(pathOf(id.getAsString())).get("type").getAsString().equals("btcf:wool_shaped")) {
                found++;
            }
        }
        assertEquals(5, found);
        assertEquals(2, systems.getAsJsonObject("custom-crafting").getAsJsonArray("ids").size());
    }

    private static final Set<String> EMPTY_IN_BTW = Set.of("btcf:wolf_foods/low_quality", "btcf:pig_foods/low_quality",
            "btcf:pig_foods/high_quality", "btcf:herbivore_foods/high_quality");

    @Test
    void tagFilesMatchTheTagDataAndParse() throws IOException {
        JsonObject tags = manifest().getAsJsonObject("tags");
        JsonArray ids = tags.getAsJsonArray("ids");
        assertEquals(tags.get("count").getAsInt(), ids.size());
        assertEquals(276, ids.size(), "BTWTags: 260 fields plus 16 coloured dyes");
        // data/tags.json is what tools/extract_tags.py read from BTWTags
        JsonObject data;
        try (Reader r = Files.newBufferedReader(Path.of("data", "tags.json"), StandardCharsets.UTF_8)) {
            data = JsonParser.parseReader(r).getAsJsonObject();
        }
        assertEquals(ids.size(), data.getAsJsonArray("tags").size());
        Set<String> have = new HashSet<>();
        int members = 0;
        for (JsonElement idEl : ids) {
            String id = idEl.getAsString();
            have.add(id);
            JsonObject t = resource("/data/btcf/tags/items/" + id.substring("btcf:".length()) + ".json");
            JsonArray values = t.getAsJsonArray("values");
            if (values.isEmpty()) {
                // empty in BTW's own source (read from BTWTags): the mob thread may fill them
                assertTrue(EMPTY_IN_BTW.contains(id), id + " has no members");
            }
            for (JsonElement v : values) {
                String ref = v.isJsonObject() ? v.getAsJsonObject().get("id").getAsString() : v.getAsString();
                check(id, ref.startsWith("#") ? ref.substring(1) : ref);
                if (v.isJsonObject()) {
                    assertFalse(v.getAsJsonObject().get("required").getAsBoolean(), id + ": btcf entries must be optional");
                } else {
                    assertFalse(ref.startsWith("btcf:"), id + ": btcf entry without required=false");
                }
                members++;
            }
        }
        assertTrue(members > 900, "members " + members);
        // every tag a recipe names has a file
        for (String used : manifest().getAsJsonObject("btcf_tags_referenced").keySet()) {
            assertTrue(have.contains(used), "recipe names tag without file: " + used);
        }
    }

    /** Decision 4: the middle strata layer is vanilla deepslate; no recipe may name a btcf mid-strata block, and none is dropped. */
    @Test
    void noRecipeNamesAMidStrataBlock() throws IOException {
        JsonObject m = manifest();
        for (String id : m.getAsJsonObject("btcf_ids_referenced").keySet()) {
            assertFalse(id.contains("mid_strata"), id);
        }
        int skipped = 0;
        for (Map.Entry<String, JsonElement> e : m.getAsJsonObject("systems").entrySet()) {
            for (Map.Entry<String, JsonElement> sk : e.getValue().getAsJsonObject().getAsJsonObject("skipped").entrySet()) {
                if (sk.getKey().contains("mid-strata")) {
                    skipped += sk.getValue().getAsInt();
                }
            }
        }
        assertEquals(0, skipped, "every mid-strata recipe maps to a vanilla deepslate block or a btcf deepslate block");
    }
}
