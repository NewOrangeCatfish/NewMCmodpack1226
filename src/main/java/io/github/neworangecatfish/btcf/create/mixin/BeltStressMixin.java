package io.github.neworangecatfish.btcf.create.mixin;

import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import io.github.neworangecatfish.btcf.create.kinetic.CreateShafts;
import io.github.neworangecatfish.btcf.create.kinetic.StressRecord;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A belt segment that is not the controller answers 0 without asking its parent class, so it is covered here. */
@Mixin(value = BeltBlockEntity.class, remap = false)
public abstract class BeltStressMixin {
    @Inject(method = "calculateStressApplied", at = @At("RETURN"), cancellable = true)
    private void btcf$addBtwMachines(CallbackInfoReturnable<Float> cir) {
        if (cir.getReturnValueF() != 0) {
            return;
        }
        float total = CreateShafts.withMachines((BeltBlockEntity) (Object) this, 0);
        if (total != 0) {
            ((StressRecord) this).btcf$recordStress(total);
            cir.setReturnValue(total);
        }
    }
}
