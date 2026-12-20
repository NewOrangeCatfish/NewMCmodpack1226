package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.time.MasterOfTime;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Master of Time freeze: block entities (furnaces, machines, hoppers) stop ticking in a frozen server world. */
@Mixin(Level.class)
public abstract class LevelBlockEntitiesFreezeMixin {
    @Inject(method = "tickBlockEntities", at = @At("HEAD"), cancellable = true)
    private void btcf$freezeBlockEntities(CallbackInfo ci) {
        if (MasterOfTime.worldFrozen() && !((Level) (Object) this).isClientSide) {
            ci.cancel();
        }
    }
}
