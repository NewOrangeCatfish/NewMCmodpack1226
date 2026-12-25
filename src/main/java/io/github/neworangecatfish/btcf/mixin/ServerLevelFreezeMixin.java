package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.time.MasterOfTime;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Master of Time freeze: while the world is frozen only players (and a vehicle with a player on it) tick, and neither the clock nor the
 * weather moves. Chunks keep loading and the network keeps running, so a player can still walk around a frozen world.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelFreezeMixin {
    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
    private void btcf$freezeEntities(Entity entity, CallbackInfo ci) {
        if (MasterOfTime.worldFrozen() && !(entity instanceof Player) && !btcf$carriesPlayer(entity)) {
            ci.cancel();
        }
    }

    @Inject(method = "tickTime", at = @At("HEAD"), cancellable = true)
    private void btcf$freezeClock(CallbackInfo ci) {
        if (MasterOfTime.worldFrozen()) {
            ci.cancel();
        }
    }

    @Inject(method = "advanceWeatherCycle", at = @At("HEAD"), cancellable = true)
    private void btcf$freezeWeather(CallbackInfo ci) {
        if (MasterOfTime.worldFrozen()) {
            ci.cancel();
        }
    }

    private static boolean btcf$carriesPlayer(Entity entity) {
        for (Entity passenger : entity.getPassengers()) {
            if (passenger instanceof Player) {
                return true;
            }
        }
        return false;
    }
}
