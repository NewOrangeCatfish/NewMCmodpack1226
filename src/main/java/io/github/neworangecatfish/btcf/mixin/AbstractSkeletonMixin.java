package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.core.nightmare.MobScaling;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Nightmare Mode: skeleton arrows get more accurate with the world stage (spread 8, 6, 4, 2 instead of the difficulty value). */
@Mixin(AbstractSkeleton.class)
public abstract class AbstractSkeletonMixin {
    @ModifyArg(method = "performRangedAttack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;shoot(DDDFF)V"), index = 4)
    private float btcf$nightmareSpread(float original) {
        return NightmareState.enabled() ? MobScaling.arrowSpread(NightmareState.stage().progress()) : original;
    }
}
