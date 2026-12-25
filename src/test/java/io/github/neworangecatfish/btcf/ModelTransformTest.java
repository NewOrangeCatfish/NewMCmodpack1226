package io.github.neworangecatfish.btcf;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The client refuses a whole model when a display transform is a bare number, and no server test ever loads it. */
class ModelTransformTest {
    @Test
    void displayTransformsAreVectors() throws IOException {
        List<String> bad = new ArrayList<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/resources/assets/btcf/models"))) {
            for (Path f : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                JsonObject model = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
                if (!model.has("display")) {
                    continue;
                }
                for (var view : model.getAsJsonObject("display").entrySet()) {
                    for (var t : view.getValue().getAsJsonObject().entrySet()) {
                        JsonElement v = t.getValue();
                        if (!v.isJsonArray() || v.getAsJsonArray().size() != 3) {
                            bad.add(f.getFileName() + " " + view.getKey() + "." + t.getKey());
                        }
                    }
                }
            }
        }
        assertEquals(List.of(), bad);
    }
}
