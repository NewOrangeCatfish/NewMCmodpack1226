package io.github.neworangecatfish.btcf.tool;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Every btcf item a vanilla-block loot table drops must exist (registry spec, or the power package's saw_dust and the heat package's loose_brick). */
class VanillaBlockRulesDataTest {
    @Test
    void lootTablesNameRealItems() throws IOException {
        Set<String> known = new HashSet<>(Set.of("saw_dust", "hemp_fibers", "rope", "loose_brick"));
        for (String w : io.github.neworangecatfish.btcf.log.LogChewing.MODERN_WOODS) known.add(w + "_bark"); // registered in LogRegistry
        for (String f : new String[]{"items", "blocks"}) {
            JsonObject o = JsonParser.parseString(Files.readString(Path.of("src/main/resources/btcf_registry/" + f + ".json"))).getAsJsonObject();
            for (var e : o.getAsJsonArray(f)) known.add(e.getAsJsonObject().get("name").getAsString());
        }
        Pattern p = Pattern.compile("\"name\": \"btcf:([a-z0-9_]+)\"");
        int checked = 0;
        try (Stream<Path> s = Files.list(Path.of("src/main/resources/data/minecraft/loot_tables/blocks"))) {
            for (Path f : (Iterable<Path>) s::iterator) {
                Matcher m = p.matcher(Files.readString(f));
                while (m.find()) {
                    checked++;
                    assertTrue(known.contains(m.group(1)), f.getFileName() + " drops unknown btcf:" + m.group(1));
                }
            }
        }
        assertTrue(checked > 40, "checked " + checked + " item names");
    }

    @Test
    void ruleTableHasTheBtwBlocks() throws IOException {
        JsonObject o = JsonParser.parseString(Files.readString(Path.of("src/main/resources/btcf_data/vanilla_blocks.json"))).getAsJsonObject().getAsJsonObject("blocks");
        assertTrue(o.has("minecraft:stone") && o.get("minecraft:stone").getAsJsonObject().get("hardness").getAsFloat() == 2.25F);
        assertTrue(o.get("minecraft:oak_planks").getAsJsonObject().get("level").getAsInt() == 2);
        assertTrue(o.get("minecraft:sandstone").getAsJsonObject().get("level").getAsInt() == 3);
    }
}
