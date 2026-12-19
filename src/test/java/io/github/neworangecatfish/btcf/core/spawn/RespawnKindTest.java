package io.github.neworangecatfish.btcf.core.spawn;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RespawnKindTest {
    @Test
    void classicModesAndBedsKeepThePlainLabel() {
        assertEquals(RespawnKind.NORMAL, RespawnKind.decide(false, false, false, true));
        assertEquals(RespawnKind.NORMAL, RespawnKind.decide(true, true, false, true));
    }

    @Test
    void aSoftRespawnReturnsToTheOldPlaceSoTheLabelStaysPlain() {
        assertEquals(RespawnKind.NORMAL, RespawnKind.decide(true, false, true, true));
    }

    @Test
    void hardcoreSpawnIsRandomOrNearby() {
        assertEquals(RespawnKind.RANDOM, RespawnKind.decide(true, false, false, false));
        assertEquals(RespawnKind.NEARBY, RespawnKind.decide(true, false, false, true));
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
