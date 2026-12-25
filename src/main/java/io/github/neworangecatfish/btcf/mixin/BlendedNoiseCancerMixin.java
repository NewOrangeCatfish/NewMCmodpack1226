package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.core.nightmare.CancerTerrain;
import io.github.neworangecatfish.btcf.nightmare.CancerSession;
import io.github.neworangecatfish.btcf.nightmare.NightmareToggles;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Cancer Mode corrupts the 3D terrain noise, the successor of the 1.6 noise the source tampers with ({@link CancerTerrain}). */
@Mixin(BlendedNoise.class)
public abstract class BlendedNoiseCancerMixin {
    @Inject(method = "compute", at = @At("RETURN"), cancellable = true)
    private void btcf$corrupt(DensityFunction.FunctionContext context, CallbackInfoReturnable<Double> cir) {
        if (NightmareToggles.cancer()) {
            cir.setReturnValue(CancerTerrain.at(cir.getReturnValueD(), context.blockX(), context.blockY(), context.blockZ(),
                    CancerSession.intenseCorruption));
        }
    }
}
