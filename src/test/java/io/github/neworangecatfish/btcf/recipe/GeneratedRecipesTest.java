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
        assertEquals(17, systems.size(), "number of systems");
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
        assertTrue(generatedTotal > 1400, "expected over 1400 recipes, got " + generatedTotal);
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
                assertEquals(wrapped ? "btcf:conditional" : type, actualType, id);
                if (type.startsWith("btcf:")) {
                    assertTrue(orders.add(r.get("order").getAsInt()), id + ": duplicate order");
                    checkCustom(type, id, r);
                } else if (wrapped) {
                    assertTrue(r.has("condition") && r.has("must_be") && r.has("recipe"), id);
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
        assertTrue(checked > 1400);
    }

    private static void checkVanillaGrid(String id, JsonObject r) {
        assertTrue(r.has("result"), id);
        if (r.get("type").getAsString().equals("minecraft:crafting_shaped")) {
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
    void deferredCustomClassesAreListed() throws IOException {
        JsonArray d = manifest().getAsJsonArray("deferred_custom_classes");
        assertTrue(d.size() >= 5, "custom recipe classes must be listed, not dropped silently");
        List<String> names = new java.util.ArrayList<>();
        d.forEach(x -> names.add(x.getAsJsonObject().get("class").getAsString()));
        assertTrue(names.contains("KnittingRecipe") && names.contains("FishingRodBaitingRecipe"));
    }
}
