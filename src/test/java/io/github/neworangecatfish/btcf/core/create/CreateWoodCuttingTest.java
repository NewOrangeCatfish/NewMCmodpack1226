package io.github.neworangecatfish.btcf.core.create;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CreateWoodCuttingTest {
    @Test
    void generatedVanillaAndBtwWoodRecipesAreLeftOut() {
        assertTrue(CreateWoodCutting.replaced("create", "cutting/runtime_generated/compat/minecraft/oak_planks_to_oak_door"));
        assertTrue(CreateWoodCutting.replaced("create",
                "cutting/runtime_generated/compat/create/tag_runtime_generated/compat/btcf/blood_wood_to_blood_wood_planks"));
        assertTrue(CreateWoodCutting.replaced("create", "cutting/bamboo_planks"));
    }

    @Test
    void otherRecipesStay() {
        assertFalse(CreateWoodCutting.replaced("create", "cutting/andesite_alloy"));
        assertFalse(CreateWoodCutting.replaced("create", "cutting/runtime_generated/compat/tconstruct/greenheart_log_to_planks"));
        assertFalse(CreateWoodCutting.replaced("btcf_techtree", "create/cutting/0000_oak_planks"));
    }
}
