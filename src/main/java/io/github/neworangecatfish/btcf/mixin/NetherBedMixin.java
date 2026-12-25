package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nightmare Mode: a bed in the Nether does not blow up (BedBlockBaseMixin of the source). The End keeps the game's rule. */
@Mixin(BedBlock.class)
public abstract class NetherBedMixin {
    @Inject(method = "canSetSpawn", at = @At("HEAD"), cancellable = true)
    private static void btcf$netherBed(Level level, CallbackInfoReturnable<Boolean> cir) {
        if (level.dimension() == Level.NETHER && NightmareState.enabled()) {
            cir.setReturnValue(true);
        }
    }
}
