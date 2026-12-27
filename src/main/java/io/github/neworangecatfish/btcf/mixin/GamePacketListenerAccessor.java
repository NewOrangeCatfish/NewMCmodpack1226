package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A rider of a moving platform stands on an entity, not on a block, so the server must not count them as floating. */
@Mixin(ServerGamePacketListenerImpl.class)
public interface GamePacketListenerAccessor {
    @Accessor("aboveGroundTickCount")
    void btcf$setAboveGroundTickCount(int ticks);
}
