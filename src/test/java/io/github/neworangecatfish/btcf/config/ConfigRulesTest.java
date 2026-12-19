package io.github.neworangecatfish.btcf.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.neworangecatfish.btcf.item.ItemBuoyancy;
import io.github.neworangecatfish.btcf.power.PowerRules;
import io.github.neworangecatfish.btcf.worldgen.GhastSpawns;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** The pure rules behind the options that were defined but never read. */
class ConfigRulesTest {
    @Test
    void nauseaFactorScalesAroundTheDefault() {
        assertEquals(0.0F, ConfigRules.nauseaFactor(0));
        assertEquals(1.0F, ConfigRules.nauseaFactor(3));
        assertEquals(10.0F / 3.0F, ConfigRules.nauseaFactor(10), 1e-6);
        assertEquals(0.0F, ConfigRules.nauseaFactor(-2));
    }

    @Test
    void hardcoreHeartsInSurvivalOnlyWithTheOption() {
        assertTrue(ConfigRules.hardcoreHearts(true, false, false), "hardcore world always");
        assertTrue(ConfigRules.hardcoreHearts(false, true, true), "survival with the option");
        assertFalse(ConfigRules.hardcoreHearts(false, false, true), "survival without the option");
        assertFalse(ConfigRules.hardcoreHearts(false, true, false), "creative stays plain");
    }

    @Test
    void playerNamesModeZeroKeepsNameTags() {
        assertFalse(ConfigRules.hideOtherPlayerNameTags(0));
        assertTrue(ConfigRules.hideOtherPlayerNameTags(1));
        assertTrue(ConfigRules.hideOtherPlayerNameTags(2));
    }

    @Test
    void endTextSkipOnlyForTheCreditsScreenWhenOn() {
        assertTrue(ConfigRules.skipEndText(true, true));
        assertFalse(ConfigRules.skipEndText(false, true));
        assertFalse(ConfigRules.skipEndText(true, false));
    }

    @Test
    void gearBoxTurnOffDelayFollowsTheDrainOption() {
        assertEquals(9, PowerRules.gearBoxOffDelay(false));
        assertEquals(10, PowerRules.gearBoxOffDelay(true));
    }

    @Test
    void ghastNumbers() {
        assertEquals(50, GhastSpawns.weight(50, false));
        assertEquals(150, GhastSpawns.weight(50, true));
        assertEquals(20, GhastSpawns.chanceBound(false));
        assertTrue(GhastSpawns.chanceBound(true) < 20);
    }

    @Test
    void buoyancyFromTheGeneratedList() {
        assertEquals(ItemBuoyancy.Kind.BUOYANT, ItemBuoyancy.of(new ResourceLocation("btcf", "hemp_seeds")));
        assertEquals(ItemBuoyancy.Kind.NEUTRAL, ItemBuoyancy.of(new ResourceLocation("btcf", "glue")));
        assertEquals(ItemBuoyancy.Kind.SINKS, ItemBuoyancy.of(new ResourceLocation("btcf", "cement_bucket")));
        assertEquals(null, ItemBuoyancy.of(new ResourceLocation("minecraft", "stick")), "vanilla items keep vanilla behaviour");
        assertEquals(-0.5, ItemBuoyancy.verticalSpeed(ItemBuoyancy.Kind.SINKS, -0.5));
        assertEquals(ItemBuoyancy.SINK_SPEED, ItemBuoyancy.verticalSpeed(ItemBuoyancy.Kind.SINKS, 0.03));
        assertEquals(0.0, ItemBuoyancy.verticalSpeed(ItemBuoyancy.Kind.NEUTRAL, 0.03));
        assertEquals(0.03, ItemBuoyancy.verticalSpeed(ItemBuoyancy.Kind.BUOYANT, 0.03));
    }
}
