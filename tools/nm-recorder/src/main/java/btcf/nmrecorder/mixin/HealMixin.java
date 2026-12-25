package btcf.nmrecorder.mixin;

import btcf.nmrecorder.Recorder;
import net.minecraft.src.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Logs every heal() of a non-player: which side (server or client world) and which code asked. */
@Mixin(EntityLivingBase.class)
public abstract class HealMixin {
    @Inject(method = "heal", at = @At("HEAD"))
    private void nmrec$heal(float amount, CallbackInfo ci) {
        Recorder.onHeal((EntityLivingBase) (Object) this, amount);
    }
}
