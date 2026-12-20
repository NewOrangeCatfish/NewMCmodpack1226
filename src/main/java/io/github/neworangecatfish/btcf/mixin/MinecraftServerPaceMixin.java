package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.time.MasterOfTime;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Master of Time: the server loop adds 50 ms to its tick clock for every tick. Right before it runs a tick this adds the difference
 * to the length the world speed asks for (25 ms at 2x, 200 ms at 0.25x), so the loop waits less or more. Normal speed adds 0.
 */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerPaceMixin {
    @Shadow
    protected long nextTickTime;

    @Inject(method = "runServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;tickServer(Ljava/util/function/BooleanSupplier;)V"))
    private void btcf$pace(CallbackInfo ci) {
        this.nextTickTime += MasterOfTime.extraMillisForNextTick();
    }
}
