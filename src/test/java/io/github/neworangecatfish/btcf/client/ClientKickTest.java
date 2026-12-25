package io.github.neworangecatfish.btcf.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ClientKickTest {
    @Test
    void swingIsAnArcThatReturnsToZero() {
        assertEquals(0.0F, ClientKick.swingAt(-1.0F));
        assertEquals(0.0F, ClientKick.swingAt(0.0F), 1e-6);
        assertEquals(ClientKick.PEAK, ClientKick.swingAt(ClientKick.TICKS / 2.0F), 1e-6);
        assertTrue(ClientKick.swingAt(2.0F) > 0.0F && ClientKick.swingAt(2.0F) < ClientKick.PEAK);
        assertEquals(0.0F, ClientKick.swingAt(ClientKick.TICKS));
    }
}
