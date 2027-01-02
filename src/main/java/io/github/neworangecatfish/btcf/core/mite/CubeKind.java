package io.github.neworangecatfish.btcf.core.mite;

/** The four acid cubes, mildest first. */
public enum CubeKind {
    JELLY(1),
    BLOB(2),
    OOZE(2),
    PUDDING(3);

    private final int extraDamage;

    CubeKind(int extraDamage) {
        this.extraDamage = extraDamage;
    }

    /** Damage on top of a plain slime of the same size. */
    public int extraDamage() {
        return extraDamage;
    }

    /** Ooze and pudding eat wood, leather and common metals; jelly and blob only eat what was once alive. */
    public boolean strongAcid() {
        return this == OOZE || this == PUDDING;
    }
}
