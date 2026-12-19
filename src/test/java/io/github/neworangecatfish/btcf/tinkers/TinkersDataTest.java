package io.github.neworangecatfish.btcf.tinkers;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Plain checks of the Tinkers data btcf ships (no Minecraft, no Tinkers): files parse, ids line up, conditions are there. */
class TinkersDataTest {
    private static final Path RES = Path.of("").toAbsolutePath().resolve("src/main/resources");

    private static JsonObject json(String rel) throws IOException {
        try (Reader r = Files.newBufferedReader(RES.resolve(rel))) {
            return JsonParser.parseReader(r).getAsJsonObject();
        }
    }

    private static List<Path> jsonFiles(String rel) throws IOException {
        try (Stream<Path> s = Files.walk(RES.resolve(rel))) {
            return s.filter(p -> p.toString().endsWith(".json")).toList();
        }
    }

    @Test
    void everyTinkersDataFileParses() throws IOException {
        int n = 0;
        for (String dir : List.of("data/btcf/tinkering", "data/btcf_tinkers", "data/tconstruct", "assets/btcf/tinkering")) {
            for (Path p : jsonFiles(dir)) {
                try (Reader r = Files.newBufferedReader(p)) {
                    assertTrue(JsonParser.parseReader(r).isJsonObject(), p + " is not a JSON object");
                }
                n++;
            }
        }
        assertTrue(n >= 30, "expected at least 30 Tinkers files, found " + n);
    }

    @Test
    void shovelIsHeadHandleBindingNotTheMattock() throws IOException {
        JsonObject def = json("data/btcf/tinkering/tool_definitions/shovel.json");
        JsonObject partStats = null;
        for (JsonElement m : def.getAsJsonArray("modules")) {
            if (m.getAsJsonObject().get("type").getAsString().equals("tconstruct:part_stats")) partStats = m.getAsJsonObject();
        }
        assertNotNull(partStats);
        List<String> parts = new ArrayList<>();
        partStats.getAsJsonArray("parts").forEach(e -> parts.add(e.getAsString()));
        assertEquals(List.of("btcf:shovel_head", "tconstruct:tool_handle", "tconstruct:tool_binding"), parts);
        // the station layout offers the same three parts
        JsonArray slots = json("data/btcf/tinkering/station_layouts/shovel.json").getAsJsonArray("input_slots");
        assertEquals(3, slots.size());
        assertEquals("btcf:shovel_head", slots.get(0).getAsJsonObject().getAsJsonObject("filter").get("item").getAsString());
    }

    @Test
    void bloodMaterialKeepsTheOldBloodToolNumbers() throws IOException {
        JsonObject head = json("data/btcf/tinkering/materials/stats/nm_blood.json").getAsJsonObject("stats").getAsJsonObject("tconstruct:head");
        assertEquals(1200, head.get("durability").getAsInt());
        assertEquals(8.0, head.get("mining_speed").getAsDouble());
        assertEquals(3.0, head.get("melee_attack").getAsDouble());
        assertEquals("minecraft:diamond", head.get("mining_tier").getAsString(), "level 3");
        JsonObject recipe = json("data/btcf_tinkers/recipes/materials/nm_blood_ingot.json");
        assertEquals("btcf:nm_blood", recipe.get("material").getAsString());
        assertEquals("btcf:nm_blood_ingot", recipe.getAsJsonObject("ingredient").get("item").getAsString());
    }

    @Test
    void dragonBoneIsBetterThanBoneAndOnlyWithIceAndFire() throws IOException {
        JsonObject head = json("data/btcf/tinkering/materials/stats/dragon_bone.json").getAsJsonObject("stats").getAsJsonObject("tconstruct:head");
        // bone (Tinkers 3.12.1): 100 durability, 1.25 attack, 2.5 speed, stone tier
        assertTrue(head.get("durability").getAsInt() > 100 && head.get("durability").getAsInt() <= 200);
        assertTrue(head.get("melee_attack").getAsDouble() > 1.25 && head.get("melee_attack").getAsDouble() <= 2.5);
        for (String f : List.of("data/btcf/tinkering/materials/definition/dragon_bone.json", "data/btcf/tinkering/materials/stats/dragon_bone.json",
                "data/btcf/tinkering/materials/traits/dragon_bone.json")) {
            assertEquals("iceandfire", json(f).getAsJsonObject("condition").get("modid").getAsString(), f);
        }
        assertTrue(json("data/btcf_tinkers/recipes/materials/dragon_bone.json").toString().contains("iceandfire"));
        assertEquals("iceandfire", json("data/btcf/recipes/dragon_bone_club.json").getAsJsonArray("conditions").get(0).getAsJsonObject().get("modid").getAsString());
    }

    @Test
    void everyTinkersRecipeIsConditionedOnTheMod() throws IOException {
        for (Path p : jsonFiles("data/btcf_tinkers/recipes")) {
            JsonArray cond = JsonParser.parseReader(Files.newBufferedReader(p)).getAsJsonObject().getAsJsonArray("conditions");
            assertNotNull(cond, p + " has no conditions");
            boolean tc = false;
            for (JsonElement c : cond) {
                JsonObject o = c.getAsJsonObject();
                if (o.get("type").getAsString().equals("forge:mod_loaded") && o.get("modid").getAsString().equals("tconstruct")) tc = true;
            }
            assertTrue(tc, p + " needs forge:mod_loaded tconstruct");
        }
    }

    @Test
    void shovelItemsInTagsAreOptionalSoBtcfAloneLoads() throws IOException {
        for (Path p : jsonFiles("data/tconstruct/tags")) {
            for (JsonElement v : JsonParser.parseReader(Files.newBufferedReader(p)).getAsJsonObject().getAsJsonArray("values")) {
                String s = v.isJsonObject() ? v.getAsJsonObject().get("id").getAsString() : v.getAsString();
                if (s.startsWith("btcf:") || s.startsWith("#tconstruct:casts/")) {
                    assertTrue(v.isJsonObject() && !v.getAsJsonObject().get("required").getAsBoolean(), p + " entry " + s + " must be required:false");
                }
            }
        }
    }

    @Test
    void everyNewTextureIsInTheAssetsRegister() throws IOException {
        String register = Files.readString(Path.of("").toAbsolutePath().resolve("docs/assets-register.tsv"));
        for (String t : List.of("item/tool/shovel/head.png", "item/tool/shovel/head_broken.png", "gui/tinker_pattern/shovel_head.png",
                "item/cast/shovel_head.png", "item/sand_cast/shovel_head.png", "item/red_sand_cast/shovel_head.png", "item/dragon_bone_club.png")) {
            assertTrue(Files.exists(RES.resolve("assets/btcf/textures/" + t)), t + " missing");
            assertTrue(register.contains("assets/btcf/textures/" + t), t + " is not in docs/assets-register.tsv");
        }
    }
}
