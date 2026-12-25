package io.github.neworangecatfish.btcf.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.machine.menu.MachineMenuKind;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Pure checks of the machine resources and constants (no Minecraft bootstrap needed). */
class MachineResourcesTest {
    private static final List<String> BLOCKS = List.of("millstone", "saw", "turntable", "hopper", "block_dispenser", "detector_block",
            "lens", "buddy_block", "light_block");

    private JsonObject json(String path) throws IOException {
        try (InputStream in = getClass().getResourceAsStream(path)) {
            assertNotNull(in, path + " is missing");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private boolean exists(String path) throws IOException {
        try (InputStream in = getClass().getResourceAsStream(path)) {
            return in != null;
        }
    }

    @Test
    void everyMachineBlockHasStateLootItemModelAndName() throws IOException {
        JsonObject lang = json("/assets/btcf/lang/en_us.json");
        for (String b : BLOCKS) {
            assertTrue(exists("/assets/btcf/blockstates/" + b + ".json"), "blockstate " + b);
            assertTrue(exists("/assets/btcf/models/item/" + b + ".json"), "item model " + b);
            assertTrue(exists("/data/btcf/loot_tables/blocks/" + b + ".json"), "loot table " + b);
            assertTrue(lang.has("block.btcf." + b), "lang name " + b);
        }
        assertTrue(exists("/assets/btcf/blockstates/detector_logic.json"), "helper block has a blockstate");
        assertFalse(exists("/data/btcf/loot_tables/blocks/detector_logic.json"), "helper block drops nothing");
    }

    @Test
    void everyModelTextureIsPresent() throws IOException {
        for (String model : List.of("millstone", "millstone_powered", "saw", "saw_powered", "turntable", "hopper", "block_dispenser",
                "detector_block", "detector_block_on", "buddy_block", "buddy_block_on", "lens", "lens_lit", "light_block", "light_block_lit")) {
            JsonObject m = json("/assets/btcf/models/block/" + model + ".json");
            if (m.has("textures")) {
                for (var e : m.getAsJsonObject("textures").entrySet()) {
                    String ref = e.getValue().getAsString();
                    if (ref.startsWith("btcf:")) {
                        assertTrue(exists("/assets/btcf/textures/" + ref.substring(5) + ".png"), model + " texture " + ref);
                    }
                }
            }
        }
    }

    @Test
    void blockstatesUseTheSharedPoweredProperty() throws IOException {
        for (String b : List.of("millstone", "saw", "turntable", "hopper")) {
            String states = json("/assets/btcf/blockstates/" + b + ".json").getAsJsonObject("variants").keySet().toString();
            assertTrue(states.contains("powered="), b + " blockstate keys use powered, was " + states);
            assertFalse(states.contains("mech_on"), b + " has no private mech_on property");
        }
    }

    @Test
    void menuKindsMatchTheBtwSlotCounts() {
        assertEquals(1, MachineMenuKind.MILLSTONE.size);
        assertEquals(19, MachineMenuKind.HOPPER.size);
        assertEquals(16, MachineMenuKind.BLOCK_DISPENSER.size);
        assertEquals(1, MachineMenuKind.HOPPER.slotLimit.applyAsInt(18));
        assertEquals(64, MachineMenuKind.HOPPER.slotLimit.applyAsInt(0));
        assertEquals(1, MachineMenuKind.MILLSTONE.slotLimit.applyAsInt(0));
    }

    @Test
    void machineScreensUseTheBtwLayouts() {
        MachineMenuKind k = MachineMenuKind.BLOCK_DISPENSER;
        assertEquals(53, k.slotX(0));
        assertEquals(17, k.slotY(0));
        assertEquals(53 + 3 * 18, k.slotX(15));
        assertEquals(17 + 3 * 18, k.slotY(15));
        assertEquals(102, k.inventoryY());
        assertEquals(160, k.hotbarY());
        assertEquals(184, k.imageHeight());
        MachineMenuKind h = MachineMenuKind.HOPPER;
        assertEquals(10, h.displayedCount(), "slots 0 to 8 and the filter");
        assertEquals(18, h.displayed()[9]);
        assertEquals(9, h.filterMenuIndex());
        assertEquals(62, h.slotX(0));
        assertEquals(60, h.slotY(0));
        assertEquals(62 + 2 * 18, h.slotX(8));
        assertEquals(60 + 2 * 18, h.slotY(8));
        assertEquals(80, h.slotX(9));
        assertEquals(37, h.slotY(9));
        assertEquals(129, h.inventoryY());
        assertEquals(187, h.hotbarY());
        assertEquals(211, h.imageHeight());
        MachineMenuKind m = MachineMenuKind.MILLSTONE;
        assertEquals(1, m.displayedCount());
        assertEquals(80, m.slotX(0));
        assertEquals(45, m.slotY(0));
        for (MachineMenuKind kind : MachineMenuKind.values()) {
            assertNotNull(getClass().getResource("/assets/btcf/textures/gui/" + kind.texture() + ".png"), kind.texture());
        }
    }
}
