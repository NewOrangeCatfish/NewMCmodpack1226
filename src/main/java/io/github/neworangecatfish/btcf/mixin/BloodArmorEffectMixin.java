package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.BloodGear;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nightmare Mode: potion effects wear off sooner on someone in blood armour (1.1.6 {@code PotionEffectMixin}, MIT; new code). */
@Mixin(MobEffectInstance.class)
public abstract class BloodArmorEffectMixin {
    @Shadow
    private int tickDownDuration() {
        throw new AssertionError();
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/effect/MobEffectInstance;tickDownDuration()I"))
    private void btcf$drain(LivingEntity wearer, Runnable onUpdate, CallbackInfoReturnable<Boolean> cir) {
        if (BloodGear.drainsExtra(wearer, wearer.getRandom())) {
            tickDownDuration();
        }
    }
}
