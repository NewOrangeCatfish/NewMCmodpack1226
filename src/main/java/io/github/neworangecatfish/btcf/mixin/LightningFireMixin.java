package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.difficulty.ModeRules;
import net.minecraft.world.entity.LightningBolt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** BTW ShouldLightningStartFires: on Relaxed and Classic a lightning bolt lights no fire. */
@Mixin(LightningBolt.class)
public abstract class LightningFireMixin {
    @Inject(method = "spawnFire", at = @At("HEAD"), cancellable = true)
    private void btcf$noFire(int extra, CallbackInfo ci) {
        if (!ModeRules.lightningStartsFires) ci.cancel();
    }
}
