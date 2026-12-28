package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.endfight.DonkeyEgg;
import io.github.neworangecatfish.btcf.endfight.EndFightGate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Elemental Trial gate (docs/END_FIGHT.md 5.2). While the trial still has to be fought, vanilla may neither create the
 * Ender Dragon (it asks every tick when no dragon is known) nor show its boss bar. Also the hook for the donkey egg.
 */
@Mixin(EndDragonFight.class)
public abstract class EndDragonFightMixin {
    @Shadow @Final private ServerLevel level;
    @Shadow @Final private BlockPos origin;

    @Inject(method = "findOrCreateDragon", at = @At("HEAD"), cancellable = true)
    private void btcf$holdTheDragon(CallbackInfo ci) {
        if (EndFightGate.holdsVanillaDragon(this.level)) {
            ci.cancel();
        }
    }

    /** Runs only for the fight's own dragon, after the exit portal is rebuilt and before vanilla lays its egg. */
    @Inject(method = "setDragonKilled", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/dimension/end/EndDragonFight;spawnNewGateway()V"))
    private void btcf$donkeyEgg(CallbackInfo ci) {
        DonkeyEgg.onDragonKilled(this.level, this.origin);
    }

    @ModifyArg(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerBossEvent;setVisible(Z)V"), index = 0)
    private boolean btcf$hideTheBar(boolean visible) {
        return visible && !EndFightGate.holdsVanillaDragon(this.level);
    }
}
