package io.github.neworangecatfish.oat.mixin.create.tickrange;

import io.github.neworangecatfish.oat.create.TickRangeCache;
import net.minecraft.server.level.TickingTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A chunk's ticking level changed, maybe in the middle of a pass: forget what was remembered. */
@Mixin(TickingTracker.class)
public abstract class TickingTrackerMixin {
    @Inject(method = "setLevel", at = @At("HEAD"))
    private void oat$levelChanged(long chunk, int level, CallbackInfo ci) {
        TickRangeCache.forget();
    }
}
