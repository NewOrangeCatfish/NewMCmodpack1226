package io.github.neworangecatfish.btcf.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.neworangecatfish.btcf.item.ToolBlocking;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * First person: a blocking sword or tool is held across the view, as before 1.9. The game itself only moves shields (through
 * their model), so without this a block would show nothing. Third person already raises the arm. Tinkers swaps in its own
 * blocking model for its swords, so those are not turned (that puts them off the screen). The Sword is only lifted: at
 * Tinkers' height all but its tip hides behind the hotbar. The Cleaver is drawn smaller: at full size its tip leaves the
 * screen and it covers half the view.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class SwordBlockPoseMixin {
    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void btcf$raiseSword(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand, float swing,
            ItemStack stack, float equip, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (player.getUsedItemHand() != hand || !ToolBlocking.isBlocking(player)) return;
        if (ToolBlocking.isTinkersSword(stack)) {
            String tool = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            if (tool.equals("sword")) pose.translate(0F, 0.18F, 0F);
            if (tool.equals("cleaver")) pose.scale(0.7F, 0.7F, 0.7F);
            return;
        }
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        pose.translate(side * -0.14142136F, 0.08F, 0.14142136F);
        pose.mulPose(Axis.XP.rotationDegrees(-102.25F));
        pose.mulPose(Axis.YP.rotationDegrees(side * 13.365F));
        pose.mulPose(Axis.ZP.rotationDegrees(side * 78.05F));
    }
}
