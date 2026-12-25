package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.player.MovementExhaustion;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** BTW: walking costs food, swimming costs more. Runs where vanilla counts the distance moved. */
@Mixin(Player.class)
public abstract class PlayerMovementMixin {
    @Inject(method = "checkMovementStatistics", at = @At("TAIL"))
    private void btcf$movementHunger(double dx, double dy, double dz, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer server) {
            MovementExhaustion.apply(server, dx, dy, dz);
        }
    }
}
