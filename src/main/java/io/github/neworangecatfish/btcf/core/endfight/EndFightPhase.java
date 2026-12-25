package io.github.neworangecatfish.btcf.core.endfight;

/** Phases of the End fight (docs/END_FIGHT.md section 5.1). */
public enum EndFightPhase {
    /** Nobody has started the trial (or it was reset). */
    NOT_STARTED,
    /** The three elemental dragons are in the arena. */
    ELEMENTAL,
    /** All three are dead; short pause before the Ender Dragon. */
    INTERLUDE,
    /** The vanilla (adjusted) Ender Dragon may spawn and fight. */
    EMPEROR,
    /** The Ender Dragon was killed, or the world finished the fight before the trial existed. */
    DONE;

    /** True while the vanilla dragon must stay away because the trial still has to be fought. */
    public boolean holdsVanillaDragon() {
        return this == NOT_STARTED || this == ELEMENTAL || this == INTERLUDE;
    }
}
