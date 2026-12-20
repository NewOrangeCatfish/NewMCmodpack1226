package io.github.neworangecatfish.btcf.worldgen_gate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.entity.MobSpawnType;
import org.junit.jupiter.api.Test;

class IceAndFireSpawnGateTest {
    @Test
    void iceAndFireCreaturesDoNotSpawnOnTheirOwnBeforeTheDragonDies() {
        assertTrue(IceAndFireSpawnGate.denies("iceandfire", false, false, MobSpawnType.NATURAL));
        assertTrue(IceAndFireSpawnGate.denies("iceandfire", false, false, MobSpawnType.CHUNK_GENERATION));
        assertFalse(IceAndFireSpawnGate.denies("iceandfire", true, false, MobSpawnType.NATURAL), "after the dragon");
        assertFalse(IceAndFireSpawnGate.denies("iceandfire", false, true, MobSpawnType.NATURAL), "the End fight is not touched");
        assertFalse(IceAndFireSpawnGate.denies("iceandfire", false, false, MobSpawnType.SPAWN_EGG));
        assertFalse(IceAndFireSpawnGate.denies("iceandfire", false, false, MobSpawnType.COMMAND));
        assertFalse(IceAndFireSpawnGate.denies("minecraft", false, false, MobSpawnType.NATURAL));
        assertFalse(IceAndFireSpawnGate.denies("btcf", false, false, MobSpawnType.NATURAL));
    }
}
