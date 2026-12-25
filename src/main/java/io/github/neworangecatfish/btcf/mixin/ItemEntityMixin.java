package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.item.BlastingOil;
import io.github.neworangecatfish.btcf.item.SpecialItemEntities;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** BTW's floating item and blood wood sapling item entities, as rules on vanilla item entities. */
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void btcf$afterTick(CallbackInfo ci) {
        ItemEntity self = (ItemEntity) (Object) this;
        if (!self.level().isClientSide && !self.isRemoved()) SpecialItemEntities.afterTick(self);
    }

    /** The blood wood sapling item is fire immune (BloodWoodSaplingItemEntity.isFireImmune). */
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void btcf$fireImmuneSapling(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        ItemEntity self = (ItemEntity) (Object) this;
        if (source.is(DamageTypeTags.IS_FIRE) && SpecialItemEntities.isBloodWoodSapling(self)) cir.setReturnValue(false);
    }

    /** Dropped blasting oil goes off on any damage. */
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void btcf$blastingOil(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        ItemEntity self = (ItemEntity) (Object) this;
        if (!self.level().isClientSide && !self.isRemoved() && !self.isInvulnerableTo(source) && BlastingOil.isOil(self.getItem())) {
            BlastingOil.detonate(self);
            cir.setReturnValue(false);
        }
    }
}
