package io.github.neworangecatfish.btcf.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Every feature row has a status from the allowed set, and docs/GAPS.md exists. */
class FeatureAuditTest {
    private static final Set<String> ALLOWED =
            Set.of("done", "needs-playtest", "wip", "missing", "ported-differently", "skip");
    private static final Path DIR = Path.of("docs", "features");

    @Test
    void everyRowHasAnAllowedStatus() throws IOException {
        int rows = 0;
        try (Stream<Path> files = Files.list(DIR)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".tsv")).toList()) {
                if (f.getFileName().toString().equals("changelog-areas.tsv")) continue;
                List<String> lines = Files.readAllLines(f);
                for (String line : lines.subList(1, lines.size())) {
                    if (line.isBlank()) continue;
                    String status = line.split("\t", -1)[0];
                    assertTrue(ALLOWED.contains(status), f + ": bad status '" + status + "'");
                    rows++;
                }
            }
        }
        assertTrue(rows > 2000, "audited rows: " + rows);
    }

    @Test
    void gapsListExists() throws IOException {
        String gaps = Files.readString(Path.of("docs", "GAPS.md"));
        assertTrue(gaps.contains("missing"));
        assertEquals(-1, gaps.indexOf("todo"), "no row may stay todo");
    }

    private static final Path RES = Path.of("src", "main", "resources");

    private static JsonObject json(Path p) throws IOException {
        return JsonParser.parseString(Files.readString(p)).getAsJsonObject();
    }

    /** Vanilla names BTW renames live in assets/minecraft/lang: only vanilla key prefixes, no empty values. */
    @Test
    void vanillaLangOverlayIsWellFormed() throws IOException {
        JsonObject o = json(RES.resolve("assets/minecraft/lang/en_us.json"));
        assertTrue(o.size() >= 15, "overlay entries: " + o.size());
        for (var e : o.entrySet()) {
            assertTrue(e.getKey().matches("(block|item|effect)\\.minecraft\\.[a-z_]+|selectWorld\\.gameMode[a-z0-9_.]*"), "key " + e.getKey());
            assertTrue(!e.getValue().getAsString().isBlank(), "value of " + e.getKey());
        }
    }

    /** Every btcf item an advancement asks for is registered (the one pending id is listed). */
    @Test
    void advancementItemsAreRegistered() throws IOException {
        Set<String> have = new HashSet<>();
        JsonObject blocks = json(RES.resolve("btcf_registry/blocks.json"));
        JsonObject items = json(RES.resolve("btcf_registry/items.json"));
        JsonObject ext = json(RES.resolve("btcf_registry/external.json"));
        for (JsonElement e : blocks.getAsJsonArray("blocks")) have.add(e.getAsJsonObject().get("name").getAsString());
        for (JsonElement e : items.getAsJsonArray("items")) have.add(e.getAsJsonObject().get("name").getAsString());
        for (String k : List.of("blocks", "items"))
            for (JsonElement e : ext.getAsJsonArray(k)) have.add(e.getAsJsonObject().get("id").getAsString());
        Set<String> pending = Set.of("infused_skull", "beacon"); // registered in code (EndgameRegistry), not in the spec files
        Pattern id = Pattern.compile("\"btcf:([a-z0-9_]+)\"");
        int checked = 0;
        try (Stream<Path> files = Files.walk(RES.resolve("data/btcf/advancements"))) {
            for (Path f : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                JsonObject adv = json(f);
                for (var c : adv.getAsJsonObject("criteria").entrySet()) {
                    JsonObject crit = c.getValue().getAsJsonObject();
                    if (!"btcf:item_obtained".equals(crit.get("trigger").getAsString())) continue;
                    JsonObject cond = crit.getAsJsonObject("conditions");
                    Matcher m = id.matcher(cond.has("items") ? cond.get("items").toString() : "");
                    while (m.find()) {
                        checked++;
                        String n = m.group(1);
                        assertTrue(have.contains(n) || pending.contains(n), f.getFileName() + " asks for unregistered btcf:" + n);
                    }
                }
            }
        }
        assertTrue(checked > 20, "checked ids: " + checked);
    }
}
