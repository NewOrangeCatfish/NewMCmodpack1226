package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.item.ToolBlocking;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * BTW swords block with right click ({@code UseAction.BLOCK}, use time 72000). SwordItem declares none of these methods, so
 * they are injected into Item and only act for swords; classes that override them (steel tools) are not affected.
 */
@Mixin(Item.class)
public abstract class SwordBlockMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void btcf$swordUse(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        if ((Object) this instanceof SwordItem) cir.setReturnValue(ToolBlocking.use(player, hand));
    }

    @Inject(method = "getUseDuration", at = @At("HEAD"), cancellable = true)
    private void btcf$swordDuration(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if ((Object) this instanceof SwordItem) cir.setReturnValue(ToolBlocking.USE_TIME);
    }

    @Inject(method = "getUseAnimation", at = @At("HEAD"), cancellable = true)
    private void btcf$swordAnim(ItemStack stack, CallbackInfoReturnable<UseAnim> cir) {
        if ((Object) this instanceof SwordItem) cir.setReturnValue(ToolBlocking.ANIM);
    }
}
