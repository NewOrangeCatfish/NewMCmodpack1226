package io.github.neworangecatfish.btcf.core.spawn;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RespawnKindTest {
    @Test
    void classicModesKeepThePlainLabel() {
        assertEquals(RespawnKind.NORMAL, RespawnKind.decide(false, false));
        assertEquals(RespawnKind.NORMAL, RespawnKind.decide(false, true));
    }

    @Test
    void hardcoreSpawnIsRandomUnlessTheLastAssignmentIsRecent() {
        assertEquals(RespawnKind.RANDOM, RespawnKind.decide(true, false));
        assertEquals(RespawnKind.NEARBY, RespawnKind.decide(true, true));
    }

    @Test
    void ordinalsRoundTripAndBadOnesAreNormal() {
        for (RespawnKind k : RespawnKind.values()) {
            assertEquals(k, RespawnKind.fromOrdinal(k.ordinal()));
        }
        assertEquals(RespawnKind.NORMAL, RespawnKind.fromOrdinal(9));
        assertEquals(RespawnKind.NORMAL, RespawnKind.fromOrdinal(-1));
    }
}
