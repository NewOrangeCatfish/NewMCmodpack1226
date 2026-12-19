package io.github.neworangecatfish.btcf.core.endfight;

import java.util.ArrayList;
import java.util.List;

/**
 * State machine of the Elemental Trial (docs/END_FIGHT.md). Pure logic, no Minecraft classes. The Forge side calls
 * {@link #tick} every {@link #STEP} ticks and does what the returned commands say.
 * Kills persist ({@link #killedMask()}); wounds do not: with nobody in the End for {@link #EMPTY_RESET_TICKS} the trial
 * is reset and the living dragons are removed.
 */
public final class EndFightMachine {
    /** Ticks between two calls of {@link #tick}. */
    public static final int STEP = 20;
    /** Pause between the last elemental kill and the Ender Dragon. */
    public static final int INTERLUDE_TICKS = 200;
    /** Ticks with no player in the End after which the trial is reset. */
    public static final int EMPTY_RESET_TICKS = 3000;

    /** What the Forge side has to do. */
    public enum Command {
        /** Spawn every element that is not in {@link #killedMask()}. */
        SPAWN_MISSING,
        /** Announce the interlude (effects, message). */
        START_INTERLUDE,
        /** Let the vanilla dragon spawn. */
        RELEASE_EMPEROR,
        /** Remove the living elemental dragons and their boss bars. */
        RESET_TRIAL
    }

    private EndFightPhase phase = EndFightPhase.NOT_STARTED;
    private int killedMask;
    private int interludeLeft;
    private int emptyTicks;

    public EndFightPhase phase() {
        return phase;
    }

    public int killedMask() {
        return killedMask;
    }

    public int interludeLeft() {
        return interludeLeft;
    }

    public int emptyTicks() {
        return emptyTicks;
    }

    public boolean isDead(Element e) {
        return (killedMask & e.bit()) != 0;
    }

    /** Elements still alive in the trial. */
    public int aliveCount() {
        return Element.values().length - Element.count(killedMask);
    }

    public static EndFightMachine restore(EndFightPhase phase, int killedMask, int interludeLeft, int emptyTicks) {
        EndFightMachine m = new EndFightMachine();
        m.phase = phase;
        m.killedMask = killedMask & Element.ALL;
        m.interludeLeft = Math.max(0, interludeLeft);
        m.emptyTicks = Math.max(0, emptyTicks);
        return m;
    }

    /** The world finished the dragon fight without the trial (old world, or the dragon was already killed). */
    public void markDone() {
        phase = EndFightPhase.DONE;
        interludeLeft = 0;
        emptyTicks = 0;
    }

    /**
     * A trial dragon died. Returns {@link Command#START_INTERLUDE} when this was the last one, else null. Kills that
     * arrive outside the ELEMENTAL phase are remembered but change nothing else.
     */
    public Command killed(Element e) {
        killedMask |= e.bit();
        if (phase == EndFightPhase.ELEMENTAL && killedMask == Element.ALL) {
            phase = EndFightPhase.INTERLUDE;
            interludeLeft = INTERLUDE_TICKS;
            return Command.START_INTERLUDE;
        }
        return null;
    }

    /** The Ender Dragon died. */
    public void emperorKilled() {
        phase = EndFightPhase.DONE;
    }

    /**
     * One step of {@link #STEP} ticks.
     *
     * @param available   the trial is switched on and Ice and Fire provides all three dragons; when false nothing changes
     * @param playersInEnd number of players in the End dimension
     */
    public List<Command> tick(boolean available, int playersInEnd) {
        List<Command> out = new ArrayList<>(2);
        if (!available) {
            return out;
        }
        switch (phase) {
            case NOT_STARTED -> {
                if (playersInEnd > 0) {
                    emptyTicks = 0;
                    if (killedMask == Element.ALL) {
                        phase = EndFightPhase.INTERLUDE;
                        interludeLeft = INTERLUDE_TICKS;
                        out.add(Command.START_INTERLUDE);
                    } else {
                        phase = EndFightPhase.ELEMENTAL;
                        out.add(Command.SPAWN_MISSING);
                    }
                }
            }
            case ELEMENTAL -> {
                if (playersInEnd > 0) {
                    emptyTicks = 0;
                } else {
                    emptyTicks += STEP;
                    if (emptyTicks >= EMPTY_RESET_TICKS) {
                        phase = EndFightPhase.NOT_STARTED;
                        emptyTicks = 0;
                        out.add(Command.RESET_TRIAL);
                    }
                }
            }
            case INTERLUDE -> {
                interludeLeft -= STEP;
                if (interludeLeft <= 0) {
                    interludeLeft = 0;
                    phase = EndFightPhase.EMPEROR;
                    out.add(Command.RELEASE_EMPEROR);
                }
            }
            default -> {
            }
        }
        return out;
    }

    /** Should vanilla's dragon spawn code be held back right now? */
    public boolean holdsVanillaDragon(boolean available) {
        return available && phase.holdsVanillaDragon();
    }
}
