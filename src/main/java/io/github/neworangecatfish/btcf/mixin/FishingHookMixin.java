package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.fishing.BaitedHooks;
import io.github.neworangecatfish.btcf.fishing.NibbleAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** BTW fishing: vanilla's lure timers are replaced; only a baited bobber can get a bite (see BaitedHooks). */
@Mixin(FishingHook.class)
public abstract class FishingHookMixin implements NibbleAccess {
    @Shadow private int nibble;
    @Shadow @Final private static EntityDataAccessor<Boolean> DATA_BITING;

    @Override public int btcf$nibble() { return this.nibble; }

    @Inject(method = "catchingFish", at = @At("HEAD"), cancellable = true)
    private void btcf$baitedBite(BlockPos pos, CallbackInfo ci) {
        FishingHook self = (FishingHook) (Object) this;
        ci.cancel();
        if (this.nibble > 0) {
            if (--this.nibble <= 0) self.getEntityData().set(DATA_BITING, false);
            return;
        }
        if (!BaitedHooks.mayBite(self, pos)) return;
        this.nibble = self.level().getRandom().nextInt(30) + (BaitedHooks.isIron(self) ? 40 : 10); // the iron rod holds a bite longer
        Vec3 m = self.getDeltaMovement();
        self.setDeltaMovement(m.x, m.y - 0.2, m.z);
        self.getEntityData().set(DATA_BITING, true);
        self.level().playSound(null, self.getX(), self.getY(), self.getZ(), SoundEvents.FISHING_BOBBER_SPLASH,
                SoundSource.NEUTRAL, 0.5F, 1.0F + (self.level().getRandom().nextFloat() - self.level().getRandom().nextFloat()) * 0.4F);
    }
}
