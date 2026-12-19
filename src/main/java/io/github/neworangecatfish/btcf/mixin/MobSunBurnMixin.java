package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Skeletons do not catch fire in daylight (owner, playtest 1, 2026-12-19: skeletons made by the sun-killed zombie rule kept
 * burning). Vanilla asks {@code Mob.isSunBurnTick()} from {@code AbstractSkeleton.aiStep}; for skeletons the answer is no.
 * Zombies and other mobs keep the vanilla rule.
 */
@Mixin(Mob.class)
public abstract class MobSunBurnMixin {
    @Inject(method = "isSunBurnTick", at = @At("HEAD"), cancellable = true)
    private void btcf$skeletonsDoNotBurn(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof AbstractSkeleton) {
            cir.setReturnValue(false);
        }
    }
}
