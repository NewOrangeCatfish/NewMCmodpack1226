package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.GhastRules;
import net.minecraft.world.entity.monster.Ghast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Nightmare Mode: a fireball hit back does 5 damage to a ghast instead of killing it. */
@Mixin(Ghast.class)
public abstract class GhastMixin {
    @ModifyConstant(method = "hurt", constant = @Constant(floatValue = 1000.0F))
    private float btcf$reflectedDamage(float vanilla) {
        return GhastRules.reflectedDamage(vanilla);
    }
}
