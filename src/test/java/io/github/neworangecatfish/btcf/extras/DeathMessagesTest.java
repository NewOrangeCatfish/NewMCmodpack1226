package io.github.neworangecatfish.btcf.extras;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Every BTW death message has a damage type file and a lang string (BTW: fcGroth, fcGrothSpores, fcPumpkin, fcMelon, fcSaw). */
class DeathMessagesTest {
    private static JsonObject json(String path) throws IOException {
        try (var in = DeathMessagesTest.class.getResourceAsStream(path)) {
            assertTrue(in != null, path + " exists");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void groth_pumpkin_and_melon_deaths_have_messages() throws IOException {
        JsonObject lang = json("/assets/btcf/lang/en_us.json");
        String[][] expected = {
                {"groth", "%1$s became one with the Groth"},
                {"groth_spores", "%1$s succumbed to the Groth menace"},
                {"pumpkin", "%1$s took wearing a pumpkin a bit too far"},
                {"melon", "%1$s was smothered in melons"},
        };
        for (String[] e : expected) {
            JsonObject type = json("/data/btcf/damage_type/" + e[0] + ".json");
            assertEquals("btcf_" + e[0], type.get("message_id").getAsString());
            assertEquals(e[1], lang.get("death.attack.btcf_" + e[0]).getAsString());
        }
    }

    @Test
    void mill_placement_messages_exist() throws IOException {
        JsonObject lang = json("/assets/btcf/lang/en_us.json");
        // MillItem builds message.btcf.mill.<kind>.<key>; the water wheel never asks for a vertical axle
        for (String kind : new String[] {"wind", "water", "vertical_wind"}) {
            for (String k : new String[] {"not_enough_room", "already_there"}) {
                assertTrue(lang.has("message.btcf.mill." + kind + "." + k), kind + "." + k);
            }
        }
        for (String kind : new String[] {"wind", "vertical_wind"}) {
            assertTrue(lang.has("message.btcf.mill." + kind + ".needs_vertical_axle"), kind + ".needs_vertical_axle");
        }
    }
}
