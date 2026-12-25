package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.MobRemainders;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nightmare Mode: after firing at its target the Wither sometimes blinks away (nm059). */
@Mixin(WitherBoss.class)
public abstract class WitherBlinkMixin {
    @Inject(method = "performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V", at = @At("TAIL"))
    private void btcf$blink(LivingEntity target, float velocity, CallbackInfo ci) {
        MobRemainders.afterWitherShot((WitherBoss) (Object) this);
    }
}
