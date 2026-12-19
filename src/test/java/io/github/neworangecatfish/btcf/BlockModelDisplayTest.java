package io.github.neworangecatfish.btcf;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A block model with its own elements and no parent has no display transforms, so its item is drawn flat and oversized in
 * the inventory, JEI and the hand (playtest 1: wood sidings looked bad). Fix with tools/fix_block_display.py.
 */
class BlockModelDisplayTest {
    private static final Path MODELS = Path.of("").toAbsolutePath().resolve("src/main/resources/assets/btcf/models/block");

    @Test
    void everyElementModelHasAParent() throws IOException {
        List<String> bad = new ArrayList<>();
        int checked = 0;
        try (Stream<Path> s = Files.list(MODELS)) {
            for (Path f : (Iterable<Path>) s.filter(p -> p.toString().endsWith(".json"))::iterator) {
                JsonObject m = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
                if (!m.has("elements")) continue;
                checked++;
                if (!m.has("parent")) bad.add(f.getFileName().toString());
            }
        }
        assertTrue(checked > 300, "checked " + checked);
        assertTrue(bad.isEmpty(), "block models with elements and no parent (run tools/fix_block_display.py): " + bad);
    }
}
