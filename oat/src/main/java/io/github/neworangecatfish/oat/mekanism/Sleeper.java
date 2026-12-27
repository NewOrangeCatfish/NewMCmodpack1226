package io.github.neworangecatfish.oat.mekanism;

import net.minecraft.world.level.chunk.LevelChunk;

/** What a mixin adds to every Mekanism machine block, so that {@link WallSleep} can stop and restart its ticking. */
public interface Sleeper {
    /** The chunk it was taken out of while asleep, null while awake. */
    LevelChunk oat$bed();

    void oat$setBed(LevelChunk chunk);
}
