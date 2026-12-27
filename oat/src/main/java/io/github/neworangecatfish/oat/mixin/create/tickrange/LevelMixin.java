package io.github.neworangecatfish.oat.mixin.create.tickrange;

import io.github.neworangecatfish.oat.create.TickRangeCache;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Asks once per chunk, not once per machine, whether block entities there may tick. */
@Mixin(Level.class)
public abstract class LevelMixin {
    @Unique
    private TickRangeCache oat$tickRange;

    @Inject(method = "tickBlockEntities", at = @At("HEAD"))
    private void oat$newPass(CallbackInfo ci) {
        TickRangeCache.forget();
    }

    @Redirect(method = "tickBlockEntities", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;shouldTickBlocksAt(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean oat$inRange(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server)) {
            return level.shouldTickBlocksAt(pos);
        }
        TickRangeCache cache = oat$tickRange;
        if (cache == null) {
            oat$tickRange = cache = new TickRangeCache();
        }
        return cache.test(ChunkPos.asLong(pos), server::shouldTickBlocksAt);
    }
}
