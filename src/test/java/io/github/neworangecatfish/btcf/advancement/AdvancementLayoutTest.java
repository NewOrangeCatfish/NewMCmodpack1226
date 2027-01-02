package io.github.neworangecatfish.btcf.advancement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.client.AdvancementTabs;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** The BTW layout files (tools/gen_advancement_layout.py) against the advancement JSON and BTW's own positions. */
class AdvancementLayoutTest {
    private static final Path LAYOUT = Path.of("src/main/resources/data/btcf/advancement_layout.json");
    private static final Path LINKS = Path.of("src/main/resources/assets/btcf/advancement_links.json");
    private static final Path[] DIRS = {Path.of("src/main/resources/data/btcf/advancements"), Path.of("src/main/resources/data/btcf_nightmare/advancements"),
        Path.of("techtree/pack/btcf_techtree/data/btcf_techtree/advancements"),
        Path.of("src/main/resources/btcf_techtree_tinkers_ladder/data/btcf_ladder/advancements")};

    private static Set<String> allIds() throws IOException {
        Set<String> ids = new HashSet<>();
        for (Path d : DIRS) {
            String ns = d.getName(d.getNameCount() - 2).toString();
            try (Stream<Path> s = Files.walk(d)) {
                for (Path p : s.filter(f -> f.toString().endsWith(".json")).collect(Collectors.toList())) {
                    String rel = d.relativize(p).toString().replace('\\', '/');
                    ids.add(ns + ":" + rel.substring(0, rel.length() - 5));
                }
            }
        }
        return ids;
    }

    /** The tab a node is shown in: the tab of its tree root (a Nightmare node in end_game/ can hang under an automation node). */
    private static Map<String, String> tabs() throws IOException {
        Map<String, String> parent = new HashMap<>();
        for (Path d : DIRS) {
            String ns = d.getName(d.getNameCount() - 2).toString();
            try (Stream<Path> s = Files.walk(d)) {
                for (Path p : s.filter(f -> f.toString().endsWith(".json")).collect(Collectors.toList())) {
                    String rel = d.relativize(p).toString().replace('\\', '/');
                    JsonObject j = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
                    parent.put(ns + ":" + rel.substring(0, rel.length() - 5), j.has("parent") ? j.get("parent").getAsString() : null);
                }
            }
        }
        Map<String, String> tab = new HashMap<>();
        for (String id : parent.keySet()) {
            String cur = id;
            while (parent.get(cur) != null) {
                cur = parent.get(cur);
            }
            tab.put(id, cur.substring(cur.indexOf(':') + 1, cur.indexOf('/')));
        }
        return tab;
    }

    private static Map<ResourceLocation, float[]> positions() throws IOException {
        try (Reader r = Files.newBufferedReader(LAYOUT)) {
            return AdvancementLayout.parse(r);
        }
    }

    @Test
    void everyAdvancementHasAPositionAndNoTwoShareACell() throws IOException {
        Map<ResourceLocation, float[]> pos = positions();
        Set<String> ids = allIds();
        assertEquals(348, ids.size(), "155 BTW nodes (150 + 5 roots), 116 Nightmare nodes, 68 tech tree nodes, 9 pickaxe ladder nodes");
        assertEquals(ids, pos.keySet().stream().map(ResourceLocation::toString).collect(Collectors.toSet()));
        Set<String> cells = new HashSet<>();
        Map<String, String> tabs = tabs();
        for (var e : pos.entrySet()) {
            if (e.getKey().getPath().endsWith("/root")) {
                continue;
            }
            String tab = tabs.get(e.getKey().toString());
            assertTrue(cells.add(tab + e.getValue()[0] + "," + e.getValue()[1]), "cell taken twice: " + e.getKey());
        }
    }

    @Test
    void btwNodesKeepTheirBtwPositions() throws IOException {
        Map<ResourceLocation, float[]> pos = positions();
        JsonObject data = JsonParser.parseString(Files.readString(Path.of("data/achievements.json"))).getAsJsonObject();
        int n = 0;
        for (var a : data.getAsJsonArray("achievements")) {
            JsonObject o = a.getAsJsonObject();
            float[] p = pos.get(new ResourceLocation("btcf", o.get("tab").getAsString() + "/" + o.get("id").getAsString()));
            assertEquals(o.get("x").getAsFloat(), p[0], o.get("id").getAsString() + " x");
            assertEquals(o.get("y").getAsFloat(), p[1], o.get("id").getAsString() + " y");
            n++;
        }
        assertEquals(150, n);
    }

    @Test
    void linksFileHasTheTabOrderAndOnlyKnownIdsInOneTab() throws IOException {
        AdvancementTabs.Data data;
        try (Reader r = Files.newBufferedReader(LINKS)) {
            data = AdvancementTabs.parse(r);
        }
        assertEquals(List.of("getting_started", "iron_age", "automation", "end_game", "extras"), data.order());
        Set<String> ids = allIds();
        assertFalse(data.links().isEmpty());
        Map<String, Integer> perTab = new HashMap<>();
        for (var e : data.links().entrySet()) {
            assertTrue(ids.contains(e.getKey().toString()), "unknown node " + e.getKey());
            String tab = tabs().get(e.getKey().toString());
            for (ResourceLocation to : e.getValue()) {
                assertTrue(ids.contains(to.toString()), "unknown prerequisite " + to);
                assertEquals(tab, tabs().get(to.toString()), e.getKey() + " links across tabs to " + to);
                assertFalse(to.getPath().endsWith("/root"), "a link to a root");
            }
            perTab.merge(tab, 1, Integer::sum);
        }
        assertTrue(perTab.size() >= 3, "extra lines exist in several tabs: " + perTab);
    }
}
