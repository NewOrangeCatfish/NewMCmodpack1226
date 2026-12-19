package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.core.nightmare.MobScaling;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nightmare Mode: skeleton arrows get more accurate with the world stage (spread 8, 6, 4, 2 instead of the difficulty value). */
@Mixin(AbstractSkeleton.class)
public abstract class AbstractSkeletonMixin {
    @ModifyArg(method = "performRangedAttack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;shoot(DDDFF)V"), index = 4)
    private float btcf$nightmareSpread(float original) {
        return NightmareState.enabled() ? MobScaling.arrowSpread(NightmareState.stage().progress()) : original;
    }

    /** Fire skeletons throw fireballs instead of shooting an arrow. */
    @Inject(method = "performRangedAttack", at = @At("HEAD"), cancellable = true)
    private void btcf$fireSkeleton(net.minecraft.world.entity.LivingEntity target, float power, CallbackInfo ci) {
        if (io.github.neworangecatfish.btcf.nightmare.SkeletonVariants.shootFireballs((AbstractSkeleton) (Object) this, target)) {
            ci.cancel();
        }
    }
}
