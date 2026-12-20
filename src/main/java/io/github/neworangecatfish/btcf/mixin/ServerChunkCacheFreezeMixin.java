package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.time.MasterOfTime;
import net.minecraft.server.level.ServerChunkCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Master of Time freeze: no random ticks, no natural spawning and no custom spawners in a frozen world (chunk loading goes on). */
@Mixin(ServerChunkCache.class)
public abstract class ServerChunkCacheFreezeMixin {
    @Inject(method = "tickChunks", at = @At("HEAD"), cancellable = true)
    private void btcf$freezeChunks(CallbackInfo ci) {
        if (MasterOfTime.worldFrozen()) {
            ci.cancel();
        }
    }
}
