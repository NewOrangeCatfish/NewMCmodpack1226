package io.github.neworangecatfish.oat.mixin.base.meter;

import io.github.neworangecatfish.oat.meter.BlockEntityTime;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A stopwatch around a server level's block entity pass: the measuring runs report it on its own. */
@Mixin(Level.class)
public class BlockEntityMeterMixin {
    @Inject(method = "tickBlockEntities", at = @At("HEAD"), require = 0)
    private void oat$blockEntitiesBegin(CallbackInfo ci) {
        if ((Object) this instanceof ServerLevel) {
            BlockEntityTime.begin();
        }
    }

    @Inject(method = "tickBlockEntities", at = @At("RETURN"), require = 0)
    private void oat$blockEntitiesEnd(CallbackInfo ci) {
        if ((Object) this instanceof ServerLevel) {
            BlockEntityTime.end();
        }
    }
}
