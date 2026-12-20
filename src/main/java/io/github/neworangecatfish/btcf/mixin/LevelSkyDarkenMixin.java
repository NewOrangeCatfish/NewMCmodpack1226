package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.client.GloomSky;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nightmare gloom night on the client: the lightmap reads the sky brightness from {@code Level.getSkyDarken}; on a gloom night
 * (new moon, or any night between the Wither and the dragon) it reads 0, so the moon lights nothing, as the server rule says.
 * Only the client level is touched; the server's light engine and mob spawning are not.
 */
@Mixin(Level.class)
public abstract class LevelSkyDarkenMixin {
    @Inject(method = "getSkyDarken", at = @At("HEAD"), cancellable = true)
    private void btcf$gloomNight(float partialTick, CallbackInfoReturnable<Float> cir) {
        Level self = (Level) (Object) this;
        if (self.isClientSide && GloomSky.active(self)) {
            cir.setReturnValue(0.0F);
        }
    }
}
