package btcf.nmrecorder.mixin;

import btcf.nmrecorder.Recorder;
import net.minecraft.src.DamageSource;
import net.minecraft.src.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** damageEntity is where armor and potions are applied; health before and after gives the damage that really landed. */
@Mixin(EntityLivingBase.class)
public abstract class DamageMixin {
    @Unique private float nmrec$before;
    @Unique private float nmrec$amount;
    @Unique private DamageSource nmrec$source;

    @Inject(method = "damageEntity", at = @At("HEAD"))
    private void nmrec$damageHead(DamageSource source, float amount, CallbackInfo ci) {
        EntityLivingBase self = (EntityLivingBase) (Object) this;
        this.nmrec$before = self.getHealth();
        this.nmrec$amount = amount;
        this.nmrec$source = source;
    }

    @Inject(method = "damageEntity", at = @At("RETURN"))
    private void nmrec$damageReturn(DamageSource source, float amount, CallbackInfo ci) {
        Recorder.onDamage((EntityLivingBase) (Object) this, this.nmrec$source, this.nmrec$amount, this.nmrec$before);
        this.nmrec$source = null;
    }
}
