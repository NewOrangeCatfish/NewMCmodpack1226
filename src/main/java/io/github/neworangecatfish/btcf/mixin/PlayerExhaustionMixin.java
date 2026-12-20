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
        Player self = (Player) (Object) this;
        float scaled = amount * ArmorWeightRules.exhaustionMultiplier(self);
        if (io.github.neworangecatfish.btcf.nightmare.NightmareToggles.nite() && !self.level().isClientSide) {
            // challenge NITE: exhaustion is paid in proportion to the (smaller) food pool
            var data = io.github.neworangecatfish.btcf.player.BtcfPlayerData.get(self);
            if (data != null) {
                scaled *= io.github.neworangecatfish.btcf.core.nightmare.NiteRules.exhaustionScale(data.hunger.cap());
            }
        }
        return scaled;
    }
}
