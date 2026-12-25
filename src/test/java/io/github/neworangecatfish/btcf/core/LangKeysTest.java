package io.github.neworangecatfish.btcf.core;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyModes;
import io.github.neworangecatfish.btcf.core.status.StatusLadders;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Every status level and difficulty mode used by the M1 code has a name in the English lang file. */
class LangKeysTest {
    private static JsonObject lang() {
        var in = LangKeysTest.class.getResourceAsStream("/assets/btcf/lang/en_us.json");
        assertNotNull(in, "lang file present");
        return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void everyStatusLevelHasAName() {
        JsonObject l = lang();
        for (var d : StatusLadders.defs()) {
            assertTrue(l.has(d.langKey()), "missing " + d.langKey());
        }
    }

    @Test
    void everyDifficultyModeHasAName() {
        JsonObject l = lang();
        for (DifficultyMode m : DifficultyModes.get().all()) {
            assertTrue(l.has("difficulty.btw." + m.path() + ".name"), "missing name for " + m.id());
        }
    }

    @Test
    void messagesAndDeathKeysExist() {
        JsonObject l = lang();
        for (String k : new String[] {"message.death.newSpawn", "message.death.newSpawnNearPlayers", "message.death.oldSpawn",
                "death.attack.btcf_gloom", "chat.type.global", "commands.difficulty.current", "commands.difficulty.set",
                "commands.difficulty.unknown", "command.serverLoc.current"}) {
            assertTrue(l.has(k), "missing " + k);
        }
    }
}
