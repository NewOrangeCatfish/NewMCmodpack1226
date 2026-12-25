package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.NightmareActionCosts;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** BTW: a landed hit costs 0.3 exhaustion, not vanilla's 0.1 (Nightmare Mode: 0.2). */
@Mixin(Player.class)
public abstract class PlayerAttackMixin {
    @ModifyArg(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;causeFoodExhaustion(F)V"))
    private float btcf$attackHunger(float vanilla) {
        return NightmareActionCosts.attack();
    }
}
