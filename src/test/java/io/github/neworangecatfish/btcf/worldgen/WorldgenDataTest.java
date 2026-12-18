package io.github.neworangecatfish.btcf.worldgen;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.BtcfInfo;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Checks the worldgen JSON files against each other and against the Java constants, without starting Minecraft. */
class WorldgenDataTest {
    private static JsonObject json(String path) throws IOException {
        try (InputStream in = WorldgenDataTest.class.getResourceAsStream("/" + path)) {
            assertNotNull(in, path + " missing from classpath");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static boolean exists(String path) {
        return WorldgenDataTest.class.getResource("/" + path) != null;
    }

    private static String local(String id) {
        String prefix = BtcfInfo.MOD_ID + ":";
        assertTrue(id.startsWith(prefix), id + " is not a " + BtcfInfo.MOD_ID + " id");
        return id.substring(prefix.length());
    }

    @Test
    void strataConfigMatchesJavaConstants() throws IOException {
        JsonObject cfg = json("data/btcf/worldgen/configured_feature/strata_deep.json").getAsJsonObject("config");
        assertEquals(StrataLayers.DEEP_TOP_Y, cfg.get("top_y").getAsInt());
        assertEquals(StrataLayers.DEEP_TOP_RANDOM, cfg.get("top_random").getAsInt());
        JsonArray rules = cfg.getAsJsonArray("rules");
        assertEquals(WorldgenIds.DEEP_ORES.size() + 1, rules.size(), "one rule per ore plus the stone rule");
        // Ore rules first, in the same order as the Java list, plain stone last.
        for (int i = 0; i < WorldgenIds.DEEP_ORES.size(); i++) {
            String ore = WorldgenIds.DEEP_ORES.get(i);
            JsonObject rule = rules.get(i).getAsJsonObject();
            assertEquals(WorldgenIds.deepOre(ore).toString(), rule.getAsJsonObject("to").get("Name").getAsString());
            JsonArray from = rule.getAsJsonArray("from");
            assertEquals("minecraft:" + ore + "_ore", from.get(0).getAsString());
            assertEquals("minecraft:deepslate_" + ore + "_ore", from.get(1).getAsString());
        }
        JsonObject last = rules.get(rules.size() - 1).getAsJsonObject();
        assertEquals("#minecraft:base_stone_overworld", last.get("from").getAsString());
        assertEquals(WorldgenIds.DEEP_STRATA_STONE.toString(), last.getAsJsonObject("to").get("Name").getAsString());
    }

    @Test
    void everyDeepStrataBlockHasItsAssetsLootAndName() throws IOException {
        JsonObject lang = json("assets/btcf/lang/en_us.json");
        java.util.List<String> names = new java.util.ArrayList<>();
        names.add("deep_strata_stone");
        for (String ore : WorldgenIds.DEEP_ORES) names.add("deep_strata_" + ore + "_ore");
        for (String n : names) {
            assertTrue(exists("assets/btcf/blockstates/" + n + ".json"), n + " blockstate");
            assertTrue(exists("assets/btcf/models/block/" + n + ".json"), n + " block model");
            assertTrue(exists("assets/btcf/models/item/" + n + ".json"), n + " item model");
            assertTrue(exists("assets/btcf/textures/block/" + n + ".png"), n + " texture");
            assertTrue(exists("data/btcf/loot_tables/blocks/" + n + ".json"), n + " loot table");
            assertTrue(lang.has("block.btcf." + n), n + " lang key");
            JsonArray pick = json("data/minecraft/tags/blocks/mineable/pickaxe.json").getAsJsonArray("values");
            assertTrue(pick.contains(new com.google.gson.JsonPrimitive("btcf:" + n)), n + " is mineable with a pickaxe");
        }
    }

    @Test
    void everyBiomeModifierPointsAtAnExistingPlacedFeatureAndEveryPlacedFeatureAtAConfiguredOne() throws IOException {
        String[] modifiers = {"add_strata", "add_exposed_diamond", "add_deep_brown_mushrooms"};
        for (String m : modifiers) {
            JsonObject mod = json("data/btcf/forge/biome_modifier/" + m + ".json");
            assertEquals("forge:add_features", mod.get("type").getAsString());
            JsonArray features = mod.getAsJsonArray("features");
            assertFalse(features.isEmpty());
            for (JsonElement f : features) {
                String placed = "data/btcf/worldgen/placed_feature/" + local(f.getAsString()) + ".json";
                assertTrue(exists(placed), m + " points at missing " + placed);
                String configured = json(placed).get("feature").getAsString();
                assertTrue(exists("data/btcf/worldgen/configured_feature/" + local(configured) + ".json"),
                        placed + " points at missing configured feature " + configured);
            }
        }
    }

    @Test
    void featureTypesAreOursAndRegistered() throws IOException {
        assertEquals(WorldgenIds.STRATA_FEATURE.toString(),
                json("data/btcf/worldgen/configured_feature/strata_deep.json").get("type").getAsString());
        assertEquals(WorldgenIds.EXPOSED_ORE_FEATURE.toString(),
                json("data/btcf/worldgen/configured_feature/diamond_exposed.json").get("type").getAsString());
    }

    /** BTW CE: second diamond vein, size 7, 1 attempt per chunk, y 10 to 13 above the world bottom (data/worldgen.json ores). */
    @Test
    void exposedDiamondMatchesBtwNumbers() throws IOException {
        JsonObject worldgen = json("data/btcf/worldgen/configured_feature/diamond_exposed.json").getAsJsonObject("config");
        assertEquals(7, worldgen.get("size").getAsInt());
        JsonObject placed = json("data/btcf/worldgen/placed_feature/diamond_exposed.json");
        int count = 0;
        int lo = Integer.MIN_VALUE;
        int hi = Integer.MIN_VALUE;
        for (JsonElement e : placed.getAsJsonArray("placement")) {
            JsonObject p = e.getAsJsonObject();
            if (p.get("type").getAsString().equals("minecraft:count")) count = p.get("count").getAsInt();
            if (p.get("type").getAsString().equals("minecraft:height_range")) {
                JsonObject h = p.getAsJsonObject("height");
                lo = h.getAsJsonObject("min_inclusive").get("absolute").getAsInt();
                hi = h.getAsJsonObject("max_inclusive").get("absolute").getAsInt();
            }
        }
        assertEquals(1, count);
        assertEquals(StrataLayers.WORLD_BOTTOM + 10, lo);
        assertEquals(StrataLayers.WORLD_BOTTOM + 13, hi);
    }

    /** data/worldgen.json says BTW's repo-level numbers; make sure the committed data file still has the rows this port reads. */
    @Test
    void sourceDataFileHasTheRowsThePortReads() throws IOException {
        // data/worldgen.json is not on the classpath; read it from the repository root (tests run with the project dir as cwd).
        java.nio.file.Path p = java.nio.file.Path.of("data", "worldgen.json");
        assertTrue(java.nio.file.Files.exists(p), "data/worldgen.json not found from " + java.nio.file.Path.of("").toAbsolutePath());
        JsonObject root = JsonParser.parseString(java.nio.file.Files.readString(p)).getAsJsonObject();
        boolean exposed = false;
        for (JsonElement e : root.getAsJsonArray("ores")) {
            JsonObject o = e.getAsJsonObject();
            if (o.has("air_exposure_ratio") && o.get("air_exposure_ratio").getAsDouble() == 1.0) {
                exposed = true;
                assertEquals(7, o.get("vein_size").getAsInt());
                assertEquals(10, o.get("y_min").getAsInt());
                assertEquals(14, o.get("y_max_exclusive").getAsInt());
            }
        }
        assertTrue(exposed, "no exposed-diamond row in data/worldgen.json");
        JsonObject strata = root.getAsJsonObject("terrain").getAsJsonObject("strata");
        assertTrue(strata.get("rule").getAsString().contains("24+rand(2)"));
        assertEquals(StrataLayers.BTW_DEEP_TOP_ABOVE_BOTTOM, 24);
    }
}
