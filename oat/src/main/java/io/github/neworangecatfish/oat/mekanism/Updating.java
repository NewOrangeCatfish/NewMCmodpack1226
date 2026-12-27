package io.github.neworangecatfish.oat.mekanism;

/** Added to Mekanism's {@code Structure}: whether it still has a change to work through. */
public interface Updating {
    boolean oat$pending(long gameTime);
}
