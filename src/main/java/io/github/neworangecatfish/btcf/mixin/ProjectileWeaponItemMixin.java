package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.item.CompositeBowItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** BTW bows have enchantability 0: no enchanting table. */
@Mixin(ProjectileWeaponItem.class)
public abstract class ProjectileWeaponItemMixin {
    @Inject(method = "getEnchantmentValue", at = @At("HEAD"), cancellable = true)
    private void btcf$enchantability(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this == Items.BOW || (Object) this instanceof CompositeBowItem) cir.setReturnValue(0);
    }
}
