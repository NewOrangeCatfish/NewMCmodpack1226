package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.GhastRules;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Ghast;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Nightmare Mode: ghast fire rate by dimension and world stage. */
@Mixin(targets = "net.minecraft.world.entity.monster.Ghast$GhastShootFireballGoal")
public abstract class GhastShootGoalMixin {
    @Shadow @Final private Ghast ghast;

    @ModifyConstant(method = "tick", constant = @Constant(intValue = 20))
    private int btcf$fireThreshold(int vanilla) {
        return GhastRules.fireThreshold(ghast, vanilla);
    }

    @ModifyConstant(method = "tick", constant = @Constant(intValue = -40))
    private int btcf$cooldown(int vanilla) {
        return GhastRules.cooldown(ghast, vanilla);
    }

    @ModifyConstant(method = "tick", constant = @Constant(intValue = 10))
    private int btcf$warning(int vanilla) {
        return GhastRules.warnThreshold(ghast, vanilla);
    }

    /** On a Blood Moon in the Nether, and at a player wearing a carved pumpkin, a ghast fires from twice as far. */
    @ModifyConstant(method = "tick", constant = @Constant(doubleValue = 4096.0D))
    private double btcf$range(double vanilla) {
        return GhastRules.longSight(ghast, ghast.getTarget()) ? vanilla * 4.0D : vanilla;
    }

    /** ... and through walls. */
    @Redirect(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/monster/Ghast;hasLineOfSight(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean btcf$wallSight(Ghast self, Entity target) {
        return target instanceof LivingEntity living && GhastRules.longSight(self, living) || self.hasLineOfSight(target);
    }
}
