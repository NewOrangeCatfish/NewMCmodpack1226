package io.github.neworangecatfish.btcf.advancement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Checks the generated advancement files against data/achievements.json and against each other (no game needed). */
class AdvancementDataTest {
    private static final Path ADV = Path.of("src/main/resources/data/btcf/advancements");
    private static final Path LANG = Path.of("src/main/resources/assets/btcf/lang/en_us.json");
    private static final Map<String, Integer> TABS = Map.of(
            "getting_started", 47, "iron_age", 45, "automation", 31, "end_game", 11, "extras", 16);
    private static final Set<String> KNOWN_TRIGGERS = Set.of("btcf:event", "btcf:item_obtained", "minecraft:impossible");

    private static JsonObject read(Path p) throws IOException {
        return JsonParser.parseString(Files.readString(p)).getAsJsonObject();
    }

    private static Map<String, JsonObject> all() throws IOException {
        Map<String, JsonObject> m = new HashMap<>();
        try (Stream<Path> s = Files.walk(ADV)) {
            for (Path p : s.filter(f -> f.toString().endsWith(".json")).collect(Collectors.toList())) {
                String rel = ADV.relativize(p).toString().replace('\\', '/');
                m.put("btcf:" + rel.substring(0, rel.length() - 5), read(p));
            }
        }
        return m;
    }

    @Test
    void tabCountsMatchAchievementData() throws IOException {
        JsonObject data = read(Path.of("data/achievements.json"));
        assertEquals(150, data.get("registered_count").getAsInt());
        Map<String, JsonObject> adv = all();
        for (var e : TABS.entrySet()) {
            long n = adv.keySet().stream().filter(id -> id.startsWith("btcf:" + e.getKey() + "/") && !id.endsWith("/root")).count();
            assertEquals(e.getValue().longValue(), n, "advancements in tab " + e.getKey());
            assertTrue(adv.containsKey("btcf:" + e.getKey() + "/root"), "root of " + e.getKey());
        }
        assertEquals(155, adv.size());
        Set<String> dataIds = new HashSet<>();
        data.getAsJsonArray("achievements").forEach(a -> {
            JsonObject o = a.getAsJsonObject();
            dataIds.add("btcf:" + o.get("tab").getAsString() + "/" + o.get("id").getAsString());
        });
        Set<String> generated = adv.keySet().stream().filter(id -> !id.endsWith("/root")).collect(Collectors.toSet());
        assertEquals(dataIds, generated);
    }

    @Test
    void parentsRequiresAndTriggersAreValid() throws IOException {
        Map<String, JsonObject> adv = all();
        for (var e : adv.entrySet()) {
            JsonObject a = e.getValue();
            String id = e.getKey();
            if (id.endsWith("/root")) {
                assertFalse(a.has("parent"), id + " is a tab root");
                assertTrue(a.getAsJsonObject("display").has("background"), id + " root has a background");
            } else {
                String parent = a.get("parent").getAsString();
                assertTrue(adv.containsKey(parent), id + " parent " + parent + " exists");
                assertEquals(id.substring(0, id.indexOf('/')), parent.substring(0, parent.indexOf('/')), id + " parent in the same tab");
            }
            for (var c : a.getAsJsonObject("criteria").entrySet()) {
                JsonObject crit = c.getValue().getAsJsonObject();
                assertTrue(KNOWN_TRIGGERS.contains(crit.get("trigger").getAsString()), id + " trigger");
                if (crit.has("conditions") && crit.getAsJsonObject("conditions").has("requires")) {
                    crit.getAsJsonObject("conditions").getAsJsonArray("requires").forEach(r ->
                            assertTrue(adv.containsKey(r.getAsString()), id + " requires " + r + " exists"));
                }
            }
            assertEquals(1, a.getAsJsonArray("requirements").size());
        }
    }

    @Test
    void noParentCycles() throws IOException {
        Map<String, JsonObject> adv = all();
        for (String start : adv.keySet()) {
            String cur = start;
            int steps = 0;
            while (adv.get(cur).has("parent")) {
                cur = adv.get(cur).get("parent").getAsString();
                assertTrue(++steps < 200, "cycle at " + start);
            }
            assertTrue(cur.endsWith("/root"), start + " reaches its tab root");
        }
    }

    @Test
    void everyTitleAndDescriptionHasALangEntry() throws IOException {
        JsonObject lang = read(LANG);
        for (var e : all().entrySet()) {
            JsonObject d = e.getValue().getAsJsonObject("display");
            for (String k : List.of("title", "description")) {
                String key = d.getAsJsonObject(k).get("translate").getAsString();
                assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(), e.getKey() + " lang " + key);
            }
        }
    }

    @Test
    void secretAchievementsAreHiddenAndCountsMatch() throws IOException {
        long hidden = all().entrySet().stream().filter(e -> !e.getKey().endsWith("/root"))
                .filter(e -> e.getValue().getAsJsonObject("display").get("hidden").getAsBoolean()).count();
        assertEquals(12, hidden, "12 hidden achievements in BTW data");
        // a tab root is a hidden helper node that is never done, so the screen draws no box for it
        for (var e : all().entrySet()) {
            if (e.getKey().endsWith("/root")) {
                assertTrue(e.getValue().getAsJsonObject("display").get("hidden").getAsBoolean(), e.getKey() + " root is hidden");
                assertEquals("minecraft:impossible", e.getValue().getAsJsonObject("criteria").getAsJsonObject("never").get("trigger").getAsString());
            }
        }
    }
}
