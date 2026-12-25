package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Nightmare Mode: one can sleep in the Nether (the game refuses outside "natural" dimensions). */
@Mixin(ServerPlayer.class)
public abstract class NetherSleepMixin {
    @Redirect(method = "startSleepInBed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/dimension/DimensionType;natural()Z"))
    private boolean btcf$netherSleep(DimensionType type) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        return type.natural() || (self.level().dimension() == Level.NETHER && NightmareState.enabled());
    }
}
