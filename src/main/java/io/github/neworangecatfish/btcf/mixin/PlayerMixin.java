package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.item.BowRules;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** BTW bows take their arrows from the hotbar only. */
@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "getProjectile", at = @At("HEAD"), cancellable = true)
    private void btcf$hotbarArrows(ItemStack weapon, CallbackInfoReturnable<ItemStack> cir) {
        if (BowRules.isBtwBow(weapon.getItem())) cir.setReturnValue(BowRules.projectile((Player) (Object) this, weapon));
    }
}
