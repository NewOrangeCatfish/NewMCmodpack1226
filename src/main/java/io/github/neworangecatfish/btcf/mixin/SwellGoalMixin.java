package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.core.nightmare.MobScaling;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.world.entity.ai.goal.SwellGoal;
import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.Redirect;
import io.github.neworangecatfish.btcf.core.mea.MeaRules;
import io.github.neworangecatfish.btcf.mea.MeaState;

/**
 * Nightmare Mode: creepers start their fuse from farther away as the world progresses (squared range 36, 81, 121).
 * M.E.A. (CreeperSwellBehaviorMixin, MIT): a creeper that cannot see its target starts from 4 blocks (squared 16) instead of 3,
 * keeps fusing without a line of sight and counts its target one block closer when it is behind a wall.
 */
@Mixin(SwellGoal.class)
public abstract class SwellGoalMixin {
    @Shadow @Final private Creeper creeper;

    /** A Blood Moon creeper, and one marked by an eclipse, starts from three times as far. */
    private boolean btcf$farFuse() {
        return NightmareState.bloodMoon() || io.github.neworangecatfish.btcf.nightmare.NightmareMobs.isEclipsed(this.creeper);
    }

    @ModifyConstant(method = "canUse", constant = @Constant(doubleValue = 9.0D))
    private double btcf$startRange(double original) {
        double range = original;
        if (MeaState.enabled()) {
            net.minecraft.world.entity.LivingEntity target = this.creeper.getTarget();
            range = target != null && !this.creeper.getSensing().hasLineOfSight(target) ? MeaRules.CREEPER_START_RANGE_SQ_BEHIND_WALL : original;
        }
        if (!NightmareState.enabled()) {
            return range;
        }
        return Math.max(range, MobScaling.creeperBreachRangeSq(NightmareState.stage().progress(), btcf$farFuse()));
    }

    @ModifyConstant(method = "tick", constant = @Constant(doubleValue = 49.0D))
    private double btcf$stopRange(double original) {
        double range = original;
        if (MeaState.enabled()) {
            net.minecraft.world.entity.LivingEntity target = this.creeper.getTarget();
            range = target != null && !this.creeper.getSensing().hasLineOfSight(target) ? original + 1.0D : original;
        }
        if (!NightmareState.enabled()) {
            return range;
        }
        return Math.max(range, MobScaling.creeperBreachRangeSq(NightmareState.stage().progress(), btcf$farFuse()) + 13.0D);
    }

    /** Nightmare Mode: a creeper right above its target, 1 to 3.6 blocks up, lights its fuse as well. */
    @Inject(method = "canUse", at = @At("RETURN"), cancellable = true)
    private void btcf$fromAbove(CallbackInfoReturnable<Boolean> cir) {
        net.minecraft.world.entity.LivingEntity target = this.creeper.getTarget();
        if (!cir.getReturnValue() && target != null && NightmareState.enabled()
                && MobScaling.creeperDropsOn(this.creeper.getX() - target.getX(), this.creeper.getY() - target.getY(),
                        this.creeper.getZ() - target.getZ())) {
            cir.setReturnValue(true);
        }
    }

    /** Nightmare Mode and M.E.A.: sight is not checked while the fuse burns, a wall does not put the fuse out. */
    @Redirect(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ai/sensing/Sensing;hasLineOfSight(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean btcf$keepFusing(net.minecraft.world.entity.ai.sensing.Sensing sensing, net.minecraft.world.entity.Entity target) {
        return MeaState.enabled() || NightmareState.enabled() || sensing.hasLineOfSight(target);
    }
}
