package io.github.neworangecatfish.btcf.core;

import static org.junit.jupiter.api.Assertions.*;

import io.github.neworangecatfish.btcf.core.spawn.HardcoreSpawnMath;
import java.util.Random;
import org.junit.jupiter.api.Test;

class HardcoreSpawnMathTest {
    @Test
    void progressMultiplierOrder() {
        assertEquals(1.0, HardcoreSpawnMath.progressMultiplier(false, false, false, true));
        assertEquals(1.5, HardcoreSpawnMath.progressMultiplier(true, false, false, true));
        assertEquals(2.0, HardcoreSpawnMath.progressMultiplier(true, true, false, true));
        assertEquals(2.5, HardcoreSpawnMath.progressMultiplier(true, true, true, true));
        assertEquals(2.5, HardcoreSpawnMath.progressMultiplier(false, false, true, true));
        assertEquals(1.0, HardcoreSpawnMath.progressMultiplier(true, true, true, false));
    }

    @Test
    void radii() {
        assertEquals(2000.0, HardcoreSpawnMath.outerRadius(1.0, false, true));
        assertEquals(1000.0, HardcoreSpawnMath.innerRadius(false, true));
        assertEquals(4000.0, HardcoreSpawnMath.innerRadius(true, true));
        assertEquals(8000.0, HardcoreSpawnMath.outerRadius(1.0, true, true));
        assertEquals(2000.0, HardcoreSpawnMath.outerRadius(1.0, true, false));
        assertEquals(5000.0, HardcoreSpawnMath.outerRadius(2.5, false, true));
    }

    @Test
    void softRespawnWindow() {
        assertTrue(HardcoreSpawnMath.isSoftRespawn(10000, 5000));
        assertFalse(HardcoreSpawnMath.isSoftRespawn(5000 + 10800, 5000));
        assertFalse(HardcoreSpawnMath.isSoftRespawn(10000, 0));
    }

    @Test
    void ringPointsStayInRing() {
        Random r = new Random(7);
        for (int i = 0; i < 10000; i++) {
            double[] p = HardcoreSpawnMath.pointInRing(1000, 2000, r.nextDouble(), r.nextDouble());
            double d = Math.hypot(p[0], p[1]);
            assertTrue(d >= 999.999 && d <= 2000.001, "d=" + d);
        }
    }

    @Test
    void ringIsUniformByArea() {
        // half the area of the ring is inside radius sqrt((1000^2 + 2000^2) / 2)
        Random r = new Random(11);
        double mid = Math.sqrt((1000.0 * 1000.0 + 2000.0 * 2000.0) / 2.0);
        int inner = 0, n = 20000;
        for (int i = 0; i < n; i++) {
            double[] p = HardcoreSpawnMath.pointInRing(1000, 2000, r.nextDouble(), r.nextDouble());
            if (Math.hypot(p[0], p[1]) < mid) inner++;
        }
        assertEquals(0.5, inner / (double) n, 0.02);
    }

    @Test
    void softRespawnFood() {
        assertEquals(54, HardcoreSpawnMath.softRespawnFood(60));
        assertEquals(24, HardcoreSpawnMath.softRespawnFood(28));
        assertEquals(20, HardcoreSpawnMath.softRespawnFood(20)); // never raised
    }
}
