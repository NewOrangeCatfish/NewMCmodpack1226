package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.item.ArrowItems;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A shot broadhead arrow is picked up as a broadhead arrow (vanilla Arrow.getPickupItem always hands back a plain arrow). */
@Mixin(Arrow.class)
public abstract class ArrowPickupMixin {
    @Inject(method = "getPickupItem", at = @At("RETURN"), cancellable = true)
    private void btcf$broadheadPickup(CallbackInfoReturnable<ItemStack> cir) {
        Arrow self = (Arrow) (Object) this;
        if (self.getTags().contains(ArrowItems.BROADHEAD_TAG) && cir.getReturnValue().is(net.minecraft.world.item.Items.ARROW)) {
            cir.setReturnValue(new ItemStack(BtcfItems.get("broadhead_arrow")));
        } else if (self.getTags().contains(io.github.neworangecatfish.btcf.nightmare.MagicArrowItem.TAG)
                && cir.getReturnValue().is(net.minecraft.world.item.Items.ARROW)) {
            cir.setReturnValue(new ItemStack(io.github.neworangecatfish.btcf.nightmare.NightmareItems.MAGIC_ARROW.get()));
        }
    }
}
