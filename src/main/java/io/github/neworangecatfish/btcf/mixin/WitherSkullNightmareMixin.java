package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.core.nightmare.WitherRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Nightmare Mode skulls of the ordinary Wither (1.1.6 {@code EntityWitherSkullMixin}, elmi2305, MIT; new code): 12 damage, Wither III
 * now and then, and a small chance of blindness. The Bloodwither and the Awakened Wither set their own numbers elsewhere.
 */
@Mixin(WitherSkull.class)
public abstract class WitherSkullNightmareMixin {
    private boolean btcf$nightmareSkull() {
        Entity owner = ((WitherSkull) (Object) this).getOwner();
        return NightmareState.enabled() && owner instanceof WitherBoss
                && !(owner instanceof io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWither)
                && !(owner instanceof io.github.neworangecatfish.btcf.underworld.mob.AwakenedWither);
    }

    @ModifyConstant(method = "onHitEntity", constant = @Constant(floatValue = 8.0F))
    private float btcf$harder(float damage) {
        return btcf$nightmareSkull() ? damage * WitherRules.SKULL_DAMAGE_FACTOR : damage;
    }

    @ModifyArg(method = "onHitEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/effect/MobEffectInstance;<init>(Lnet/minecraft/world/effect/MobEffect;II)V"), index = 2)
    private int btcf$strongerWither(int amplifier) {
        return btcf$nightmareSkull() && ((WitherSkull) (Object) this).level().getRandom().nextFloat() < WitherRules.SKULL_STRONG_WITHER_CHANCE
                ? 2 : amplifier;
    }

    @Inject(method = "onHitEntity", at = @At("TAIL"))
    private void btcf$blind(EntityHitResult hit, CallbackInfo ci) {
        WitherSkull self = (WitherSkull) (Object) this;
        if (!self.level().isClientSide && hit.getEntity() instanceof LivingEntity target && target.isAlive() && btcf$nightmareSkull()
                && self.level().getRandom().nextFloat() < WitherRules.SKULL_BLIND_CHANCE) {
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, WitherRules.SKULL_BLIND_TICKS, 0), self.getEffectSource());
        }
    }
}
