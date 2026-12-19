package io.github.neworangecatfish.btcf.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** The numbers in VanillaMaterials must be the ones in data/items.json (read from BTW's patch). */
class VanillaMaterialsTest {
    private static JsonObject data() throws Exception {
        return JsonParser.parseString(Files.readString(Path.of("data/items.json"))).getAsJsonObject();
    }

    @Test
    void toolTiersMatchTheData() throws Exception {
        JsonObject t = data().getAsJsonObject("tool_materials");
        String[][] names = {{"WOOD", "WOOD"}, {"STONE", "STONE"}, {"IRON", "IRON"}, {"DIAMOND", "EMERALD"}, {"GOLD", "GOLD"}};
        for (String[] n : names) {
            JsonObject d = t.getAsJsonObject(n[1]);
            VanillaMaterials.Tool m = VanillaMaterials.tool(n[0]);
            assertNotNull(m, n[0]);
            assertEquals(d.get("max_uses").getAsInt(), m.uses(), n[0] + " uses");
            assertEquals(d.get("efficiency").getAsFloat(), m.speed(), 0.0001F, n[0] + " speed");
            assertEquals(d.get("damage_bonus").getAsFloat(), m.damageBonus(), 0.0001F, n[0] + " damage");
            assertEquals(d.get("enchantability").getAsInt(), m.enchantability(), n[0] + " enchantability");
        }
    }

    @Test
    void armorMaterialsMatchTheData() throws Exception {
        JsonObject root = data();
        JsonObject a = root.getAsJsonObject("armor_materials");
        String[][] names = {{"LEATHER", "CLOTH"}, {"CHAIN", "CHAIN"}, {"IRON", "IRON"}, {"GOLD", "GOLD"}, {"DIAMOND", "DIAMOND"}};
        for (String[] n : names) {
            JsonObject d = a.getAsJsonObject(n[1]);
            VanillaMaterials.Armor m = VanillaMaterials.armor(n[0]);
            assertNotNull(m, n[0]);
            assertEquals(d.get("durability_factor").getAsInt(), m.durabilityFactor(), n[0] + " factor");
            assertEquals(d.get("enchantability").getAsInt(), m.enchantability(), n[0] + " enchantability");
        }
        for (var e : root.getAsJsonArray("armor_base_durability_by_slot")) {
            assertEquals(VanillaMaterials.ARMOR_BASE_DURABILITY, e.getAsInt());
        }
    }
}
