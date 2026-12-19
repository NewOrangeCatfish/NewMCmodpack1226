package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.endgame.client.ClientPossession;
import net.minecraft.client.model.WolfModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.animal.Wolf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** BTW WolfEntityModel: the head of a possessed wolf rolls around its own axis while the possession attempt starts. Client only. */
@Mixin(WolfModel.class)
public abstract class WolfModelMixin {
    @Shadow
    @org.spongepowered.asm.mixin.Final
    private ModelPart head;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/animal/Wolf;FFFFF)V", at = @At("TAIL"))
    private void btcf$headSpin(Wolf wolf, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        float turns = ClientPossession.turns(wolf, ageInTicks - wolf.tickCount);
        if (turns > 0.0F) this.head.zRot += turns * 2.0F * (float) Math.PI;
    }
}
