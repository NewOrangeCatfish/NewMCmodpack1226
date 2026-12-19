package io.github.neworangecatfish.btcf.fx;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class FxAssetFilesTest {
    private JsonObject sounds() throws Exception {
        try (var in = getClass().getResourceAsStream("/assets/btcf_fx/sounds.json")) {
            assertNotNull(in, "sounds.json");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void everyFxSoundHasAFile() throws Exception {
        JsonObject root = sounds();
        assertTrue(root.size() >= 25, "25 events");
        int files = 0;
        for (var e : root.entrySet()) {
            for (JsonElement s : e.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
                String name = s.getAsString();
                assertTrue(name.startsWith("btcf_fx:"), name);
                String path = "/assets/btcf_fx/sounds/" + name.substring("btcf_fx:".length()) + ".ogg";
                assertNotNull(getClass().getResource(path), "missing " + path);
                files++;
            }
        }
        assertEquals(92, files, "92 BTW CE files");
    }

    @Test
    void everyFxSoundEventIsInTheJson() throws Exception {
        JsonObject root = sounds();
        for (String id : new String[] {"misc.gloom.bite", "misc.soul.scream", "misc.soul.spread"}) {
            assertTrue(root.has(id), id);
        }
    }

    @Test
    void milkPuddleAssetsExist() {
        for (String n : new String[] {"/assets/btcf/textures/block/milk.png", "/assets/btcf/textures/block/chocolate_milk.png",
                "/assets/btcf/blockstates/milk_puddle.json", "/assets/btcf/blockstates/chocolate_milk_puddle.json",
                "/assets/btcf/models/block/milk_puddle.json", "/assets/btcf/models/block/chocolate_milk_puddle.json"}) {
            assertNotNull(getClass().getResource(n), n);
        }
    }
}
