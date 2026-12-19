package io.github.neworangecatfish.btcf.core.endfight;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class EmperorRulesTest {
    @Test
    void hitsAbove20CountASixthOfTheExcess() {
        assertEquals(15f, EmperorRules.capHit(15f), 1e-6);
        assertEquals(20f, EmperorRules.capHit(20f), 1e-6);
        assertEquals(25f, EmperorRules.capHit(50f), 1e-6);
        assertEquals(20f + 4f / 6f, EmperorRules.capHit(24f), 1e-6);
    }

    @Test
    void riderOddsMatchTheSource() {
        int[] n = new int[EmperorRules.Rider.values().length];
        for (int i = 0; i < 10000; i++) {
            n[EmperorRules.rider(i / 10000f).ordinal()]++;
        }
        assertEquals(2000, n[EmperorRules.Rider.WITHER_SKELETON.ordinal()]);
        assertEquals(2000, n[EmperorRules.Rider.CHARGED_CREEPER.ordinal()]);
        assertEquals(1000, n[EmperorRules.Rider.DIRE_WOLF.ordinal()]);
        assertEquals(1000, n[EmperorRules.Rider.TNT.ordinal()]);
        assertEquals(300, n[EmperorRules.Rider.WITCH.ordinal()]);
        assertEquals(3700, n[EmperorRules.Rider.NONE.ordinal()]);
    }

    @Test
    void crystalLightningNumbers() {
        assertEquals(2 * 2 + 1 + 3, EmperorRules.crystalLightningDamage(2, 1), 1e-6);
        assertEquals(110, EmperorRules.slownessTicks(0));
        assertEquals(0, EmperorRules.slownessTicks(11));
        assertEquals(8, EmperorRules.slownessLevel(0, 2));
        assertEquals(0, EmperorRules.slownessLevel(10, 5));
        assertEquals(800 - 79 * 5, EmperorRules.fatigueTicks(5));
        assertEquals(260 - 25 * 4, EmperorRules.dazeTicks(4));
        assertEquals(800 - 75 * 3, EmperorRules.weaknessTicks(3));
        assertEquals(10, EmperorRules.steelPoints(true, true, true, true));
    }

    @Test
    void chargeRules() {
        assertEquals(100, EmperorRules.firstChargeCooldown(0));
        assertEquals(499, EmperorRules.firstChargeCooldown(399));
        assertEquals(399, EmperorRules.chargeCooldown(199));
        assertEquals(true, EmperorRules.startsCharge(true, false, 0, 0));
        assertEquals(false, EmperorRules.startsCharge(true, false, 0, 1));
        assertEquals(false, EmperorRules.startsCharge(false, false, 0, 0));
        assertEquals(false, EmperorRules.startsCharge(true, true, 0, 0));
        assertEquals(false, EmperorRules.startsCharge(true, false, 5, 0));
    }
}
