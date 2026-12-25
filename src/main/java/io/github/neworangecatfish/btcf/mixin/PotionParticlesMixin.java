package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.config.BtcfConfig;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Client config {@code potion-particles} (Nightmare QoL Potion Particles, Nightmare Mode 1.1.6 EntityLivingBaseMixin): false drops the
 * swirl that potion effects put around a living thing. Same idea as the source, new code.
 */
@Mixin(LivingEntity.class)
public abstract class PotionParticlesMixin {
    @Redirect(method = "tickEffects", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private void btcf$potionParticles(Level level, ParticleOptions particle, double x, double y, double z, double dx, double dy, double dz) {
        if (BtcfConfig.potionParticles()) {
            level.addParticle(particle, x, y, z, dx, dy, dz);
        }
    }
}
