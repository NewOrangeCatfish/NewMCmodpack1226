package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.core.nightmare.PlayerNightmareRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nightmare Mode: a portal takes the player sooner the further the world is (60, 40, 25 ticks). */
@Mixin(Player.class)
public abstract class NightmarePortalWaitMixin {
    @Inject(method = "getPortalWaitTime", at = @At("RETURN"), cancellable = true)
    private void btcf$wait(CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValue() > 1 && NightmareState.enabled()) {
            cir.setReturnValue(PlayerNightmareRules.portalWait(NightmareState.stage().progress()));
        }
    }
}
