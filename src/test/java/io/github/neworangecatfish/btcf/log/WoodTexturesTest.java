package io.github.neworangecatfish.btcf.log;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Owner playtest 2: an oak log showed the spruce texture. Every wood of the chewing system has to use ITS OWN textures, and no
 * two woods may share a texture file, a model texture or a bark item picture.
 */
class WoodTexturesTest {
    private static byte[] read(String path) throws Exception {
        try (InputStream in = WoodTexturesTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing resource " + path);
            return in.readAllBytes();
        }
    }

    private static JsonObject json(String path) throws Exception {
        try (InputStream in = WoodTexturesTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing resource " + path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static String sha(String path) throws Exception {
        return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(read(path)));
    }

    @Test
    void everyWoodHasItsOwnDistinctTextures() throws Exception {
        for (String kind : new String[] {"block/%s_stump", "block/%s_stump_top", "block/%s_chipped_log", "item/%s_bark"}) {
            Map<String, String> seen = new HashMap<>();
            for (String w : LogChewing.ALL_WOODS) {
                String h = sha("/assets/btcf/textures/" + String.format(kind, w) + ".png");
                String other = seen.put(h, w);
                assertTrue(other == null, kind + ": " + w + " has the same picture as " + other);
            }
        }
    }

    @Test
    void chewedLogStumpAndSpikeModelsPointAtTheirOwnWood() throws Exception {
        for (String w : LogChewing.ALL_WOODS) {
            for (String m : new String[] {"%s_chewed_log", "%s_chewed_log_d0", "%s_chewed_log_d1_oo", "%s_chewed_log_d2_np", "%s_chewed_log_d3_no"}) {
                JsonObject tex = json("/assets/btcf/models/block/" + String.format(m, w) + ".json").getAsJsonObject("textures");
                for (var e : tex.entrySet()) {
                    String t = e.getValue().getAsString();
                    assertTrue(t.startsWith("btcf:block/" + w + "_"), w + " model " + m + " uses " + t);
                    read("/assets/btcf/textures/" + t.substring("btcf:".length()) + ".png");
                }
            }
            JsonObject spike = json("/assets/btcf/models/block/" + w + "_log_spike_model.json").getAsJsonObject("textures");
            for (var e : spike.entrySet()) assertTrue(e.getValue().getAsString().startsWith("btcf:block/" + w + "_"), w + " spike uses " + e.getValue());
            // the blockstates reference only models of the same wood
            String states = new String(read("/assets/btcf/blockstates/" + w + "_chewed_log.json"), StandardCharsets.UTF_8);
            for (String other : LogChewing.ALL_WOODS) {
                if (other.equals(w) || w.contains(other) || other.contains(w)) continue; // oak / dark_oak share a substring
                assertFalse(states.contains("btcf:block/" + other + "_"), w + " chewed log blockstate mentions " + other);
            }
            assertEquals("btcf:block/" + w + "_stump", json("/assets/btcf/models/block/" + w + "_stump.json").getAsJsonObject("textures").get("side").getAsString());
        }
    }

    @Test
    void everyModernWoodHasLootLangAndBark() throws Exception {
        JsonObject lang = json("/assets/btcf/lang/en_us.json");
        for (String w : LogChewing.MODERN_WOODS) {
            for (String n : new String[] {w + "_chewed_log", w + "_log_spike", w + "_stump"}) {
                json("/data/btcf/loot_tables/blocks/" + n + ".json");
                assertNotNull(lang.get("block.btcf." + n), "lang block " + n);
            }
            assertNotNull(lang.get("item.btcf." + w + "_bark"), "lang bark " + w);
            json("/assets/btcf/models/item/" + w + "_bark.json");
            json("/data/minecraft/loot_tables/blocks/" + w + "_log.json");
            json("/data/btcf/recipes/modern_" + w + "_saw_planks.json");
            json("/data/btcf/recipes/modern_" + w + "_chop_planks.json");
            assertTrue(read("/data/minecraft/recipes/" + w + "_planks.json").length > 0);
        }
        for (String w : LogChewing.NO_BARK_WOODS) {
            json("/data/btcf/recipes/modern_" + w + "_saw_planks.json");
            assertTrue(new String(read("/data/minecraft/recipes/" + w + "_planks.json"), StandardCharsets.UTF_8).contains("forge:false"), w + " planks recipe must be off");
        }
    }

    @Test
    void clayLooksLikeBtwDirtyClayAndPumpkinsNeedAnAxe() throws Exception {
        assertEquals("btcf:block/clay_ore", json("/assets/minecraft/models/block/clay.json").getAsJsonObject("textures").get("all").getAsString());
        read("/assets/btcf/textures/block/clay_ore.png");
        for (String p : new String[] {"/data/minecraft/loot_tables/blocks/pumpkin.json", "/data/btcf/loot_tables/blocks/fresh_pumpkin.json",
                "/data/btcf/loot_tables/blocks/carved_pumpkin.json"}) {
            assertTrue(new String(read(p), StandardCharsets.UTF_8).contains("btcf:correct_tool"), p + " must need the right tool");
        }
    }
}
