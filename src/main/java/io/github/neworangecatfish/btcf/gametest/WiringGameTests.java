package io.github.neworangecatfish.btcf.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.BtcfInfo;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Cross-thread wiring checks: everything registered under btcf must have its client-side files (lang entry, blockstate,
 * item model). Many threads register content in parallel; this catches a missing file before a playtester does.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class WiringGameTests {
    private static JsonObject lang() throws Exception {
        try (InputStream in = WiringGameTests.class.getResourceAsStream("/assets/btcf/lang/en_us.json")) {
            JsonElement e = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            return e.getAsJsonObject();
        }
    }

    private static boolean has(String path) {
        return WiringGameTests.class.getResource("/" + path) != null;
    }

    /** Every btcf block, item and entity type has an English name. */
    @GameTest(template = "empty")
    public static void everyRegisteredThingHasAName(GameTestHelper helper) throws Exception {
        JsonObject lang = lang();
        List<String> missing = new ArrayList<>();
        ForgeRegistries.BLOCKS.getKeys().stream().filter(k -> k.getNamespace().equals(BtcfInfo.MOD_ID))
                .forEach(k -> check(lang, "block." + k.getNamespace() + "." + k.getPath(), missing));
        ForgeRegistries.ITEMS.getKeys().stream().filter(k -> k.getNamespace().equals(BtcfInfo.MOD_ID))
                .filter(k -> !ForgeRegistries.BLOCKS.containsKey(k))
                .forEach(k -> check(lang, "item." + k.getNamespace() + "." + k.getPath(), missing));
        ForgeRegistries.ENTITY_TYPES.getKeys().stream().filter(k -> k.getNamespace().equals(BtcfInfo.MOD_ID))
                .forEach(k -> check(lang, "entity." + k.getNamespace() + "." + k.getPath(), missing));
        helper.assertTrue(missing.isEmpty(), missing.size() + " names missing from en_us.json: " + missing);
        helper.succeed();
    }

    private static void check(JsonObject lang, String key, List<String> missing) {
        if (!lang.has(key)) {
            missing.add(key);
        }
    }

    /** Every btcf block has a blockstate file and every btcf item has an item model. */
    @GameTest(template = "empty")
    public static void everyRegisteredThingHasModels(GameTestHelper helper) {
        List<String> missing = new ArrayList<>();
        for (ResourceLocation k : ForgeRegistries.BLOCKS.getKeys()) {
            if (k.getNamespace().equals(BtcfInfo.MOD_ID) && !has("assets/btcf/blockstates/" + k.getPath() + ".json")) {
                missing.add("blockstate " + k.getPath());
            }
        }
        for (ResourceLocation k : ForgeRegistries.ITEMS.getKeys()) {
            if (k.getNamespace().equals(BtcfInfo.MOD_ID) && !has("assets/btcf/models/item/" + k.getPath() + ".json")) {
                missing.add("item model " + k.getPath());
            }
        }
        helper.assertTrue(missing.isEmpty(), missing.size() + " client files missing: " + missing);
        helper.succeed();
    }

    /** Informational: how many btcf ids and tags the recipes name that nobody registered yet. Never fails. */
    @GameTest(template = "empty")
    public static void recipeManifestCoverage(GameTestHelper helper) throws Exception {
        try (InputStream in = WiringGameTests.class.getResourceAsStream("/data/btcf/recipe_manifest.json")) {
            JsonObject m = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            int total = 0;
            int unregistered = 0;
            for (String id : m.getAsJsonObject("btcf_ids_referenced").keySet()) {
                total++;
                ResourceLocation rl = new ResourceLocation(id);
                if (!ForgeRegistries.ITEMS.containsKey(rl) && !ForgeRegistries.BLOCKS.containsKey(rl)) {
                    unregistered++;
                }
            }
            System.out.println("[btcf-wiring] recipe ids named: " + total + ", not registered yet: " + unregistered);
        }
        helper.succeed();
    }
}
