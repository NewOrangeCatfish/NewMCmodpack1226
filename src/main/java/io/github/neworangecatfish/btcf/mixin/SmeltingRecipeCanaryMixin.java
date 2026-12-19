package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Canary for the refmap: a method-target mixin that changes nothing. If the refmap is missing or wrong in the built jar,
 * this one fails first (defaultRequire 1) and tools/check_mixin_jar.py reports the missing mapping. Do not remove.
 */
@Mixin(SmeltingRecipe.class)
public abstract class SmeltingRecipeCanaryMixin {
    @Inject(method = "getToastSymbol", at = @At("HEAD"))
    private void btcf$canary(CallbackInfoReturnable<ItemStack> cir) {}
}
