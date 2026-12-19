package io.github.neworangecatfish.btcf.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Numbers of api.crafting.FurnaceBurnTime: oak 400, spruce x3/4, birch x5/4, jungle x1/2. */
class VanillaFuelTest {
    @Test
    void plankTimesFollowOak() {
        assertEquals(400, VanillaFuel.burnTime("oak_planks"));
        assertEquals(300, VanillaFuel.burnTime("spruce_planks"));
        assertEquals(500, VanillaFuel.burnTime("birch_planks"));
        assertEquals(200, VanillaFuel.burnTime("jungle_planks"));
        assertEquals(12800, VanillaFuel.burnTime("blaze_rod"));
        assertEquals(-1, VanillaFuel.burnTime("coal"));
    }
}
