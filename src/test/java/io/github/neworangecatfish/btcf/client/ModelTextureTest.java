package io.github.neworangecatfish.btcf.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Every picture a model names exists, in the mod or in the game. A missing one shows as purple and black squares. */
class ModelTextureTest {
    private static boolean exists(String path) {
        return ModelTextureTest.class.getClassLoader().getResource(path) != null;
    }

    @Test
    void everyTextureAModelNamesExists() throws IOException {
        // without the game's own pictures on the test classpath this test would pass or fail for the wrong reason
        assertNotNull(ModelTextureTest.class.getClassLoader().getResource("assets/minecraft/textures/block/bricks.png"),
                "vanilla textures are not on the test classpath");
        Path models = Path.of("src/main/resources/assets/btcf/models");
        List<Path> files;
        try (Stream<Path> walk = Files.walk(models)) {
            files = walk.filter(p -> p.toString().endsWith(".json")).toList();
        }
        List<String> missing = new ArrayList<>();
        for (Path file : files) {
            JsonObject model = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            if (!model.has("textures")) {
                continue;
            }
            for (Map.Entry<String, JsonElement> e : model.getAsJsonObject("textures").entrySet()) {
                String ref = e.getValue().getAsString();
                if (ref.startsWith("#")) {
                    continue;
                }
                int colon = ref.indexOf(':');
                String namespace = colon < 0 ? "minecraft" : ref.substring(0, colon);
                String path = "assets/" + namespace + "/textures/" + ref.substring(colon + 1) + ".png";
                if ((namespace.equals("btcf") || namespace.equals("minecraft")) && !exists(path)) {
                    missing.add(models.relativize(file) + " " + e.getKey() + " -> " + ref);
                }
            }
        }
        assertEquals(List.of(), missing);
    }
}
