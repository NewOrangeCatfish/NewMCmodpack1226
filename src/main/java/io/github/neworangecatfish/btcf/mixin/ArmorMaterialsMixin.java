package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.tool.VanillaMaterials;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * BTW armor durability (16 per slot times 10 leather, 20 chain, 20 iron, 7 gold, 33 diamond) and enchantability for the
 * vanilla armor materials. Protection points are the same as vanilla (checked against data/items.json), so only these two change.
 */
@Mixin(ArmorMaterials.class)
public abstract class ArmorMaterialsMixin {
    @Inject(method = "getDurabilityForType", at = @At("HEAD"), cancellable = true)
    private void btcf$durability(ArmorItem.Type type, CallbackInfoReturnable<Integer> cir) {
        VanillaMaterials.Armor a = VanillaMaterials.armor(((ArmorMaterials) (Object) this).name());
        if (a != null) cir.setReturnValue(VanillaMaterials.ARMOR_BASE_DURABILITY * a.durabilityFactor());
    }

    @Inject(method = "getEnchantmentValue", at = @At("HEAD"), cancellable = true)
    private void btcf$enchantability(CallbackInfoReturnable<Integer> cir) {
        VanillaMaterials.Armor a = VanillaMaterials.armor(((ArmorMaterials) (Object) this).name());
        if (a != null) cir.setReturnValue(a.enchantability());
    }
}
