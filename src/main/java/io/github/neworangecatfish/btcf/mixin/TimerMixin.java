package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.time.client.MasterOfTimeClient;
import net.minecraft.client.Timer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Master of Time, client side: the game timer length of one tick follows the world speed while the player is affected (client config
 * {@code master-of-time-player-affected}), so a world at 10x also lets you move at 10x. A frozen world leaves the player at normal speed.
 */
@Mixin(Timer.class)
public abstract class TimerMixin {
    @Shadow
    @Mutable
    private float msPerTick;

    @Inject(method = "advanceTime", at = @At("HEAD"))
    private void btcf$followWorldSpeed(long now, CallbackInfoReturnable<Integer> cir) {
        this.msPerTick = 50.0F / MasterOfTimeClient.playerFactor();
    }
}
