package io.github.neworangecatfish.btcf.machine.recipe;

/** The five machine recipe systems of this package. {@code id} is the recipe type path (btcf:millstone ...). */
public enum MachineRecipeKind {
    MILLSTONE("millstone"),
    SAW("saw"),
    TURNTABLE("turntable"),
    HOPPER_FILTER("hopper_filter"),
    PISTON_PACKING("piston_packing");

    public final String id;

    MachineRecipeKind(String id) {
        this.id = id;
    }
}
