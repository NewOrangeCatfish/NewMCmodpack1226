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

/** Nightmare Mode: creepers start their fuse from farther away as the world progresses (squared range 36, 81, 121). */
@Mixin(SwellGoal.class)
public abstract class SwellGoalMixin {
    @Shadow @Final private Creeper creeper;

    @ModifyConstant(method = "canUse", constant = @Constant(doubleValue = 9.0D))
    private double btcf$startRange(double original) {
        if (!NightmareState.enabled()) {
            return original;
        }
        return MobScaling.creeperBreachRangeSq(NightmareState.stage().progress(), NightmareState.bloodMoon());
    }

    @ModifyConstant(method = "tick", constant = @Constant(doubleValue = 49.0D))
    private double btcf$stopRange(double original) {
        if (!NightmareState.enabled()) {
            return original;
        }
        return MobScaling.creeperBreachRangeSq(NightmareState.stage().progress(), NightmareState.bloodMoon()) + 13.0D;
    }
}
