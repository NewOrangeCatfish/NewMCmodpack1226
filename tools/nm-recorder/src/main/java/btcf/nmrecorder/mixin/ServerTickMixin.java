package btcf.nmrecorder.mixin;

import btcf.nmrecorder.Recorder;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
public abstract class ServerTickMixin {
    @Inject(method = "tick", at = @At("RETURN"))
    private void nmrec$tick(CallbackInfo ci) {
        Recorder.serverTick((MinecraftServer) (Object) this);
    }
}
