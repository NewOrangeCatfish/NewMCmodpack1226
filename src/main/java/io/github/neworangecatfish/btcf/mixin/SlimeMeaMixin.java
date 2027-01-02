package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.mea.MeaSlimes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Slime;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** M.E.A. slimes: health and experience by size, and which child of a split is a core slime. */
@Mixin(Slime.class)
public abstract class SlimeMeaMixin {
    /** The game sets health and experience from the size alone here: on spawn, split, merge and load. */
    @Inject(method = "setSize", at = @At("TAIL"))
    private void btcf$meaSize(int size, boolean fullHealth, CallbackInfo ci) {
        MeaSlimes.sized((Slime) (Object) this, fullHealth);
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void btcf$splitStarts(Entity.RemovalReason reason, CallbackInfo ci) {
        MeaSlimes.splitStarts((Slime) (Object) this);
    }

    @Inject(method = "remove", at = @At("RETURN"))
    private void btcf$splitEnds(Entity.RemovalReason reason, CallbackInfo ci) {
        MeaSlimes.splitEnds();
    }
}
