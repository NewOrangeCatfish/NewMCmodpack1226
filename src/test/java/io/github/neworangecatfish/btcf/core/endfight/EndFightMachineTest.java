package io.github.neworangecatfish.btcf.core.endfight;

import static org.junit.jupiter.api.Assertions.*;

import io.github.neworangecatfish.btcf.core.endfight.EndFightMachine.Command;
import java.util.List;
import org.junit.jupiter.api.Test;

class EndFightMachineTest {
    @Test
    void firstPlayerStartsTheTrialAndSpawnsMissingDragons() {
        EndFightMachine m = new EndFightMachine();
        assertEquals(List.of(), m.tick(true, 0));
        assertEquals(EndFightPhase.NOT_STARTED, m.phase());
        assertEquals(List.of(Command.SPAWN_MISSING), m.tick(true, 1));
        assertEquals(EndFightPhase.ELEMENTAL, m.phase());
        assertEquals(List.of(), m.tick(true, 2));
    }

    @Test
    void nothingHappensWhenTheTrialIsNotAvailable() {
        EndFightMachine m = new EndFightMachine();
        assertEquals(List.of(), m.tick(false, 3));
        assertEquals(EndFightPhase.NOT_STARTED, m.phase());
        assertFalse(m.holdsVanillaDragon(false));
        assertTrue(m.holdsVanillaDragon(true));
    }

    @Test
    void lastKillStartsTheInterludeThenReleasesTheEmperor() {
        EndFightMachine m = new EndFightMachine();
        m.tick(true, 1);
        assertNull(m.killed(Element.FIRE));
        assertNull(m.killed(Element.ICE));
        assertEquals(1, m.aliveCount());
        assertEquals(Command.START_INTERLUDE, m.killed(Element.LIGHTNING));
        assertEquals(EndFightPhase.INTERLUDE, m.phase());
        assertTrue(m.holdsVanillaDragon(true));
        int steps = EndFightMachine.INTERLUDE_TICKS / EndFightMachine.STEP;
        for (int i = 0; i < steps - 1; i++) {
            assertEquals(List.of(), m.tick(true, 1));
        }
        assertEquals(List.of(Command.RELEASE_EMPEROR), m.tick(true, 1));
        assertEquals(EndFightPhase.EMPEROR, m.phase());
        assertFalse(m.holdsVanillaDragon(true));
        m.emperorKilled();
        assertEquals(EndFightPhase.DONE, m.phase());
        assertFalse(m.holdsVanillaDragon(true));
    }

    @Test
    void emptyEndResetsButKillsPersist() {
        EndFightMachine m = new EndFightMachine();
        m.tick(true, 1);
        m.killed(Element.ICE);
        int steps = EndFightMachine.EMPTY_RESET_TICKS / EndFightMachine.STEP;
        for (int i = 0; i < steps - 1; i++) {
            assertEquals(List.of(), m.tick(true, 0));
        }
        assertEquals(List.of(Command.RESET_TRIAL), m.tick(true, 0));
        assertEquals(EndFightPhase.NOT_STARTED, m.phase());
        assertTrue(m.isDead(Element.ICE));
        assertEquals(List.of(Command.SPAWN_MISSING), m.tick(true, 1));
        assertEquals(2, m.aliveCount());
    }

    @Test
    void aPlayerComingBackStopsTheResetCountdown() {
        EndFightMachine m = new EndFightMachine();
        m.tick(true, 1);
        for (int i = 0; i < 50; i++) {
            m.tick(true, 0);
        }
        assertTrue(m.emptyTicks() > 0);
        m.tick(true, 1);
        assertEquals(0, m.emptyTicks());
    }

    @Test
    void allDeadBeforeTheResetGoesStraightToTheInterlude() {
        EndFightMachine m = EndFightMachine.restore(EndFightPhase.NOT_STARTED, Element.ALL, 0, 0);
        assertEquals(List.of(Command.START_INTERLUDE), m.tick(true, 1));
        assertEquals(EndFightPhase.INTERLUDE, m.phase());
    }

    @Test
    void doneWorldsStayDone() {
        EndFightMachine m = new EndFightMachine();
        m.markDone();
        assertEquals(List.of(), m.tick(true, 5));
        assertEquals(EndFightPhase.DONE, m.phase());
        assertFalse(m.holdsVanillaDragon(true));
    }

    @Test
    void restoreKeepsTheStateWithinRange() {
        EndFightMachine m = EndFightMachine.restore(EndFightPhase.INTERLUDE, 255, -4, -1);
        assertEquals(Element.ALL, m.killedMask());
        assertEquals(0, m.interludeLeft());
        assertEquals(0, m.emptyTicks());
    }
}
