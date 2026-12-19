package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.tool.VanillaMaterials;
import net.minecraft.world.item.Tiers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * BTW tool material numbers for the vanilla tiers (wood 10 uses, stone 50, iron 500, gold 32, speeds 1.01, 1.01, 6, 8, 12,
 * enchantability). The vanilla tool items read these when they are created, so the change reaches the items.
 */
@Mixin(Tiers.class)
public abstract class TiersMixin {
    @Inject(method = "getUses", at = @At("HEAD"), cancellable = true)
    private void btcf$uses(CallbackInfoReturnable<Integer> cir) {
        VanillaMaterials.Tool t = VanillaMaterials.tool(((Tiers) (Object) this).name());
        if (t != null) cir.setReturnValue(t.uses());
    }

    @Inject(method = "getSpeed", at = @At("HEAD"), cancellable = true)
    private void btcf$speed(CallbackInfoReturnable<Float> cir) {
        VanillaMaterials.Tool t = VanillaMaterials.tool(((Tiers) (Object) this).name());
        if (t != null) cir.setReturnValue(t.speed());
    }

    @Inject(method = "getAttackDamageBonus", at = @At("HEAD"), cancellable = true)
    private void btcf$damage(CallbackInfoReturnable<Float> cir) {
        VanillaMaterials.Tool t = VanillaMaterials.tool(((Tiers) (Object) this).name());
        if (t != null) cir.setReturnValue(t.damageBonus());
    }

    @Inject(method = "getEnchantmentValue", at = @At("HEAD"), cancellable = true)
    private void btcf$enchantability(CallbackInfoReturnable<Integer> cir) {
        VanillaMaterials.Tool t = VanillaMaterials.tool(((Tiers) (Object) this).name());
        if (t != null) cir.setReturnValue(t.enchantability());
    }
}
