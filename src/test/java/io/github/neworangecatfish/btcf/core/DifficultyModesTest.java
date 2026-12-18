package io.github.neworangecatfish.btcf.core;

import static org.junit.jupiter.api.Assertions.*;

import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyModes;
import org.junit.jupiter.api.Test;

class DifficultyModesTest {
    private final DifficultyModes modes = DifficultyModes.get();

    @Test
    void fiveModesAndDefaultIsStandard() {
        assertEquals(5, modes.all().size());
        assertEquals("btw:standard", modes.defaultMode().id());
        for (DifficultyMode m : modes.all()) {
            assertEquals(57, m.paramCount(), m.id());
        }
    }

    @Test
    void standardDefaults() {
        DifficultyMode s = modes.byId("btw:standard");
        assertEquals(0, s.getInt(DifficultyMode.STATUS_EFFECT_OFFSET));
        assertEquals(1, s.getInt(DifficultyMode.STATUS_EFFECT_GAP));
        assertEquals(1.0, s.getDouble(DifficultyMode.HEALTH_REGEN_DELAY_MULTIPLIER));
        assertTrue(s.getBool(DifficultyMode.SHOULD_PLAYERS_HARDCORE_SPAWN));
        assertFalse(s.getBool(DifficultyMode.IS_RESTRICTED));
    }

    @Test
    void relaxedOverrides() {
        DifficultyMode r = modes.byId("btw:relaxed");
        assertEquals(2, r.getInt(DifficultyMode.STATUS_EFFECT_GAP));
        assertEquals(0.6, r.getDouble(DifficultyMode.HEALTH_REGEN_DELAY_MULTIPLIER), 1e-9);
        assertEquals(0.5, r.getDouble(DifficultyMode.HUNGER_INTENSIVE_ACTION_COST_MULTIPLIER), 1e-9);
        assertFalse(r.getBool(DifficultyMode.SHOULD_HC_RADIUS_INCREASE));
    }

    @Test
    void classicExtendsRelaxed() {
        DifficultyMode c = modes.byId("btw:classic");
        assertEquals(2, c.getInt(DifficultyMode.STATUS_EFFECT_OFFSET));
        assertEquals(10, c.getInt(DifficultyMode.STATUS_EFFECT_GAP));
        assertEquals(0.4, c.getDouble(DifficultyMode.HEALTH_REGEN_DELAY_MULTIPLIER), 1e-9);
        assertFalse(c.getBool(DifficultyMode.SHOULD_PLAYERS_HARDCORE_SPAWN));
        assertFalse(c.getBool(DifficultyMode.CAN_DIFFICULTY_BE_CHANGED));
        // inherited from relaxed
        assertFalse(c.getBool("ShouldAnimalsStarveToDeath"));
    }

    @Test
    void hostileAndLocked() {
        assertTrue(modes.byId("btw:hostile").getBool(DifficultyMode.SHOULD_NETHER_HAVE_GLOOM));
        DifficultyMode l = modes.byId("btw:hostile_locked");
        assertTrue(l.getBool(DifficultyMode.IS_RESTRICTED));
        assertTrue(l.getBool(DifficultyMode.SHOULD_NETHER_HAVE_GLOOM));
    }

    @Test
    void lookupByPartialPath() {
        assertEquals("btw:relaxed", modes.find("relaxed").id());
        assertEquals("btw:relaxed", modes.find("btw:relaxed").id());
        assertEquals("btw:classic", modes.find("cla").id());
        assertNull(modes.find("nonsense"));
        assertEquals("btw:standard", modes.byIdOrDefault("btw:unknown").id());
        assertEquals("btw:standard", modes.byIdOrDefault(null).id());
    }
}
