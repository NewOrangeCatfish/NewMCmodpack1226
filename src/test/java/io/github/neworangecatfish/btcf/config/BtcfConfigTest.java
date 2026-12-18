package io.github.neworangecatfish.btcf.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraftforge.common.ForgeConfigSpec;
import org.junit.jupiter.api.Test;

/** Every option in data/player-systems.json (config_options) exists in the Forge specs with BTW's default. */
class BtcfConfigTest {
    @Test
    void allFourteenOptionsExistWithBtwDefaults() throws IOException {
        JsonObject data = JsonParser.parseString(Files.readString(Path.of("data/player-systems.json"))).getAsJsonObject();
        var options = data.getAsJsonArray("config_options");
        assertEquals(14, options.size(), "BTW has 14 config options");
        for (var el : options) {
            JsonObject o = el.getAsJsonObject();
            String key = o.get("key").getAsString();
            ForgeConfigSpec spec = switch (key.substring(0, key.indexOf('.'))) {
                case "general" -> BtcfConfig.COMMON_SPEC;
                case "client" -> BtcfConfig.CLIENT_SPEC;
                case "server" -> BtcfConfig.SERVER_SPEC;
                default -> throw new AssertionError("unknown section in " + key);
            };
            Object v = spec.getValues().get(key);
            assertNotNull(v, "option " + key + " is defined");
            ForgeConfigSpec.ConfigValue<?> cv = (ForgeConfigSpec.ConfigValue<?>) v;
            Object def = o.get("type").getAsString().equals("boolean") ? (Object) o.get("default").getAsBoolean()
                    : (Object) o.get("default").getAsInt();
            assertEquals(def, cv.getDefault(), "default of " + key);
        }
    }

    @Test
    void gettersFallBackToDefaultsBeforeTheConfigIsLoaded() {
        assertTrue(BtcfConfig.hardcoreBuoy());
        assertEquals(3, BtcfConfig.nauseaStrength());
        assertEquals(128, BtcfConfig.localChatRange());
        assertEquals(4, BtcfConfig.maxPlayersPerHardcoreSpawnLocation());
    }
}
