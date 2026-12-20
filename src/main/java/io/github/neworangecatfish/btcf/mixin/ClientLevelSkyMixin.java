package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.client.HellClient;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hell event on the client: the sky is red (colour of the Nightmare Mode Hell sky) while the server says Hell is on. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelSkyMixin {
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void btcf$hellSky(Vec3 pos, float partialTick, CallbackInfoReturnable<Vec3> cir) {
        if (HellClient.on()) {
            cir.setReturnValue(HellClient.tintSky(cir.getReturnValue()));
        }
    }
}
