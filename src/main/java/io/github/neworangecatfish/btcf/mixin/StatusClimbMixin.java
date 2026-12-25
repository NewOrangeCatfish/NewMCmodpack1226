package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.player.StatusLimits;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** BTW: a player too weak or fat to jump cannot climb, and the other movement penalties slow climbing too. */
@Mixin(LivingEntity.class)
public abstract class StatusClimbMixin {
    @Shadow
    public abstract boolean onClimbable();

    @Inject(method = "onClimbable", at = @At("HEAD"), cancellable = true)
    private void btcf$tooHeavyToClimb(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Player p && StatusLimits.of(p).noJump()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "handleOnClimbable", at = @At("RETURN"), cancellable = true)
    private void btcf$slowClimb(Vec3 movement, CallbackInfoReturnable<Vec3> cir) {
        if ((Object) this instanceof Player p && onClimbable()) {
            float factor = StatusLimits.of(p).movement();
            if (factor < 1.0F) {
                Vec3 v = cir.getReturnValue();
                cir.setReturnValue(new Vec3(v.x, v.y * factor, v.z));
            }
        }
    }
}
