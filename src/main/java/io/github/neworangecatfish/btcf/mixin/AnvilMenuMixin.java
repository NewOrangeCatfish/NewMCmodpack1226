package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.core.nightmare.ToggleRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nightmare Mode 1.1.6 (MIT) anvil repairs: the repair cost already stored on the two items counts half, and a repair
 * doubles the stored cost without the extra +1. Only while Nightmare Mode is on (the server decides; the client preview
 * uses its own config and may differ).
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {
    @Redirect(method = "createResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getBaseRepairCost()I", ordinal = 0))
    private int btcf$firstCost(ItemStack stack) {
        return ToggleRules.anvilBaseCost(NightmareState.enabled(), stack.getBaseRepairCost());
    }

    @Redirect(method = "createResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getBaseRepairCost()I", ordinal = 1))
    private int btcf$secondCost(ItemStack stack) {
        return ToggleRules.anvilBaseCost(NightmareState.enabled(), stack.getBaseRepairCost());
    }

    @Inject(method = "calculateIncreasedRepairCost", at = @At("HEAD"), cancellable = true)
    private static void btcf$increase(int cost, CallbackInfoReturnable<Integer> cir) {
        if (NightmareState.enabled()) {
            cir.setReturnValue(ToggleRules.anvilNextCost(cost));
        }
    }
}
