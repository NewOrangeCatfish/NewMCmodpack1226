package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.core.mea.MeaRules;
import io.github.neworangecatfish.btcf.mea.MeaSenses;
import io.github.neworangecatfish.btcf.mea.MeaState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** M.E.A.: a mob holding a tool reaches 2 blocks further. */
@Mixin(MeleeAttackGoal.class)
public abstract class MeleeAttackGoalMixin {
    @Shadow @Final protected PathfinderMob mob;

    @Inject(method = "getAttackReachSqr", at = @At("HEAD"), cancellable = true)
    private void btcf$toolReach(LivingEntity target, CallbackInfoReturnable<Double> cir) {
        if (MeaState.enabled() && MeaSenses.holdsTool(this.mob)) {
            double r = this.mob.getBbWidth() + target.getBbWidth() + MeaRules.toolReachBonus(true);
            cir.setReturnValue(r * r);
        }
    }
}
