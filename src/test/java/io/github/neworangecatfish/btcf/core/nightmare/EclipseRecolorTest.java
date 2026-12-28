package io.github.neworangecatfish.btcf.core.nightmare;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.neworangecatfish.btcf.core.nightmare.EclipseRecolor.Look;
import org.junit.jupiter.api.Test;

class EclipseRecolorTest {
    private static int[] filled(int colour) {
        int[] px = new int[64 * 64];
        java.util.Arrays.fill(px, colour);
        return px;
    }

    @Test
    void everyLookKeepsSeeThroughPixelsAndLeavesTheSourceAlone() {
        for (Look look : Look.values()) {
            int[] source = filled(0xFF507040);
            source[0] = 0x00123456;
            int[] before = source.clone();
            int[] out = EclipseRecolor.apply(look, source, 64, 64, filled(0xFF000000), 0);
            assertArrayEquals(before, source, look.name());
            assertEquals(0x00123456, out[0], look.name());
            assertEquals(0xFF, out[100] >>> 24, look.name());
        }
    }

    @Test
    void theFaceIsPaintedOverFromTheBackOfTheHead() {
        int[] source = filled(0xFF969696);
        source[12 * 64 + 10] = 0xFF000000; // an eye
        int[] out = EclipseRecolor.apply(Look.SKELETON, source, 64, 64, null, 0);
        assertEquals(0xFF969696, out[12 * 64 + 10]);
    }

    @Test
    void thePigWearsTheCreepersFace() {
        int[] creeper = filled(0xFF80C080);
        creeper[11 * 64 + 10] = 0xFF000000;
        int[] out = EclipseRecolor.apply(Look.PIG, filled(0xFFF0A0A0), 64, 64, creeper, 0);
        assertNotEquals(out[0], out[11 * 64 + 10]);
        assertTrue((out[0] >> 8 & 255) > (out[0] >> 16 & 255), "green");
    }

    @Test
    void aSlimesColourGoesByItsSizeAndItsEyesStayDark() {
        int[] source = filled(0xFF70C060);
        source[0] = 0xFF101010;
        int[] small = EclipseRecolor.apply(Look.SLIME_SKIN, source, 64, 64, null, 1);
        int[] medium = EclipseRecolor.apply(Look.SLIME_SKIN, source, 64, 64, null, 2);
        assertNotEquals(small[1], medium[1]);
        assertEquals(0xFF000000, small[0]);
        assertEquals(0xFFFFFFFF, EclipseRecolor.apply(Look.SLIME_SKIN, source, 64, 64, null, 7)[0]);
    }

    @Test
    void theChickenChangesColourAndBackEvery90Ticks() {
        assertEquals(0, EclipseRecolor.chickenFrame(0));
        assertEquals(EclipseRecolor.CHICKEN_FRAMES - 1, EclipseRecolor.chickenFrame(45));
        assertEquals(EclipseRecolor.chickenFrame(10), EclipseRecolor.chickenFrame(80));
        assertEquals(EclipseRecolor.chickenFrame(3), EclipseRecolor.chickenFrame(93));
        int[] white = filled(0xFFF0F0F0);
        assertNotEquals(EclipseRecolor.apply(Look.CHICKEN, white, 64, 64, null, 0)[0],
                EclipseRecolor.apply(Look.CHICKEN, white, 64, 64, null, EclipseRecolor.CHICKEN_FRAMES - 1)[0]);
    }
}
