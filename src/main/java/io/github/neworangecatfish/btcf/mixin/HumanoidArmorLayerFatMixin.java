package io.github.neworangecatfish.btcf.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.neworangecatfish.btcf.client.ClientFat;
import io.github.neworangecatfish.btcf.core.status.FatScale;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * BTW PlayerArmorModel: armor over a fat torso uses its own, smaller factors. The vanilla layer copies the player model's body scale onto the
 * armor model; this puts the armor factors in place right after that copy (at the call that sets which parts show). Client only.
 */
@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerFatMixin {
    @Inject(method = "renderArmorPiece", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/layers/HumanoidArmorLayer;setPartVisibility(Lnet/minecraft/client/model/HumanoidModel;Lnet/minecraft/world/entity/EquipmentSlot;)V"))
    private void btcf$fatArmor(PoseStack pose, MultiBufferSource buffers, LivingEntity entity, EquipmentSlot slot, int light, HumanoidModel<?> model, CallbackInfo ci) {
        if (entity instanceof Player) {
            FatScale.Scale s = FatScale.armor(ClientFat.level(entity.getId()));
            model.body.xScale = s.x();
            model.body.zScale = s.z();
        }
    }
}
