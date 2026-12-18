package io.github.neworangecatfish.nbtw.core;

import static org.junit.jupiter.api.Assertions.*;

import io.github.neworangecatfish.nbtw.core.status.StatusCategory;
import io.github.neworangecatfish.nbtw.core.status.StatusCombiner;
import io.github.neworangecatfish.nbtw.core.status.StatusEffectDef;
import io.github.neworangecatfish.nbtw.core.status.StatusLadders;
import org.junit.jupiter.api.Test;

class StatusLaddersTest {

    @Test
    void tableHas17Effects() {
        assertEquals(17, StatusLadders.defs().size());
        StatusEffectDef starving = StatusLadders.def(StatusCategory.HUNGER, 5);
        assertEquals("starving", starving.name());
        assertEquals("nausea", starving.potion());
        assertEquals("blindness", StatusLadders.def(StatusCategory.HEALTH, 5).potion());
        assertNull(StatusLadders.def(StatusCategory.FAT, 0));
    }

    @Test
    void hungerBandsStandard() {
        assertEquals(0, StatusLadders.hungerLevel(60, 0, 1, false));
        assertEquals(0, StatusLadders.hungerLevel(25, 0, 1, false));
        assertEquals(1, StatusLadders.hungerLevel(24, 0, 1, false));
        assertEquals(1, StatusLadders.hungerLevel(19, 0, 1, false));
        assertEquals(2, StatusLadders.hungerLevel(18, 0, 1, false));
        assertEquals(3, StatusLadders.hungerLevel(12, 0, 1, false));
        assertEquals(4, StatusLadders.hungerLevel(6, 0, 1, false));
        assertEquals(4, StatusLadders.hungerLevel(1, 0, 1, false));
        assertEquals(5, StatusLadders.hungerLevel(0, 0, 1, false));
    }

    @Test
    void hungerBandsRelaxedAndClassic() {
        // relaxed (0, 2): worst reachable is famished at food 0
        assertEquals(1, StatusLadders.hungerLevel(24, 0, 2, false));
        assertEquals(1, StatusLadders.hungerLevel(13, 0, 2, false));
        assertEquals(2, StatusLadders.hungerLevel(12, 0, 2, false));
        assertEquals(2, StatusLadders.hungerLevel(1, 0, 2, false));
        assertEquals(3, StatusLadders.hungerLevel(0, 0, 2, false));
        // classic (2, 10): only peckish at food 12 or less
        assertEquals(0, StatusLadders.hungerLevel(13, 2, 10, false));
        assertEquals(1, StatusLadders.hungerLevel(12, 2, 10, false));
        assertEquals(1, StatusLadders.hungerLevel(0, 2, 10, false));
    }

    @Test
    void healthBands() {
        assertEquals(0, StatusLadders.healthLevel(20f, 0, 1, false));
        assertEquals(0, StatusLadders.healthLevel(10.5f, 0, 1, false));
        assertEquals(1, StatusLadders.healthLevel(10f, 0, 1, false));
        assertEquals(1, StatusLadders.healthLevel(8.5f, 0, 1, false));
        assertEquals(2, StatusLadders.healthLevel(8f, 0, 1, false));
        assertEquals(3, StatusLadders.healthLevel(6f, 0, 1, false));
        assertEquals(4, StatusLadders.healthLevel(4f, 0, 1, false));
        assertEquals(5, StatusLadders.healthLevel(2f, 0, 1, false));
        assertEquals(5, StatusLadders.healthLevel(0.5f, 0, 1, false));
        // classic: hurt at 6 or less, nothing worse reachable above 0
        assertEquals(0, StatusLadders.healthLevel(7f, 2, 10, false));
        assertEquals(1, StatusLadders.healthLevel(6f, 2, 10, false));
        assertEquals(1, StatusLadders.healthLevel(1f, 2, 10, false));
    }

    @Test
    void fatBands() {
        assertEquals(0, StatusLadders.fatLevel(12f, 0, 1, false));
        assertEquals(1, StatusLadders.fatLevel(12.5f, 0, 1, false));
        assertEquals(1, StatusLadders.fatLevel(14f, 0, 1, false));
        assertEquals(2, StatusLadders.fatLevel(15f, 0, 1, false));
        assertEquals(3, StatusLadders.fatLevel(17f, 0, 1, false));
        assertEquals(4, StatusLadders.fatLevel(19f, 0, 1, false));
        assertEquals(4, StatusLadders.fatLevel(20f, 0, 1, false));
        // classic (2, 10): start 24, never reachable with saturation at most 20
        assertEquals(0, StatusLadders.fatLevel(20f, 2, 10, false));
    }

    @Test
    void creativeHasNoLadders() {
        assertEquals(0, StatusLadders.hungerLevel(0, 0, 1, true));
        assertEquals(0, StatusLadders.healthLevel(1, 0, 1, true));
        assertEquals(0, StatusLadders.fatLevel(20, 0, 1, true));
    }

    @Test
    void combineNothing() {
        StatusCombiner c = StatusCombiner.combine(new int[] {0, 0, 0, 0});
        assertEquals(1f, c.movement());
        assertEquals(1f, c.mining());
        assertEquals(1f, c.attack());
        assertFalse(c.noSprint());
        assertFalse(c.noJump());
    }

    @Test
    void combineTakesSmallestNonMultiplicativeTimesGloom() {
        // order: GLOOM, HUNGER, HEALTH, FAT
        // gloom 1 (x0.5 movement/mining), hungry 0.75, wounded 0.5, plump 1.0 -> smallest 0.5, times 0.5
        StatusCombiner c = StatusCombiner.combine(new int[] {1, 2, 3, 1});
        assertEquals(0.25f, c.movement(), 1e-6);
        assertEquals(0.25f, c.mining(), 1e-6);
        assertEquals(0.5f, c.attack(), 1e-6); // gloom does not touch attack
        assertTrue(c.noSprint());
        assertFalse(c.noJump());
    }

    @Test
    void jumpBlockedByFamishedCrippledObese() {
        assertTrue(StatusCombiner.combine(new int[] {0, 3, 0, 0}).noJump());
        assertFalse(StatusCombiner.combine(new int[] {0, 2, 0, 0}).noJump());
        assertTrue(StatusCombiner.combine(new int[] {0, 0, 4, 0}).noJump());
        assertFalse(StatusCombiner.combine(new int[] {0, 0, 3, 0}).noJump());
        assertTrue(StatusCombiner.combine(new int[] {0, 0, 0, 4}).noJump());
        assertFalse(StatusCombiner.combine(new int[] {0, 0, 0, 3}).noJump());
    }

    @Test
    void gloomAloneDoesNotBlockSprint() {
        StatusCombiner c = StatusCombiner.combine(new int[] {3, 0, 0, 0});
        assertFalse(c.noSprint());
        assertEquals(0.5f, c.movement());
    }

    @Test
    void peckishBlocksSprintButNotSpeed() {
        StatusCombiner c = StatusCombiner.combine(new int[] {0, 1, 0, 0});
        assertTrue(c.noSprint());
        assertEquals(1.0f, c.movement());
    }
}
