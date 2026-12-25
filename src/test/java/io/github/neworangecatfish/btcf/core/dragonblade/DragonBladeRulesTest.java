package io.github.neworangecatfish.btcf.core.dragonblade;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DragonBladeRulesTest {
    @Test
    void onlyWeakTargetsTakeMore() {
        assertEquals(15.0F, DragonBladeRules.damage(10.0F, true));
        assertEquals(10.0F, DragonBladeRules.damage(10.0F, false));
    }

    @Test
    void theCapacitorStopsWhenFull() {
        assertEquals(1, DragonBladeRules.afterStrike(0));
        assertEquals(DragonBladeRules.CAPACITOR_MAX, DragonBladeRules.afterStrike(DragonBladeRules.CAPACITOR_MAX));
    }
}
