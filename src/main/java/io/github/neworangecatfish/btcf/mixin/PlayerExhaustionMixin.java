package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.player.ArmorWeightRules;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** BTW: the hunger cost attribute (armor weight) multiplies every exhaustion call of a player. */
@Mixin(Player.class)
public abstract class PlayerExhaustionMixin {
    @ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
    private float btcf$armorHungerCost(float amount) {
        return amount * ArmorWeightRules.exhaustionMultiplier((Player) (Object) this);
    }
}
