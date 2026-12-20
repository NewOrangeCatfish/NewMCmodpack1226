package io.github.neworangecatfish.btcf.techtree;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The locked-recipe tooltip data (written by tools/gen_tech_hints.py) names real eras and covers the gated items. */
class TechHintsFileTest {
    private static JsonObject hints() throws Exception {
        Path p = Path.of(System.getProperty("user.dir"), "src", "main", "resources", "assets", "btcf", "techtree_hints.json");
        return JsonParser.parseString(Files.readString(p)).getAsJsonObject();
    }

    @Test
    void gatedItemsHaveAHintWithAKnownEra() throws Exception {
        JsonObject h = hints();
        assertTrue(h.size() >= 15, "got " + h.size());
        Set<String> eras = Set.of("T1", "T2", "T3", "T4", "T5");
        for (var e : h.entrySet()) {
            assertTrue(eras.contains(e.getValue().getAsJsonObject().get("era").getAsString()), e.getKey());
        }
        assertEquals("T3", h.getAsJsonObject("btcf:gloom_lamp").get("era").getAsString());
        assertEquals("T2", h.getAsJsonObject("create:steam_engine").get("era").getAsString());
        assertEquals("btcf:energy_core_blueprint", h.getAsJsonObject("mekanism:metallurgic_infuser").getAsJsonArray("needs").get(0).getAsString());
    }

    @Test
    void everyEraHasItsLangLines() throws Exception {
        String lang = Files.readString(Path.of(System.getProperty("user.dir"), "src", "main", "resources", "assets", "btcf", "lang", "en_us.json"));
        for (String era : new String[] {"T1", "T2", "T3", "T4", "T5"}) {
            assertTrue(lang.contains("\"tooltip.btcf.era." + era + "\""), era);
            assertTrue(lang.contains("\"tooltip.btcf.era." + era + ".opens\""), era + " opens");
        }
    }
}
