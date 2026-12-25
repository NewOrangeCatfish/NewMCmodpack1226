package io.github.neworangecatfish.btcf.core;

import io.github.neworangecatfish.btcf.core.nightmare.CancerTerrain;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CancerTerrainTest {
    private static final double UNIT = 1.0 / CancerTerrain.RAW_PER_UNIT;

    @Test
    void mostSpotsGetThreeTimesTheNoise() {
        assertEquals(0.3, CancerTerrain.warp(0.1, 0, false, 0), 1e-12);
        assertEquals(0.3, CancerTerrain.warp(0.1, 89, false, 0), 1e-12);
        // intense corruption keeps fewer of them plain
        assertEquals(0.3, CancerTerrain.warp(0.1, 78, true, 0), 1e-12);
        assertTrue(CancerTerrain.warp(0.1, 79, true, 0) != CancerTerrain.warp(0.1, 79, false, 0));
    }

    @Test
    void theRareKindsFollowTheSource() {
        // 100 raw units: the power kind (100 * 1.1) ^ 1.35 * 6, over 80 halved
        double raw = Math.pow(110, 1.35) * 6;
        assertEquals((80 + (raw - 80) * 0.5) * UNIT, CancerTerrain.warp(100 * UNIT, 90, false, 0), 1e-12);
        assertEquals(100 * (1 + 0.5 * 1.15) * 3 * UNIT, CancerTerrain.warp(100 * UNIT, 92, false, 0.5), 1e-12);
        assertEquals(Math.tan(40) * 7 * UNIT, CancerTerrain.warp(100 * UNIT, 95, false, 0), 1e-12);
        assertEquals(Math.sin(1000) * 10 * UNIT, CancerTerrain.warp(100 * UNIT, 97, false, 0), 1e-12);
    }

    @Test
    void theResultStaysInBounds() {
        for (int roll = 0; roll < 100; roll++) {
            for (double v : new double[] {-3, -0.5, 0, 0.5, 3}) {
                for (boolean intense : new boolean[] {false, true}) {
                    assertTrue(Math.abs(CancerTerrain.warp(v, roll, intense, 1)) <= CancerTerrain.LIMIT, roll + " " + v);
                }
            }
        }
    }

    @Test
    void aChunkIsDrawnOnceUnlessIntense() {
        // a chunk that drew the plain kind is plain everywhere, so a chunk seam never depends on the order of generation
        for (int cx = 0; cx < 40; cx++) {
            double first = CancerTerrain.at(0.1, cx * 16, 0, 0, false);
            if (first == CancerTerrain.warp(0.1, 0, false, 0)) {
                assertEquals(first, CancerTerrain.at(0.1, cx * 16 + 12, 64, 8, false), 0.0);
            }
            assertEquals(first, CancerTerrain.at(0.1, cx * 16, 0, 0, false), 0.0);
        }
    }
}
