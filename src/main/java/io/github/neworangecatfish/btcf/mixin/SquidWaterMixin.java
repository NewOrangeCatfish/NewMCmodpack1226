package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.NightmareToggles;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Squid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nightmare Mode challenge Buffed Squids: a squid counts as being in water wherever it is. BTW: a squid on a head stays on when its
 * carrier goes under water (vanilla drops the riders of pigs, chickens, horses and others).
 */
@Mixin(Entity.class)
public abstract class SquidWaterMixin {
    @Inject(method = "isInWater", at = @At("HEAD"), cancellable = true)
    private void btcf$squidsAlwaysSwim(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Squid && NightmareToggles.buffedSquids()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "dismountsUnderwater", at = @At("HEAD"), cancellable = true)
    private void btcf$keepTheSquidOn(CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        if (self.isVehicle() && io.github.neworangecatfish.btcf.mob.squid.SquidEvents.carriesSquid(self)) {
            cir.setReturnValue(false);
        }
    }
}
