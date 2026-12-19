package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.client.ClientFat;
import io.github.neworangecatfish.btcf.core.status.FatScale;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * BTW PlayerModel: a fat player's torso is drawn wider and deeper (head, arms and legs stay). Runs at the end of
 * {@code HumanoidModel.setupAnim}; the player model copies the body to its jacket layer right after, so that follows. Client only.
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelFatMixin {
    @Shadow
    @Final
    public ModelPart body;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void btcf$fatBody(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (entity instanceof Player) {
            FatScale.Scale s = FatScale.body(ClientFat.level(entity.getId()));
            this.body.xScale = s.x();
            this.body.zScale = s.z();
        }
    }
}
