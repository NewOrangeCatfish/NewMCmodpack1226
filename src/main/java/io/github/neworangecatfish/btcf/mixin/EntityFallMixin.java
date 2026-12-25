package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.item.BlastingOil;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Item entities do not override the landing call, so BTW's "dropped blasting oil goes off after a fall" sits here.
 * Every living entity has its own causeFallDamage and only reaches this through super calls, which the check ignores.
 */
@Mixin(Entity.class)
public abstract class EntityFallMixin {
    @Inject(method = "causeFallDamage", at = @At("HEAD"))
    private void btcf$blastingOilLands(float distance, float multiplier, DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ItemEntity item && !item.level().isClientSide && !item.isRemoved()
                && distance > BlastingOil.SAFE_FALL && BlastingOil.isOil(item.getItem())) {
            BlastingOil.detonate(item);
        }
    }
}
