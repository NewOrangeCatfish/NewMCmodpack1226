package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.mob.squid.SquidEvents;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A squid on a mob's head is a hat, not a rider: the mob keeps walking (vanilla hands a mob's movement to any mob that rides it,
 * which would freeze a crabbed zombie, animal or villager where it stands). BTW: the sun does not set fire to an undead wearing one.
 */
@Mixin(Mob.class)
public abstract class SquidSunMixin {
    @Inject(method = "isSunBurnTick", at = @At("HEAD"), cancellable = true)
    private void btcf$shadedBySquid(CallbackInfoReturnable<Boolean> cir) {
        Mob self = (Mob) (Object) this;
        if (self.isVehicle() && SquidEvents.carriesSquid(self)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getControllingPassenger", at = @At("HEAD"), cancellable = true)
    private void btcf$aSquidDoesNotSteer(CallbackInfoReturnable<net.minecraft.world.entity.LivingEntity> cir) {
        Mob self = (Mob) (Object) this;
        if (self.getFirstPassenger() instanceof net.minecraft.world.entity.animal.Squid) {
            cir.setReturnValue(null);
        }
    }
}
