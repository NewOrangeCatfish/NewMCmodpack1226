package io.github.neworangecatfish.btcf;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.registry.spec.RegistrySpec;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** Pure-Java checks of the generated registry spec and the assets that go with it (no Minecraft bootstrap). */
class RegistrySpecTest {
    private static final Path ROOT = Path.of("").toAbsolutePath();
    private static final Path RES = ROOT.resolve("src/main/resources");
    private static final Path ASSETS = RES.resolve("assets/btcf");
    private static final Pattern NAME = Pattern.compile("[a-z0-9_]+");

    private static JsonObject json(Path p) throws IOException {
        try (Reader r = Files.newBufferedReader(p)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        }
    }

    @Test
    void blockCountMatchesExtractedData() throws IOException {
        int data = json(ROOT.resolve("data/blocks.json")).getAsJsonArray("blocks").size();
        var f = RegistrySpec.blocks();
        assertEquals(300, data, "data/blocks.json record count");
        Set<String> records = new HashSet<>();
        f.blocks.stream().filter(b -> b.bw != null).forEach(b -> records.add(b.bw));
        f.skipped.forEach(x -> records.add(x.bw));
        f.merged.forEach(x -> records.add(x.bw));
        RegistrySpec.external().blocks.forEach(x -> records.add(x.bw));
        assertEquals(data, records.size(),
                "every BTW block record is registered, skipped (vanilla override), merged (double slab) or owned by another thread");
        assertEquals(f.count, f.blocks.size());
        assertTrue(RegistrySpec.external().blocks.size() >= 37, "25 from power and heat plus 12 from the machines");
        assertEquals(4, f.skipped.size());
        assertEquals(5, f.merged.size());
    }

    @Test
    void itemCountMatchesExtractedData() throws IOException {
        int data = json(ROOT.resolve("data/items.json")).getAsJsonArray("items").size();
        assertEquals(206, data, "data/items.json record count");
        Set<String> records = new HashSet<>();
        RegistrySpec.items().items.stream().filter(i -> i.bw != null).forEach(i -> records.add(i.bw));
        RegistrySpec.external().items.forEach(x -> records.add(x.bw));
        assertEquals(data, records.size(), "every BTW item record is registered or owned by another thread");
    }

    @Test
    void namesAreUniqueAndValid() {
        Set<String> blocks = new HashSet<>();
        for (var b : RegistrySpec.blocks().blocks) {
            assertTrue(NAME.matcher(b.name).matches(), "block name " + b.name);
            assertTrue(blocks.add(b.name), "duplicate block " + b.name);
        }
        Set<String> items = new HashSet<>();
        for (var i : RegistrySpec.items().items) {
            assertTrue(NAME.matcher(i.name).matches(), "item name " + i.name);
            assertTrue(items.add(i.name), "duplicate item " + i.name);
            if (i.block != null) assertTrue(blocks.contains(i.block), "block item " + i.name + " points at missing block " + i.block);
        }
        for (var b : RegistrySpec.blocks().blocks) {
            if (b.blockItem != null) assertTrue(items.contains(b.blockItem), "block " + b.name + " item " + b.blockItem);
            else assertFalse(items.contains(b.name), "block item of " + b.name + " would collide with an item record");
        }
    }

    @Test
    void everyBlockHasStateModelLootAndLang() throws IOException {
        JsonObject lang = json(ASSETS.resolve("lang/en_us.json"));
        for (var b : RegistrySpec.blocks().blocks) {
            assertTrue(Files.exists(ASSETS.resolve("blockstates/" + b.name + ".json")), "blockstate " + b.name);
            assertTrue(Files.exists(ASSETS.resolve("models/block/" + b.name + ".json")) || b.kind.equals("wall") || b.kind.equals("pane") || b.kind.equals("stairs") && false,
                    "model " + b.name);
            assertTrue(Files.exists(ASSETS.resolve("models/item/" + b.name + ".json")), "item model " + b.name);
            assertTrue(Files.exists(RES.resolve("data/btcf/loot_tables/blocks/" + b.name + ".json")), "loot " + b.name);
            assertTrue(lang.has("block.btcf." + b.name), "lang " + b.name);
        }
        for (var i : RegistrySpec.items().items) {
            assertTrue(lang.has("item.btcf." + i.name), "lang item " + i.name);
            assertNotNull(i.texture, "texture of " + i.name);
            assertTrue(i.texture.startsWith("minecraft:") || Files.exists(ASSETS.resolve("textures/item/" + i.texture + ".png")), "texture " + i.texture);
            if (!i.kind.equals("block_item")) assertTrue(Files.exists(ASSETS.resolve("models/item/" + i.name + ".json")), "item model " + i.name);
        }
    }

    @Test
    void everyModelReferenceResolves() throws IOException {
        int checked = 0;
        try (Stream<Path> files = Files.walk(ASSETS.resolve("models"))) {
            for (Path p : (Iterable<Path>) files.filter(x -> x.toString().endsWith(".json"))::iterator) {
                JsonObject m = json(p);
                if (m.has("parent")) {
                    String parent = m.get("parent").getAsString();
                    if (parent.startsWith("btcf:")) assertTrue(Files.exists(ASSETS.resolve("models/" + parent.substring(5) + ".json")), p + " parent " + parent);
                }
                if (m.has("textures")) {
                    for (var e : m.getAsJsonObject("textures").entrySet()) {
                        String t = e.getValue().getAsString();
                        if (t.startsWith("btcf:")) {
                            assertTrue(Files.exists(ASSETS.resolve("textures/" + t.substring(5) + ".png")), p + " texture " + t);
                        }
                        checked++;
                    }
                }
            }
        }
        assertTrue(checked > 500, "ran over " + checked + " texture references");
    }

    @Test
    void blockstatesPointAtExistingModels() throws IOException {
        int checked = 0;
        try (Stream<Path> files = Files.walk(ASSETS.resolve("blockstates"))) {
            for (Path p : (Iterable<Path>) files.filter(x -> x.toString().endsWith(".json"))::iterator) {
                String text = Files.readString(p);
                var m = Pattern.compile("\"model\":\\s*\"btcf:([^\"]+)\"").matcher(text);
                while (m.find()) {
                    assertTrue(Files.exists(ASSETS.resolve("models/" + m.group(1) + ".json")), p + " -> " + m.group(1));
                    checked++;
                }
            }
        }
        assertTrue(checked > 300, "ran over " + checked + " model references");
    }

    @Test
    void soundFilesExist() throws IOException {
        JsonObject s = json(ASSETS.resolve("sounds.json"));
        assertEquals(RegistrySpec.sounds().dirs.size() * 3, s.size());
        for (var e : s.entrySet()) {
            for (JsonElement el : e.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
                String n = el.getAsJsonObject().get("name").getAsString();
                assertTrue(Files.exists(ASSETS.resolve("sounds/" + n.substring(5) + ".ogg")), n);
            }
        }
    }

    @Test
    void everySpecReferencesAKnownSoundFolder() {
        Set<String> dirs = new HashSet<>();
        RegistrySpec.sounds().dirs.forEach(d -> dirs.add(d.dir));
        for (var b : RegistrySpec.blocks().blocks) {
            if (b.sound.btcf != null) assertTrue(dirs.contains(b.sound.btcf), b.name + " sound " + b.sound.btcf);
        }
    }

    @Test
    void knownStats() {
        var pick = RegistrySpec.items().items.stream().filter(i -> i.name.equals("steel_pickaxe")).findFirst().orElseThrow();
        assertEquals(2250, pick.durability);
        assertEquals("pickaxe", pick.tool.toolClass);
        var plate = RegistrySpec.items().items.stream().filter(i -> i.name.equals("plate_helmet")).findFirst().orElseThrow();
        assertEquals(3, plate.armor.points);
        assertEquals(576, plate.armor.durability);
        var chowder = RegistrySpec.items().items.stream().filter(i -> i.name.equals("chowder")).findFirst().orElseThrow();
        assertEquals(4, chowder.food.nutrition);
        assertEquals(0.25f, chowder.food.saturation);
        var jug = RegistrySpec.blocks().blocks.stream().filter(b -> b.name.equals("screw_pump")).findFirst().orElseThrow();
        assertEquals("machine", jug.kind);
        assertTrue(RegistrySpec.external().blocks.stream().anyMatch(b -> b.id.equals("millstone")), "millstone belongs to the machine thread");
        assertTrue(RegistrySpec.external().blocks.stream().anyMatch(b -> b.id.equals("kiln")), "kiln belongs to the heat thread");
    }
}
