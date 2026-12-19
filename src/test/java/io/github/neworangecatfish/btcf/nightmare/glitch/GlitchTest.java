package io.github.neworangecatfish.btcf.nightmare.glitch;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import org.junit.jupiter.api.Test;

class GlitchTest {
    @Test
    void garbageHasExactLengthAndIsNotConstant() {
        for (int len : new int[] {1, 8, 240, 1024}) {
            assertEquals(len, GlitchText.garbage(new Random(len), len).length());
        }
        assertEquals("", GlitchText.garbage(new Random(1), 0));
        assertNotEquals(GlitchText.garbage(new Random(1), 200), GlitchText.garbage(new Random(2), 200));
        assertEquals(GlitchText.garbage(new Random(5), 200), GlitchText.garbage(new Random(5), 200), "same seed, same text");
    }

    @Test
    void timelineEndsOnItsOwn() {
        assertEquals(GlitchEffect.Phase.DONE, GlitchEffect.phase(-1));
        assertEquals(GlitchEffect.Phase.GARBLE, GlitchEffect.phase(0));
        assertEquals(GlitchEffect.Phase.GARBLE, GlitchEffect.phase(GlitchEffect.GARBLE_TICKS - 1));
        assertEquals(GlitchEffect.Phase.FAKE_DISCONNECT, GlitchEffect.phase(GlitchEffect.GARBLE_TICKS));
        assertEquals(GlitchEffect.Phase.FADE, GlitchEffect.phase(GlitchEffect.GARBLE_TICKS + GlitchEffect.DISCONNECT_TICKS));
        assertEquals(GlitchEffect.Phase.DONE, GlitchEffect.phase(GlitchEffect.TOTAL_TICKS));
        assertTrue(GlitchEffect.TOTAL_TICKS <= 200, "the scare never lasts more than 10 seconds");
    }

    @Test
    void panelFadesFromOneToZero() {
        assertEquals(0.0F, GlitchEffect.panelAlpha(0));
        assertEquals(1.0F, GlitchEffect.panelAlpha(GlitchEffect.GARBLE_TICKS));
        int fadeStart = GlitchEffect.GARBLE_TICKS + GlitchEffect.DISCONNECT_TICKS;
        assertEquals(1.0F, GlitchEffect.panelAlpha(fadeStart));
        assertTrue(GlitchEffect.panelAlpha(fadeStart + GlitchEffect.FADE_TICKS - 1) < 0.1F);
        assertEquals(0.0F, GlitchEffect.panelAlpha(GlitchEffect.TOTAL_TICKS));
    }

    @Test
    void nightmareNumbers() {
        assertEquals(16.0, GlitchEffect.health(0));
        assertEquals(22.0, GlitchEffect.health(3));
        assertEquals(80, GlitchEffect.FUSE);
        assertEquals(10, GlitchEffect.SPAWN_ODDS);
    }
}
