package io.github.neworangecatfish.oat.mixin.drawing.options;

import io.github.neworangecatfish.oat.drawing.DrawingConfig;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Particles switched off are never taken in, so they cost neither ticking nor drawing. */
@Mixin(ParticleEngine.class)
public class ParticleEngineMixin {
    @Inject(method = "add(Lnet/minecraft/client/particle/Particle;)V", at = @At("HEAD"), cancellable = true)
    private void oat$noParticles(Particle particle, CallbackInfo ci) {
        if (!DrawingConfig.particles()) {
            ci.cancel();
        }
    }
}
