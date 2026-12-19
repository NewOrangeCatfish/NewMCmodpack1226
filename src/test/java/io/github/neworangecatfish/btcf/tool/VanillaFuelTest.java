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

    @Test
    void logsAreFourPlanksAndWoodBasedBlocksTwoHundred() {
        assertEquals(1600, VanillaFuel.burnTime("oak_log"));
        assertEquals(1200, VanillaFuel.burnTime("spruce_log"));
        assertEquals(2000, VanillaFuel.burnTime("birch_wood"));
        assertEquals(800, VanillaFuel.burnTime("stripped_jungle_log"));
        assertEquals(300, VanillaFuel.burnTime("oak_stairs"));
        assertEquals(200, VanillaFuel.burnTime("oak_slab"));
        assertEquals(200, VanillaFuel.burnTime("bookshelf"));
        assertEquals(200, VanillaFuel.burnTime("birch_fence_gate"));
        assertEquals(500, VanillaFuel.burnTime("oak_boat"));
        assertEquals(150, VanillaFuel.burnTime("bow"));
        assertEquals(50, VanillaFuel.burnTime("stick"));
        assertEquals(25, VanillaFuel.burnTime("oak_sapling"));
        assertEquals(10, VanillaFuel.burnTime("dandelion"));
        assertEquals(0, VanillaFuel.burnTime("oak_door"));
        assertEquals(0, VanillaFuel.burnTime("white_wool"));
    }
}
