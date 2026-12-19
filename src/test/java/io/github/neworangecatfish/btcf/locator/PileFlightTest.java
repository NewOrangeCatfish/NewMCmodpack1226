package io.github.neworangecatfish.btcf.locator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PileFlightTest {
    @Test
    void farStructureGivesOneTwoFiftiethStepAndTheLifetimeGrowsWithDistance() {
        PileFlight f = PileFlight.locator(0, 70, 0, 5000, 0);
        assertEquals(5000 / 250.0, f.tx, 1e-9, "target is 1/250 of the way");
        assertEquals(70.1, f.ty, 1e-9);
        assertFalse(f.absolute);
        assertEquals(400, f.maxTimer, "(int) (200 + 5000/250 * 10)");
    }

    @Test
    void nearStructureUsesTheBiggerStepAndIsMarkedAbsolute() {
        PileFlight f = PileFlight.locator(0, 70, 0, 0, 200);
        assertEquals(200 / 50.0, f.tz, 1e-9);
        assertTrue(f.absolute);
        assertEquals(200 + (int) (200 / 250.0 * 10) + 100, f.maxTimer);
    }

    @Test
    void trailDriftsTowardsTheStructureAndEnds() {
        PileFlight f = PileFlight.locator(0, 70, 0, 1000, 0);
        int ticks = 0;
        while (!f.tick()) ticks++;
        assertTrue(f.x > 0.5, "moved towards +x, x = " + f.x);
        assertTrue(f.x <= f.tx + 1e-6, "never beyond the target step, x = " + f.x + " target " + f.tx);
        assertEquals(Math.abs(f.z) < 1e-6, true, "straight line");
        assertEquals(f.maxTimer, ticks, "ends after the lifetime");
    }

    @Test
    void soulSandTargetIsSixBlocksAheadOrTheStructureWhenClose() {
        PileFlight far = PileFlight.soulSand(0, 60, 0, 0, 100);
        assertEquals(6.0, far.tz, 1e-9);
        assertEquals(0.0, far.tx, 1e-9);
        assertEquals(80, far.maxTimer);
        PileFlight near = PileFlight.soulSand(0, 60, 0, 2, 1);
        assertEquals(2.0, near.tx, 1e-9);
        assertEquals(1.0, near.tz, 1e-9);
    }

    @Test
    void hoveringTrailStaysPut() {
        PileFlight f = PileFlight.soulSand(10, 60, 10, 10, 10);
        for (int i = 0; i < 80; i++) f.tick();
        assertEquals(10.0, f.x, 0.5);
        assertEquals(10.0, f.z, 0.5);
    }
}
