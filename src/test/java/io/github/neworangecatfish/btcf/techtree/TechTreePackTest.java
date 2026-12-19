package io.github.neworangecatfish.btcf.techtree;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Rules of the modpack tech tree pack (techtree/pack/btcf_techtree), without a Minecraft bootstrap:
 * btcf alone must load none of it, so every recipe and advancement file needs a mod condition.
 */
class TechTreePackTest {
    private static final Path ROOT = Path.of("").toAbsolutePath();
    private static final Path PACK = ROOT.resolve("techtree/pack/btcf_techtree");
    private static final Set<String> MODS = Set.of("create", "tconstruct", "mekanism", "iceandfire");

    private static JsonObject json(Path p) throws IOException {
        try (Reader r = Files.newBufferedReader(p)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        }
    }

    private static Set<Path> files(String sub) throws IOException {
        Path dir = PACK.resolve(sub);
        if (!Files.exists(dir)) {
            return Set.of();
        }
        try (Stream<Path> s = Files.walk(dir)) {
            return s.filter(p -> p.toString().endsWith(".json")).collect(Collectors.toSet());
        }
    }

    @Test
    void packHasMetadataAndFiles() throws IOException {
        assertEquals(15, json(PACK.resolve("pack.mcmeta")).getAsJsonObject("pack").get("pack_format").getAsInt());
        assertTrue(files("data").size() >= 90, "pack is generated (run tools/gen_techtree.py)");
    }

    @Test
    void everyRecipeAndAdvancementIsConditional() throws IOException {
        Set<Path> all = new HashSet<>();
        for (Path p : files("data")) {
            if (p.toString().contains("/recipes/") || p.toString().contains("/advancements/")) {
                all.add(p);
            }
        }
        assertTrue(all.size() > 80, "recipes and advancements found: " + all.size());
        for (Path p : all) {
            JsonArray cs = json(p).getAsJsonArray("conditions");
            assertNotNull(cs, p + " has no conditions");
            assertEquals(1, cs.size(), p.toString());
            JsonObject c = cs.get(0).getAsJsonObject();
            String type = c.get("type").getAsString();
            if (type.equals("forge:mod_loaded")) {
                assertTrue(MODS.contains(c.get("modid").getAsString()), p + " names an unknown mod");
            } else {
                assertEquals("forge:false", type, p.toString());
            }
        }
    }

    @Test
    void advancementTreeIsConnected() throws IOException {
        Set<String> ours = new HashSet<>();
        Path adv = PACK.resolve("data/btcf_techtree/advancements");
        for (Path p : files("data/btcf_techtree/advancements")) {
            ours.add("btcf_techtree:" + adv.relativize(p).toString().replace(".json", ""));
        }
        assertTrue(ours.size() >= 60, "advancements: " + ours.size());
        Path btcf = ROOT.resolve("src/main/resources/data/btcf/advancements");
        for (Path p : files("data/btcf_techtree/advancements")) {
            JsonObject j = json(p);
            String parent = j.get("parent").getAsString();
            if (parent.startsWith("btcf_techtree:")) {
                assertTrue(ours.contains(parent), p + " parent missing: " + parent);
            } else {
                assertTrue(parent.startsWith("btcf:"), p.toString());
                assertTrue(Files.exists(btcf.resolve(parent.substring(5) + ".json")), p + " btcf parent missing: " + parent);
            }
            JsonObject crit = j.getAsJsonObject("criteria").getAsJsonObject("unlock");
            assertEquals("btcf:item_obtained", crit.get("trigger").getAsString());
            JsonObject cond = crit.getAsJsonObject("conditions");
            for (JsonElement r : cond.has("requires") ? cond.getAsJsonArray("requires") : new JsonArray()) {
                assertTrue(Files.exists(btcf.resolve(r.getAsString().substring(5) + ".json")), p + " requires missing " + r);
            }
        }
    }

    @Test
    void everyModHasGatesAndAdvancements() throws IOException {
        for (String mod : MODS) {
            long adv = files("data/btcf_techtree/advancements/" + mod).size();
            assertTrue(adv >= 10, mod + " advancements: " + adv);
        }
        assertTrue(Files.exists(PACK.resolve("data/create/recipes/crafting/materials/andesite_alloy.json")));
        assertTrue(Files.exists(PACK.resolve("data/mekanism/recipes/metallurgic_infuser.json")));
        assertTrue(Files.exists(PACK.resolve("data/iceandfire/recipes/dragonforge/dragonsteel_fire_ingot.json")));
        assertTrue(Files.exists(PACK.resolve("data/tconstruct/recipes/smeltery/seared/seared_brick.json")));
    }

    @Test
    void steelIsOneTagAcrossMods() throws IOException {
        JsonObject tag = json(PACK.resolve("data/forge/tags/items/ingots/steel.json"));
        assertFalse(tag.get("replace").getAsBoolean());
        assertEquals("btcf:soulforged_steel_ingot", tag.getAsJsonArray("values").get(0).getAsJsonObject().get("id").getAsString());
    }
}
