package io.github.neworangecatfish.btcf.heat;

import static org.junit.jupiter.api.Assertions.*;

import io.github.neworangecatfish.btcf.heat.logic.CampfireState;
import io.github.neworangecatfish.btcf.heat.logic.HeatMath;
import io.github.neworangecatfish.btcf.heat.logic.VesselCookState;
import io.github.neworangecatfish.btcf.heat.logic.VesselCookState.FireUnder;
import org.junit.jupiter.api.Test;

/** Pure-logic tests of the heat numbers. Every expected value is the number in data/machines.json. */
class HeatMathTest {
    @Test
    void fireFactorRange() {
        assertEquals(5, HeatMath.fireFactor(0));
        assertEquals(29, HeatMath.fireFactor(8));
        assertThrows(IllegalArgumentException.class, () -> HeatMath.fireFactor(9));
    }

    @Test
    void vesselCookTicks() {
        assertEquals(870, HeatMath.vesselCookTicks(5));
        assertEquals(150, HeatMath.vesselCookTicks(29));
    }

    @Test
    void explosionPower() {
        assertEquals(2f, HeatMath.explosionPower(0, 1, 0, 0)); // clamped up
        assertEquals(10f, HeatMath.explosionPower(64, 0, 0, 0));
        assertEquals(10f, HeatMath.explosionPower(64, 64, 64, 0)); // clamped down
        assertEquals(5f, HeatMath.explosionPower(0, 0, 0, 1)); // 4 floor plus 1 TNT
        assertEquals(7f, HeatMath.explosionPower(0, 0, 0, 3));
    }

    @Test
    void kilnTimes() {
        assertEquals(160, HeatMath.kilnStepTicks(0));
        assertEquals(40, HeatMath.kilnStepTicks(8));
        assertEquals(2560, HeatMath.kilnTotalTicks(8, 4));
        assertEquals(10240, HeatMath.kilnTotalTicks(0, 4));
        assertEquals(5120, HeatMath.kilnTotalTicks(8, 8));
        assertEquals(20480, HeatMath.kilnTotalTicks(0, 8));
    }

    @Test
    void furnaceAndOven() {
        // grind cut: cook times and burn times are half of BTW's, so items per fuel are unchanged
        assertEquals(200, HeatMath.furnaceCookTime(0));
        assertEquals(800, HeatMath.furnaceCookTime(2));
        assertEquals(1600, HeatMath.furnaceCookTime(3));
        assertEquals(800, HeatMath.ovenCookTime(0));
        assertEquals(3200, HeatMath.ovenCookTime(2));
        assertEquals(6400, HeatMath.ovenCookTime(3));
        assertEquals(1600, HeatMath.furnaceBurnTime(1600));
        assertEquals(6400, HeatMath.ovenBurnTime(1600));
        // one oak log (1600 raw, BTW 3200) still smelts exactly one ore chunk
        assertEquals(HeatMath.furnaceCookTime(3), HeatMath.furnaceBurnTime(1600));
    }

    @Test
    void ovenFuelIntake() {
        assertEquals(1, HeatMath.ovenFuelItemsToTake(0, 6400, 64)); // room 7100 holds one coal
        assertEquals(0, HeatMath.ovenFuelItemsToTake(4000, 6400, 64)); // level 5: no
        assertEquals(1, HeatMath.ovenFuelItemsToTake(1500, 10000, 64)); // too big, but level 2 or less: one item
        assertEquals(0, HeatMath.ovenFuelItemsToTake(1700, 10000, 64)); // level 3: no
        assertEquals(2, HeatMath.ovenFuelItemsToTake(0, 1600, 2)); // limited by the stack
    }

    @Test
    void campfireFuel() {
        assertEquals(25600, HeatMath.campfireFuelAdd(1600));
    }

    @Test
    void vesselProgressNeedsFire() {
        VesselCookState s = new VesselCookState();
        for (int i = 0; i < 100; i++) assertFalse(s.tick(FireUnder.NONE, 5, true));
        assertEquals(0, s.progress());
    }

    @Test
    void vesselCompletesAfterCeilTicks() {
        VesselCookState s = new VesselCookState();
        int ticks = 0;
        while (!s.tick(FireUnder.NORMAL, 29, true)) ticks++;
        assertEquals(HeatMath.vesselCookTicks(29) - 1, ticks); // 150th tick completes
        assertEquals(0, s.progress());
    }

    @Test
    void vesselWithoutRecipeStaysAtZero() {
        VesselCookState s = new VesselCookState();
        for (int i = 0; i < 50; i++) s.tick(FireUnder.NORMAL, 29, false);
        assertEquals(0, s.progress());
    }

    @Test
    void stokedCooldownPausesThenResets() {
        VesselCookState s = new VesselCookState();
        s.tick(FireUnder.STOKED, 20, true);
        s.tick(FireUnder.STOKED, 20, true);
        assertEquals(40, s.progress());
        assertEquals(20, s.cooldown());
        for (int i = 0; i < 19; i++) s.tick(FireUnder.NORMAL, 20, true); // paused
        assertEquals(40, s.progress());
        s.tick(FireUnder.NORMAL, 20, true); // cooldown ends: reset
        assertEquals(0, s.progress());
        s.tick(FireUnder.NORMAL, 20, true); // now normal cooking runs
        assertEquals(20, s.progress());
    }

    @Test
    void stokedArrivalAfterCooldownResetsNormalProgress() {
        VesselCookState s = new VesselCookState();
        for (int i = 0; i < 10; i++) s.tick(FireUnder.NORMAL, 10, true);
        assertEquals(100, s.progress());
        s.tick(FireUnder.STOKED, 10, true);
        assertEquals(10, s.progress()); // reset to 0 first, then one tick
    }

    @Test
    void campfireRainPutsOutWithoutSmouldering() {
        CampfireState c = new CampfireState();
        c.load(true, 3000, 300, 0);
        c.extinguish(false);
        assertEquals(0, c.smoulder());
        c.load(true, 3000, 300, 0);
        c.extinguish(true);
        assertEquals(CampfireState.SMOULDER_TICKS, c.smoulder());
    }

    @Test
    void campfireLevels() {
        CampfireState c = new CampfireState();
        assertEquals(0, c.level());
        c.addFuel(HeatMath.campfireFuelAdd(100)); // 1600 burn
        c.ignite();
        assertEquals(1, c.level()); // warm-up
        for (int i = 0; i < CampfireState.WARMUP_TICKS; i++) c.tick();
        assertEquals(2, c.level());
        c.load(true, 5000, 300, 0);
        assertEquals(3, c.level());
        c.tick();
        assertEquals(4998, c.burn()); // large burns 2 per tick
        c.load(true, 2500, 300, 0);
        c.tick();
        assertEquals(3, c.level()); // large until it falls below 2400
        c.load(true, 5000, 300, 0);
        c.load(true, 2402, 300, 0);
        c.tick(); // 2400 left: strictly above 2400 is needed to stay large
        assertEquals(2, c.level());
        c.load(true, 5000, 300, 0);
        c.load(true, 2403, 300, 0);
        c.tick();
        assertEquals(3, c.level()); // 2401 left, still large
        c.load(true, 450, 300, 0);
        c.tick();
        c.tick();
        c.tick();
        assertEquals(2, c.level());
        for (int i = 0; i < 100; i++) c.tick();
        assertEquals(1, c.level()); // under 400 burn: back to small
    }

    @Test
    void campfireSmoulderAndRelight() {
        CampfireState c = new CampfireState();
        c.load(true, 1, 500, 0);
        c.tick();
        assertFalse(c.lit());
        assertEquals(CampfireState.SMOULDER_TICKS, c.smoulder());
        assertEquals(0, c.level());
        c.addFuel(100);
        assertTrue(c.lit());
        assertEquals(1, c.level());
    }

    @Test
    void campfireFuelCap() {
        CampfireState c = new CampfireState();
        c.addFuel(1_000_000);
        assertEquals(HeatMath.CAMPFIRE_MAX_BURN, c.burn());
    }
}
