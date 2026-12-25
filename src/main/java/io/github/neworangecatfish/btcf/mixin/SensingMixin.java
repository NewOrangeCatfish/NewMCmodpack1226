package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.mea.MeaSenses;
import io.github.neworangecatfish.btcf.mea.MeaState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.sensing.Sensing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** M.E.A.: a mob that cannot see the eye of its target still sees it if its top, middle or feet are in sight, and sees through glass and leaves. */
@Mixin(Sensing.class)
public abstract class SensingMixin {
    @Inject(method = "hasLineOfSight", at = @At("RETURN"), cancellable = true)
    private void btcf$otherPoints(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && MeaState.enabled() && target instanceof LivingEntity living) {
            cir.setReturnValue(MeaSenses.anyPointVisible(((SensingAccessor) this).btcf$mob(), living));
        }
    }
}
