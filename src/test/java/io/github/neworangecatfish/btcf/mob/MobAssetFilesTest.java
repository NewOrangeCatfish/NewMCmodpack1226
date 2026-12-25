package io.github.neworangecatfish.btcf.mob;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class MobAssetFilesTest {
    @Test
    void everySoundInTheMobSoundsJsonHasAFile() throws Exception {
        JsonObject root;
        try (var in = getClass().getResourceAsStream("/assets/btcf_mobs/sounds.json")) {
            assertNotNull(in, "sounds.json");
            root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        assertEquals(9, root.size(), "squid 3, witch 5, priest level 1 events");
        int files = 0;
        for (var e : root.entrySet()) {
            for (JsonElement s : e.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
                String name = s.getAsJsonObject().get("name").getAsString();
                // minecraft: names point at the vanilla sound, which is not stored here (tools/vanilla_refs.py)
                if (!name.startsWith("minecraft:")) {
                    assertTrue(name.startsWith("btcf_mobs:"), name);
                    String path = "/assets/btcf_mobs/sounds/" + name.substring("btcf_mobs:".length()) + ".ogg";
                    assertNotNull(getClass().getResource(path), "missing " + path);
                }
                files++;
            }
        }
        assertEquals(31, files);
    }

    @Test
    void villagerAndWolfSkinsExist() {
        for (String p : new String[] {"villager/priest_leveled_eyes", "dire_wolf/beast", "dire_wolf/beast_eyes", "jungle_spider/jungle_spider"}) {
            assertNotNull(getClass().getResource("/assets/btcf/textures/entity/" + p + ".png"), p);
        }
    }
}
