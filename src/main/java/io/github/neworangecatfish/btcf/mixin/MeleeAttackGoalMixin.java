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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** M.E.A.: a mob holding a tool reaches 2 blocks further. Cancer Mode: every mob reaches 5 blocks further (7 against 2). */
@Mixin(MeleeAttackGoal.class)
public abstract class MeleeAttackGoalMixin {
    @Shadow @Final protected PathfinderMob mob;
    @Shadow private int ticksUntilNextAttack;

    /** Nightmare Mode: zombies and sword skeletons strike much sooner again (its change to the 1.6.4 melee task). */
    @Inject(method = "resetAttackCooldown", at = @At("TAIL"))
    private void btcf$fasterBlows(CallbackInfo ci) {
        if (io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled()
                && (this.mob instanceof net.minecraft.world.entity.monster.Zombie
                    || this.mob instanceof net.minecraft.world.entity.monster.AbstractSkeleton)) {
            LivingEntity target = this.mob.getTarget();
            boolean touching = target != null && this.mob.distanceToSqr(target) < 3.0
                    && io.github.neworangecatfish.btcf.nightmare.NightmareMobs.isEclipsed(this.mob);
            this.ticksUntilNextAttack = io.github.neworangecatfish.btcf.core.nightmare.MoonSpawnRules.meleeCooldown(
                    io.github.neworangecatfish.btcf.nightmare.NightmareState.stage().progress(), touching);
        }
    }

    @Inject(method = "getAttackReachSqr", at = @At("HEAD"), cancellable = true)
    private void btcf$toolReach(LivingEntity target, CallbackInfoReturnable<Double> cir) {
        double bonus = 0.0;
        if (MeaState.enabled() && MeaSenses.holdsTool(this.mob)) {
            bonus += MeaRules.toolReachBonus(true);
        }
        bonus += io.github.neworangecatfish.btcf.nightmare.CancerMode.reachBonus();
        double held = io.github.neworangecatfish.btcf.nightmare.HeldWeapons.reachSq(this.mob, target);
        double r = this.mob.getBbWidth() + target.getBbWidth() + bonus;
        if (bonus > 0.0) {
            cir.setReturnValue(Math.max(r * r, held));
        } else if (held > 0.0) {
            double plain = this.mob.getBbWidth() * 2.0F * this.mob.getBbWidth() * 2.0F + target.getBbWidth();
            cir.setReturnValue(Math.max(plain, held));
        }
    }
}
