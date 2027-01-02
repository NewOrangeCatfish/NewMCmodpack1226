package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.item.ToolBlocking;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Tinkers Sword and Cleaver block like every other sword. Each method is changed only where Tinkers itself does nothing
 * (no right click modifier on the tool). Skipped without Tinkers. Both the development and the shipped method names are
 * listed, because the other mod's class is not remapped for us.
 */
@Pseudo
@Mixin(targets = "slimeknights.tconstruct.library.tools.item.ModifiableItem", remap = false)
public abstract class TinkersSwordBlockMixin {
    @Inject(method = {"use", "m_7203_"}, at = @At("RETURN"), cancellable = true, remap = false)
    private void btcf$swordUse(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        if (cir.getReturnValue().getResult() == InteractionResult.PASS && ToolBlocking.isTinkersSword(player.getItemInHand(hand))) {
            cir.setReturnValue(ToolBlocking.use(player, hand));
        }
    }

    @Inject(method = {"getUseDuration", "m_8105_"}, at = @At("RETURN"), cancellable = true, remap = false)
    private void btcf$swordDuration(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValueI() == 0 && ToolBlocking.isTinkersSword(stack)) cir.setReturnValue(ToolBlocking.USE_TIME);
    }

    @Inject(method = {"getUseAnimation", "m_6164_"}, at = @At("RETURN"), cancellable = true, remap = false)
    private void btcf$swordAnim(ItemStack stack, CallbackInfoReturnable<UseAnim> cir) {
        if (cir.getReturnValue() == UseAnim.NONE && ToolBlocking.isTinkersSword(stack)) cir.setReturnValue(ToolBlocking.ANIM);
    }
}
