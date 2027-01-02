package io.github.neworangecatfish.btcf.core.nightmare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.neworangecatfish.btcf.core.hunger.ArmorWeight;
import io.github.neworangecatfish.btcf.fishing.BaitedFishing;
import org.junit.jupiter.api.Test;

class NightmareCheckRulesTest {
    @Test void bloodmareIsEveryNightFromTheStart() {
        assertTrue(NightmareRules.isBloodMoon(NightmareStage.PRE_HARDMODE, true, 18000, 3, true));
        assertFalse(NightmareRules.isBloodMoon(NightmareStage.PRE_HARDMODE, true, 18000, 0, false));
    }

    @Test void fullMoonNightFishingOdds() {
        assertEquals(150, BaitedFishing.nightmareDenominator(18000, 0, false, false, false));
        assertEquals(187, BaitedFishing.nightmareDenominator(18000, 0, false, false, true));
        assertEquals(93, BaitedFishing.nightmareDenominator(18000, 0, false, true, false));
        assertEquals(6000, BaitedFishing.nightmareDenominator(18000, 3, false, false, false));
        assertEquals(3000, BaitedFishing.nightmareDenominator(18000, 3, false, false, true));
        assertEquals(1500, BaitedFishing.nightmareDenominator(6000, 3, false, false, true));
    }

    @Test void ironRodRollsInASmallRange() {
        assertEquals(800, NightmareFishingRules.range(0, 1, true));
        assertEquals(400, NightmareFishingRules.range(0, 0, true));
        assertEquals(4000, NightmareFishingRules.range(0, 1, false));
    }

    @Test void zombieIronToolsAndSkeletonBlows() {
        assertEquals(0.05F, MobScaling.zombieIronToolChance(0, true), 1e-6);
        assertEquals(0.08F, MobScaling.zombieIronToolChance(1, false), 1e-6);
        assertEquals(0.17F, MobScaling.zombieIronToolChance(2, true), 1e-6);
        assertEquals(0.3F, MobScaling.zombieIronToolChance(3, false), 1e-6);
        assertEquals(4.0, MobScaling.skeletonMeleeDamage(0), 1e-9);
        assertEquals(7.0, MobScaling.skeletonMeleeDamage(3), 1e-9);
    }

    @Test void bloodArmourWeighsTen() {
        assertEquals(10, ArmorWeight.weightOf("nm_blood_helmet") + ArmorWeight.weightOf("nm_blood_chestplate")
                + ArmorWeight.weightOf("nm_blood_leggings") + ArmorWeight.weightOf("nm_blood_boots"));
    }
}
