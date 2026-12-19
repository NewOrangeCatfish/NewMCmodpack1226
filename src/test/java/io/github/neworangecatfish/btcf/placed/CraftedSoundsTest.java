package io.github.neworangecatfish.btcf.placed;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class CraftedSoundsTest {
    @Test
    void curedMeatFizzesOncePerTickPerPlayer() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        assertTrue(CraftedSounds.fizzDue(a, 100));
        assertFalse(CraftedSounds.fizzDue(a, 100)); // shift-click crafting a stack: one fizz
        assertTrue(CraftedSounds.fizzDue(b, 100)); // another player
        assertTrue(CraftedSounds.fizzDue(a, 101)); // next tick
    }
}
