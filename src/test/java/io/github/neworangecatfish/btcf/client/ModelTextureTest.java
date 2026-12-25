package io.github.neworangecatfish.btcf.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import java.util.HashMap;
import java.io.InputStream;
import java.awt.image.BufferedImage;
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

    /** Pictures with holes by design: overlays and break cracks drawn over another layer, and the two open tops. */
    private static boolean seeThroughByDesign(String texture) {
        return texture.contains("overlay") || texture.contains("/destroy_stage_") || texture.endsWith("/hopper_top") || texture.endsWith("/bucket_top");
    }

    private static JsonObject read(String ref) throws IOException {
        Path file = Path.of("src/main/resources/assets/btcf/models/" + ref.substring("btcf:".length()) + ".json");
        return ref.startsWith("btcf:") && Files.exists(file) ? JsonParser.parseString(Files.readString(file)).getAsJsonObject() : null;
    }

    /** A face whose part of the picture is mostly empty draws nothing: candles, the axle and a skull once vanished like this. */
    @Test
    void noFaceIsCutFromEmptyPixels() throws IOException {
        Path models = Path.of("src/main/resources/assets/btcf/models");
        List<Path> files;
        try (Stream<Path> walk = Files.walk(models)) {
            files = walk.filter(p -> p.toString().endsWith(".json")).toList();
        }
        List<String> empty = new ArrayList<>();
        for (Path file : files) {
            JsonObject model = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            Map<String, String> textures = new HashMap<>();
            JsonArray elements = null;
            for (JsonObject at = model; at != null; at = at.has("parent") ? read(at.get("parent").getAsString()) : null) {
                if (at.has("textures")) {
                    at.getAsJsonObject("textures").entrySet().forEach(e -> textures.putIfAbsent(e.getKey(), e.getValue().getAsString()));
                }
                if (elements == null && at.has("elements")) {
                    elements = at.getAsJsonArray("elements");
                }
            }
            if (elements == null) {
                continue;
            }
            for (JsonElement element : elements) {
                JsonObject box = element.getAsJsonObject();
                for (Map.Entry<String, JsonElement> face : box.getAsJsonObject("faces").entrySet()) {
                    JsonObject f = face.getValue().getAsJsonObject();
                    String texture = f.get("texture").getAsString();
                    for (int hop = 0; hop < 5 && texture.startsWith("#"); hop++) {
                        texture = textures.getOrDefault(texture.substring(1), "#?");
                    }
                    if (texture.startsWith("#") || seeThroughByDesign(texture)) {
                        continue;
                    }
                    double[] uv = f.has("uv") ? numbers(f.getAsJsonArray("uv")) : autoUv(face.getKey(),
                            numbers(box.getAsJsonArray("from")), numbers(box.getAsJsonArray("to")));
                    if (emptyShare(texture, uv) > 0.55) {
                        empty.add(models.relativize(file) + " " + face.getKey() + " " + texture);
                    }
                }
            }
        }
        assertEquals(List.of(), empty);
    }

    private static double[] numbers(JsonArray a) {
        double[] out = new double[a.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = a.get(i).getAsDouble();
        }
        return out;
    }

    /** The picture area the game takes when a face names none. */
    private static double[] autoUv(String face, double[] f, double[] t) {
        return switch (face) {
            case "down" -> new double[] {f[0], 16 - t[2], t[0], 16 - f[2]};
            case "up" -> new double[] {f[0], f[2], t[0], t[2]};
            case "north" -> new double[] {16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]};
            case "south" -> new double[] {f[0], 16 - t[1], t[0], 16 - f[1]};
            case "west" -> new double[] {f[2], 16 - t[1], t[2], 16 - f[1]};
            default -> new double[] {16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]};
        };
    }

    private static final Map<String, BufferedImage> IMAGES = new HashMap<>();

    private static double emptyShare(String texture, double[] uv) throws IOException {
        int colon = texture.indexOf(':');
        String path = "assets/" + (colon < 0 ? "minecraft" : texture.substring(0, colon)) + "/textures/" + texture.substring(colon + 1) + ".png";
        BufferedImage image = IMAGES.get(path);
        if (image == null) {
            try (InputStream in = ModelTextureTest.class.getClassLoader().getResourceAsStream(path)) {
                if (in == null) {
                    return 0; // the other test reports a missing picture
                }
                image = ImageIO.read(in);
                IMAGES.put(path, image);
            }
        }
        double sx = image.getWidth() / 16.0;
        double sy = image.getHeight() > image.getWidth()
                ? image.getWidth() / 16.0 : image.getHeight() / 16.0; // a tall picture is an animation: one square frame
        int x0 = Math.max(0, Math.min(image.getWidth() - 1, (int) (Math.min(uv[0], uv[2]) * sx)));
        int y0 = Math.max(0, Math.min(image.getHeight() - 1, (int) (Math.min(uv[1], uv[3]) * sy)));
        int x1 = Math.min(image.getWidth(), Math.max(x0 + 1, (int) Math.round(Math.max(uv[0], uv[2]) * sx)));
        int y1 = Math.min(image.getHeight(), Math.max(y0 + 1, (int) Math.round(Math.max(uv[1], uv[3]) * sy)));
        int none = 0;
        int all = 0;
        for (int x = x0; x < x1; x++) {
            for (int y = y0; y < y1; y++) {
                all++;
                if (image.getRGB(x, y) >>> 24 < 10) {
                    none++;
                }
            }
        }
        return all == 0 ? 1 : (double) none / all;
    }
}
