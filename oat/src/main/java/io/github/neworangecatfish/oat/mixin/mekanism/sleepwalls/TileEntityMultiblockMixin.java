package io.github.neworangecatfish.oat.mixin.mekanism.sleepwalls;

import io.github.neworangecatfish.oat.mekanism.ToldFormed;
import io.github.neworangecatfish.oat.mekanism.WallSleep;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "mekanism.common.tile.prefab.TileEntityMultiblock", remap = false)
public abstract class TileEntityMultiblockMixin implements ToldFormed {
    @Shadow
    private boolean prevStructure;

    @Override
    public boolean oat$toldFormed() {
        return prevStructure;
    }

    @Inject(method = "setStructure(Lmekanism/common/lib/multiblock/Structure;)V", at = @At("HEAD"))
    private void oat$moved(CallbackInfo ci) {
        WallSleep.wake(this);
    }
}
