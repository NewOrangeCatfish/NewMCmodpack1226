package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.tool.EnchantRules;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** BTW shears are enchantable at the table (iron enchantability). */
@Mixin(Item.class)
public abstract class ItemMixin {
    @Inject(method = "getEnchantmentValue()I", at = @At("HEAD"), cancellable = true)
    private void btcf$enchantability(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this == Items.SHEARS) cir.setReturnValue(EnchantRules.SHEARS_ENCHANTABILITY);
    }
}
