package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads the server's tick clock (the time the next tick is due) so a GameTest can measure how long the loop gives each tick. */
@Mixin(MinecraftServer.class)
public interface MinecraftServerAccessor {
    @Accessor("nextTickTime")
    long btcf$nextTickTime();
}
