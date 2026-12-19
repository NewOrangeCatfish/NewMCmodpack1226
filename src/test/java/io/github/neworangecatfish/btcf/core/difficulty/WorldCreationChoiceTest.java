package io.github.neworangecatfish.btcf.core.difficulty;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class WorldCreationChoiceTest {
    @AfterEach
    void reset() {
        WorldCreationChoice.clear();
    }

    @Test
    void selectableModesLeaveOutTheRestrictedOne() {
        List<DifficultyMode> list = WorldCreationChoice.selectable(DifficultyModes.get());
        assertEquals(List.of("btw:standard", "btw:relaxed", "btw:hostile", "btw:classic"), list.stream().map(DifficultyMode::id).toList());
        assertFalse(list.stream().anyMatch(m -> m.getBool(DifficultyMode.IS_RESTRICTED)));
    }

    @Test
    void nextCyclesAndWraps() {
        DifficultyModes modes = DifficultyModes.get();
        List<DifficultyMode> list = WorldCreationChoice.selectable(modes);
        assertEquals("btw:relaxed", WorldCreationChoice.next(list, modes.byId("btw:standard")).id());
        assertEquals("btw:standard", WorldCreationChoice.next(list, modes.byId("btw:classic")).id());
        // a mode that is not in the list (the locked one) starts over at the first
        assertEquals("btw:standard", WorldCreationChoice.next(list, modes.byId("btw:hostile_locked")).id());
    }

    @Test
    void aChoiceIsConsumedOnceAndExpires() {
        DifficultyMode hostile = DifficultyModes.get().byId("btw:hostile");
        WorldCreationChoice.set(hostile, 1000L);
        assertEquals("btw:hostile", WorldCreationChoice.peek(2000L));
        assertEquals("btw:hostile", WorldCreationChoice.consume(2000L));
        assertNull(WorldCreationChoice.consume(2000L), "cleared by consume");
        WorldCreationChoice.set(hostile, 1000L);
        assertNull(WorldCreationChoice.peek(1000L + WorldCreationChoice.EXPIRY_NANOS + 1), "expired");
        WorldCreationChoice.set(hostile, 1000L);
        assertNotNull(WorldCreationChoice.peek(1000L + WorldCreationChoice.EXPIRY_NANOS));
    }
}
