package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.time.MasterOfTime;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.ticks.LevelTicks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Master of Time freeze: scheduled block and fluid ticks wait while the world is frozen. */
@Mixin(LevelTicks.class)
public abstract class LevelTicksFreezeMixin<T> {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void btcf$freezeScheduledTicks(long gameTime, int maxTicks, BiConsumer<BlockPos, T> consumer, CallbackInfo ci) {
        if (MasterOfTime.worldFrozen()) {
            ci.cancel();
        }
    }
}
