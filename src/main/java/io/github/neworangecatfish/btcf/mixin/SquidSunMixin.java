package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.mob.squid.SquidEvents;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** BTW: the sun does not set fire to an undead that has a squid for a hat. */
@Mixin(Mob.class)
public abstract class SquidSunMixin {
    @Inject(method = "isSunBurnTick", at = @At("HEAD"), cancellable = true)
    private void btcf$shadedBySquid(CallbackInfoReturnable<Boolean> cir) {
        Mob self = (Mob) (Object) this;
        if (self.isVehicle() && SquidEvents.carriesSquid(self)) {
            cir.setReturnValue(false);
        }
    }
}
