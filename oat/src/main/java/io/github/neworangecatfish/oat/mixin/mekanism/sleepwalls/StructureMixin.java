package io.github.neworangecatfish.oat.mixin.mekanism.sleepwalls;

import java.util.Map;

import io.github.neworangecatfish.oat.mekanism.Updating;
import io.github.neworangecatfish.oat.mekanism.WallSleep;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every change to a multiblock's shape passes through here: its blocks all wake. */
@Pseudo
@Mixin(targets = "mekanism.common.lib.multiblock.Structure", remap = false)
public abstract class StructureMixin implements Updating {
    @Shadow
    @Final
    private Map<BlockPos, ?> nodes;
    @Shadow
    private long updateTimestamp;
    @Shadow
    private boolean didUpdate;

    @Override
    public boolean oat$pending(long gameTime) {
        return !didUpdate && updateTimestamp >= gameTime - 1;
    }

    @Unique
    private void oat$wakeAll() {
        for (Object node : nodes.values()) {
            WallSleep.wake(node);
        }
    }

    @Inject(method = "markForUpdate", at = @At("HEAD"))
    private void oat$changed(CallbackInfo ci) {
        oat$wakeAll();
    }

    @Inject(method = "removeMultiblock", at = @At("HEAD"))
    private void oat$unformed(CallbackInfo ci) {
        oat$wakeAll();
    }

    @Inject(method = "setMultiblockData", at = @At("TAIL"))
    private void oat$formed(CallbackInfo ci) {
        oat$wakeAll();
    }
}
