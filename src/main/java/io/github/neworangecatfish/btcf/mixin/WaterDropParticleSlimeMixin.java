package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.client.SlimeRainClient;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.WaterDropParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Raindrops and splashes are green during Slime Rain (Nightmare Mode 1.1.6, MIT, EntityRainFXMixin). */
@Mixin(WaterDropParticle.class)
public abstract class WaterDropParticleSlimeMixin {
    @Inject(method = "<init>", at = @At("TAIL"))
    private void btcf$green(ClientLevel level, double x, double y, double z, CallbackInfo ci) {
        SlimeRainClient.tint((Particle) (Object) this);
    }
}
