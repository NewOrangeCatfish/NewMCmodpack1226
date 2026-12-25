package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.core.nightmare.MoonSpawnRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Witch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Nightmare Mode witches (nm055; 1.1.6 {@code EntityWitchMixin}, elmi2305, MIT; new code): they throw from further off (the
 * source raises every 8 in the throw to 16, so the aim is also worse), faster the further the target is, and drink in 10 ticks
 * (5 when eclipsed).
 */
@Mixin(Witch.class)
public abstract class WitchNightmareMixin {
    @Shadow private int usingTime;

    @ModifyConstant(method = "performRangedAttack", constant = @Constant(doubleValue = 8.0D))
    private double btcf$slownessDistance(double original) {
        return NightmareState.enabled() ? 16.0D : original;
    }

    @ModifyConstant(method = "performRangedAttack", constant = @Constant(floatValue = 8.0F))
    private float btcf$sixteen(float original) {
        return NightmareState.enabled() ? 16.0F : original;
    }

    @ModifyArg(method = "performRangedAttack", index = 3, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/projectile/ThrownPotion;shoot(DDDFF)V"))
    private float btcf$potionSpeed(float original) {
        LivingEntity target = ((Witch) (Object) this).getTarget();
        if (!NightmareState.enabled() || target == null) {
            return original;
        }
        return MoonSpawnRules.witchPotionSpeed(((Witch) (Object) this).distanceToSqr(target));
    }

    @ModifyConstant(method = "registerGoals", constant = @Constant(floatValue = 10.0F))
    private float btcf$throwRange(float original) {
        return NightmareState.enabled() ? 20.0F : original;
    }

    @ModifyConstant(method = "registerGoals", constant = @Constant(floatValue = 8.0F))
    private float btcf$watchRange(float original) {
        return NightmareState.enabled() ? 16.0F : original;
    }

    @Inject(method = "aiStep", at = @At(value = "INVOKE", ordinal = 1, shift = At.Shift.AFTER,
            target = "Lnet/minecraft/world/entity/monster/Witch;setUsingItem(Z)V"))
    private void btcf$drinkFast(CallbackInfo ci) {
        if (NightmareState.enabled()) {
            this.usingTime = NightmareMobs.isEclipsed((Witch) (Object) this) ? 5 : 10;
        }
    }
}
