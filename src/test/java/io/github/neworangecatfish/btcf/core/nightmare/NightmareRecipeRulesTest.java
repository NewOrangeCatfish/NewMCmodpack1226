package io.github.neworangecatfish.btcf.core.nightmare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class NightmareRecipeRulesTest {
    @Test
    void nightmareOnlyRecipesNeedNightmare() {
        assertTrue(NightmareRecipeRules.visible("btcf", "nightmare_blood_ingot", true));
        assertFalse(NightmareRecipeRules.visible("btcf", "nightmare_blood_ingot", false));
    }

    @Test
    void replacedBtwRecipesNeedNightmareOff() {
        String path = "crafting/shapeless/0282_flint_and_steel";
        assertTrue(NightmareRecipeRules.visible("btcf", path, false));
        assertFalse(NightmareRecipeRules.visible("btcf", path, true));
    }

    @Test
    void everythingElseIsUntouched() {
        for (boolean on : new boolean[] {false, true}) {
            assertTrue(NightmareRecipeRules.visible("btcf", "crafting/shaped/0001_anything", on));
            assertTrue(NightmareRecipeRules.visible("minecraft", "nightmare_looking_name", on), "only the btcf namespace is gated");
            assertTrue(NightmareRecipeRules.visible("minecraft", "stick", on));
        }
    }

    @Test
    void nightmareCropsFeedLess() {
        assertEquals(1, NightmareFoodRules.points("minecraft:potato", 3, true));
        assertEquals(3, NightmareFoodRules.points("minecraft:baked_potato", 6, true));
        assertEquals(6, NightmareFoodRules.points("minecraft:baked_potato", 6, false));
        assertEquals(15, NightmareFoodRules.points("minecraft:cooked_beef", 15, true));
    }

    /** Every hand-written Nightmare recipe file is gated, and every replaced BTW recipe file really exists. */
    @Test
    void theDataFilesFollowTheRule() throws IOException {
        Path root = Path.of("src/main/resources/data/btcf/recipes");
        long gated = 0;
        try (Stream<Path> files = Files.walk(root)) {
            for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".json"))::iterator) {
                String path = root.relativize(f).toString().replace('\\', '/');
                path = path.substring(0, path.length() - ".json".length());
                if (path.contains("nightmare")) {
                    assertTrue(NightmareRecipeRules.nightmareOnly("btcf", path), path + " mentions Nightmare in its name, so it must start with nightmare_ to be gated");
                    gated++;
                }
            }
        }
        assertTrue(gated >= 31, "the gated recipes exist, got " + gated);
        for (String hidden : NightmareRecipeRules.HIDDEN_IN_NIGHTMARE) {
            if (hidden.startsWith("minecraft:")) {
                continue; // the game's own recipe: NightmareStorageGameTests checks it is really replaced
            }
            assertTrue(Files.exists(root.resolve(hidden.substring("btcf:".length()) + ".json")), hidden + " is a real recipe file");
        }
        assertEquals(true, Files.exists(root.resolve("nightmare_flint_and_steel.json")));
    }
}
