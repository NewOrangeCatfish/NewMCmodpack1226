package io.github.neworangecatfish.btcf;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.block.PartGeometry;
import io.github.neworangecatfish.btcf.registry.spec.RegistrySpec;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** Siding, corner, moulding and the other parts: geometry and the generated blockstates. */
class PartBlocksTest {
    private static final Path ASSETS = Path.of("").toAbsolutePath().resolve("src/main/resources/assets/btcf");

    private static void box(double[] want, double[] got, String what) {
        assertArrayEquals(want, got, 1e-9, what);
    }

    @Test
    void sidingRotatesLikeTheBlockstate() {
        double[] down = {0, 0, 0, 16, 8, 16};
        box(down, PartGeometry.rotate(down, 0, 0), "down");
        box(new double[]{0, 8, 0, 16, 16, 16}, PartGeometry.rotate(down, 2, 0), "up (x 180)");
        box(new double[]{0, 0, 8, 16, 16, 16}, PartGeometry.rotate(down, 1, 0), "south (x 90)");
        box(new double[]{0, 0, 0, 16, 16, 8}, PartGeometry.rotate(down, 1, 2), "north (x 90, y 180)");
        box(new double[]{8, 0, 0, 16, 16, 16}, PartGeometry.rotate(down, 1, 3), "east (x 90, y 270)");
        box(new double[]{0, 0, 0, 8, 16, 16}, PartGeometry.rotate(down, 1, 1), "west (x 90, y 90)");
    }

    @Test
    void cornerFacesTurnClockwiseFromAbove() {
        double[] nw = {0, 0, 0, 8, 8, 8};
        box(new double[]{8, 0, 0, 16, 8, 8}, PartGeometry.rotate(nw, 0, 1), "east is the north-east corner");
        box(new double[]{8, 0, 8, 16, 8, 16}, PartGeometry.rotate(nw, 0, 2), "south is the south-east corner");
        box(new double[]{0, 0, 8, 8, 8, 16}, PartGeometry.rotate(nw, 0, 3), "west is the south-west corner");
        // top half: x 180 first, which also mirrors z
        box(new double[]{0, 8, 8, 8, 16, 16}, PartGeometry.rotate(nw, 2, 0), "top north");
    }

    @Test
    void rotatingFourTimesIsTheIdentity() {
        double[] b = {1, 2, 3, 9, 7, 5};
        box(b, PartGeometry.rotate(b, 4, 0), "x");
        box(b, PartGeometry.rotate(b, 0, 4), "y");
    }

    @Test
    void everyPartHasBoxesAndMatchingBlockstate() throws IOException {
        int parts = 0;
        Set<String> shapes = new HashSet<>();
        for (var b : RegistrySpec.blocks().blocks) {
            if (!b.kind.equals("part")) continue;
            parts++;
            shapes.add(b.shape);
            assertNotNull(b.boxes, b.name);
            assertTrue(b.boxes.length >= 1, b.name);
            for (double[] x : b.boxes) {
                assertEquals(6, x.length, b.name);
                for (int i = 0; i < 3; i++) {
                    assertTrue(x[i] >= 0 && x[i + 3] <= 16 && x[i] < x[i + 3], b.name + " box " + java.util.Arrays.toString(x));
                }
            }
            JsonObject bs = JsonParser.parseString(Files.readString(ASSETS.resolve("blockstates/" + b.name + ".json"))).getAsJsonObject();
            int variants = bs.getAsJsonObject("variants").size();
            int want = switch (b.orient) {
                case "dir6" -> 6;
                case "quad8" -> 8;
                case "horiz4" -> 4;
                default -> 1;
            };
            assertEquals(want, variants, b.name + " variants for " + b.orient);
        }
        assertEquals(15 * 8 + 2 * 7, parts, "15 materials with 8 shapes each, plus deepslate and deepslate brick with 7 (their wall is vanilla)");
        assertEquals(8, shapes.size());
    }

    @Test
    void partNamesFollowTheRecipeIds() {
        Set<String> names = new HashSet<>();
        RegistrySpec.blocks().blocks.forEach(b -> names.add(b.name));
        for (String w : new String[]{"oak", "spruce", "birch", "jungle", "blood_wood", "stone", "stone_brick", "brick", "nether_brick",
                "sandstone", "quartz", "white_stone", "white_stone_brick",
                "deep_strata_stone", "deep_strata_stone_brick"}) {
            for (String s : new String[]{"siding", "corner", "bench", "wall", "moulding", "column", "pedestal", "table"}) {
                assertTrue(names.contains(w + "_" + s), w + "_" + s);
            }
        }
        // Decision 4: the middle layer is vanilla deepslate; its decorative wall is the vanilla polished deepslate wall
        for (String w : new String[]{"deepslate", "deepslate_brick"}) {
            for (String s : new String[]{"siding", "corner", "bench", "moulding", "column", "pedestal", "table"}) {
                assertTrue(names.contains(w + "_" + s), w + "_" + s);
            }
            assertFalse(names.contains(w + "_wall"), w + "_wall");
        }
        assertTrue(Pattern.matches("[a-z_]+", "oak_wall"));
    }
}
