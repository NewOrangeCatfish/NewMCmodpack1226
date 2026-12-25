package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.client.ClientKick;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Cow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cow kick animation: both hind legs swing back while {@link ClientKick} says the cow is kicking. Client only, cows only. */
@Mixin(QuadrupedModel.class)
public abstract class QuadrupedModelKickMixin {
    @Shadow @Final protected ModelPart rightHindLeg;
    @Shadow @Final protected ModelPart leftHindLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V", at = @At("TAIL"))
    private void btcf$kick(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (entity instanceof Cow) {
            float swing = ClientKick.swing(entity, ageInTicks - entity.tickCount);
            if (swing > 0.0F) {
                this.rightHindLeg.xRot = swing;
                this.leftHindLeg.xRot = swing;
            }
        }
    }
}
