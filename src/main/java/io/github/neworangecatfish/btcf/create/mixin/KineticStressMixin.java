package io.github.neworangecatfish.btcf.create.mixin;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import io.github.neworangecatfish.btcf.create.kinetic.CreateShafts;
import io.github.neworangecatfish.btcf.create.kinetic.StressRecord;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Adds the stress of the BTW machines on a shaft to the Create block that drives them. */
@Mixin(value = KineticBlockEntity.class, remap = false)
public abstract class KineticStressMixin implements StressRecord {
    @Shadow
    protected float lastStressApplied;

    @Inject(method = "calculateStressApplied", at = @At("RETURN"), cancellable = true)
    private void btcf$addBtwMachines(CallbackInfoReturnable<Float> cir) {
        float total = CreateShafts.withMachines((KineticBlockEntity) (Object) this, cir.getReturnValueF());
        if (total != cir.getReturnValueF()) {
            lastStressApplied = total;
            cir.setReturnValue(total);
        }
    }

    @Override
    public void btcf$recordStress(float impact) {
        lastStressApplied = impact;
    }
}
