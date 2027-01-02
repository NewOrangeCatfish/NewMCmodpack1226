package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.client.GloomSky;
import io.github.neworangecatfish.btcf.nightmare.client.HellClient;
import io.github.neworangecatfish.btcf.nightmare.client.NightmareSky;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The client sky in Nightmare Mode, three rules:
 * <ul>
 *   <li>Hell event: the sky is red (colour of the Nightmare Mode Hell sky) while the server says Hell is on.</li>
 *   <li>Gloom night (a clear new moon night as in BTW, or in Nightmare Mode any night between the Wither and the dragon; this
 *       rule also applies with Nightmare Mode off): the lightmap reads the sky brightness from
 *       {@code ClientLevel.getSkyDarken(partialTick)}; it reads 0, so the moon lights nothing, as the server rule says.
 *       The server's light engine and mob spawning are not touched.</li>
 *   <li>Solar eclipse: the sky is black and the sky light is 0.4 of its usual strength (Nightmare Mode 1.1.6
 *       {@code WorldMixin}); {@code LevelRendererSkyMixin} swaps the sun for the eclipse.</li>
 * </ul>
 * The target is {@code ClientLevel}: {@code Level.getSkyDarken()} is a different method (no argument, returns an int) and an
 * injector aimed at it stops the client at startup. {@code MixinTargetGuardTest} checks every injector against its target.
 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelSkyMixin {
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void btcf$hellSky(Vec3 pos, float partialTick, CallbackInfoReturnable<Vec3> cir) {
        if (NightmareSky.eclipse((ClientLevel) (Object) this)) {
            cir.setReturnValue(Vec3.ZERO);
        } else if (HellClient.on()) {
            cir.setReturnValue(HellClient.tintSky(cir.getReturnValue()));
        }
    }

    @Inject(method = "getSkyDarken", at = @At("RETURN"), cancellable = true)
    private void btcf$eclipseLight(float partialTick, CallbackInfoReturnable<Float> cir) {
        if (NightmareSky.eclipse((ClientLevel) (Object) this)) {
            cir.setReturnValue(cir.getReturnValueF() * NightmareSky.ECLIPSE_SKY_LIGHT);
        }
    }

    @Inject(method = "getSkyDarken", at = @At("HEAD"), cancellable = true)
    private void btcf$gloomNight(float partialTick, CallbackInfoReturnable<Float> cir) {
        if (GloomSky.active((ClientLevel) (Object) this)) {
            cir.setReturnValue(0.0F);
        }
    }
}
