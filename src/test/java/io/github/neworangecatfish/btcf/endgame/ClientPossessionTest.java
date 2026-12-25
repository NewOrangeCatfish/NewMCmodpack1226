package io.github.neworangecatfish.btcf.endgame;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.neworangecatfish.btcf.endgame.client.ClientPossession;
import org.junit.jupiter.api.Test;

class ClientPossessionTest {
    @Test
    void noSpinWithoutStart() {
        assertEquals(0.0F, ClientPossession.turns(null, 100L, 0.0F));
    }

    @Test
    void spinGrowsByEightThousandthsPerTick() {
        assertEquals(0.008F * 50, ClientPossession.turns(10L, 60L, 0.0F), 1e-5F);
        assertEquals(0.008F * 50.5F, ClientPossession.turns(10L, 60L, 0.5F), 1e-5F);
    }

    @Test
    void spinEndsAfter125Ticks() {
        assertEquals(0.0F, ClientPossession.turns(10L, 10L + 125L, 0.0F));
        assertEquals(0.0F, ClientPossession.turns(10L, 5L, 0.0F));
    }
}
