package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nightmare Mode: a slowed player cannot jump. Jumping is done on the player's own side, where the effect is known too. */
@Mixin(LivingEntity.class)
public abstract class NightmareSlowJumpMixin {
    @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
    private void btcf$noJumpWhenSlowed(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof Player && self.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && NightmareState.enabled()) {
            ci.cancel();
        }
    }
}
