package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.tool.EnchantRules;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** BTW level costs for the three enchanting table options (see {@link EnchantRules}). */
@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {
    @Inject(method = "getEnchantmentCost", at = @At("HEAD"), cancellable = true)
    private static void btcf$cost(RandomSource random, int slot, int power, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (stack.getEnchantmentValue() <= 0) {
            cir.setReturnValue(0);
            return;
        }
        cir.setReturnValue(EnchantRules.requiredLevel(random::nextInt, slot, power));
    }
}
