package io.github.neworangecatfish.oat.mekanism;

/** Added to multiblock walls and glass: what the block last told the players about the shape it is part of. */
public interface ToldFormed {
    /** Walls: whether the block has seen the shape formed. */
    default boolean oat$toldFormed() {
        return false;
    }

    /** Glass: the kind of multiblock it last showed, or null. */
    default String oat$shownAs() {
        return null;
    }
}
