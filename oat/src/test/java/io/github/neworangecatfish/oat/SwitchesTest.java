package io.github.neworangecatfish.oat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.neworangecatfish.oat.base.OatMixinPlugin;
import io.github.neworangecatfish.oat.base.Samples;
import io.github.neworangecatfish.oat.base.Switches;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SwitchesTest {
    private static final Map<String, Map<String, String>> DECLARED = Map.of("mobs", Map.of("collision", "canary, radium", "goals", ""));

    private static Switches switches(Properties user, Set<String> installed, Set<String> off) {
        return new Switches(DECLARED, user, installed::contains, off);
    }

    private static Properties set(String key, String value) {
        Properties p = new Properties();
        p.setProperty(key, value);
        return p;
    }

    @Test
    void everythingIsOnByDefault() {
        Switches s = switches(new Properties(), Set.of(), Set.of());
        assertTrue(s.enabled("mobs.collision"));
        assertTrue(s.enabled("mobs.goals"));
        assertEquals("not declared", s.reasonOff("mobs.nothing"));
    }

    @Test
    void anotherModThatDoesTheJobSwitchesAFixOff() {
        Switches s = switches(new Properties(), Set.of("radium"), Set.of());
        assertEquals("'radium' is installed and does this job", s.reasonOff("mobs.collision"));
        assertNull(s.reasonOff("mobs.goals"));
    }

    @Test
    void configPartAndStartSwitchesWork() {
        assertEquals("off in the config", switches(set("mobs.goals", "false"), Set.of(), Set.of()).reasonOff("mobs.goals"));
        assertEquals("part 'mobs' is off in the config", switches(set("mobs", "FALSE "), Set.of(), Set.of()).reasonOff("mobs.goals"));
        for (String off : List.of("all", "mobs", "mobs.goals")) {
            assertEquals("switched off for this start", switches(new Properties(), Set.of(), Set.of(off)).reasonOff("mobs.goals"));
        }
    }

    @Test
    void missingLinesListEverySwitchNotInTheFile() {
        List<String> lines = switches(set("mobs.goals", "false"), Set.of(), Set.of()).missingLines();
        assertTrue(lines.contains("mobs=true"));
        assertTrue(lines.contains("mobs.collision=true"));
        assertTrue(lines.stream().noneMatch(l -> l.startsWith("mobs.goals")));
    }

    @Test
    void everyMixinInTheConfigsHasASwitch() throws Exception {
        Switches real = new Switches(Switches.declarations(), new Properties(), id -> false, Set.of());
        for (String part : Switches.PARTS) {
            var in = getClass().getResourceAsStream("/oat." + part + ".mixins.json");
            JsonObject config = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (String side : List.of("mixins", "client", "server")) {
                if (!config.has(side)) {
                    continue;
                }
                for (JsonElement name : config.getAsJsonArray(side)) {
                    String key = OatMixinPlugin.keyOf(config.get("package").getAsString() + "." + name.getAsString());
                    assertTrue(key != null && key.startsWith(part + ".") && real.declared(key),
                            name.getAsString() + " in oat." + part + ".mixins.json has no switch in oat/switches/" + part + ".properties");
                }
            }
        }
    }

    @Test
    void addedLinesNeverJoinTheUsersLastLine(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("oat.properties");
        Files.writeString(file, "mobs.goals=false"); // saved by an editor that adds no line break at the end
        Switches.append(file, "# more\nmobs.collision=true\n");
        Properties p = new Properties();
        try (var in = Files.newBufferedReader(file)) {
            p.load(in);
        }
        assertEquals("false", p.getProperty("mobs.goals"));
        assertEquals("true", p.getProperty("mobs.collision"));
    }

    @Test
    void samplesKeepTheLastValuesOnly() {
        Samples s = new Samples(3);
        for (long v : new long[] {100, 1, 2, 3}) {
            s.add(v);
        }
        assertEquals(3, s.summary().count());
        assertEquals(2.0, s.summary().avg(), 1e-9);
        assertEquals(3, s.summary().max());
    }
}
