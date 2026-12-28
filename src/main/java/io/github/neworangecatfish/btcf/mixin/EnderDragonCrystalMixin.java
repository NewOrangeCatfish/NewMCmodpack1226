package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.mea.DriedCrystal;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A dried End crystal (M.E.A.) heals no dragon. */
@Mixin(EnderDragon.class)
public abstract class EnderDragonCrystalMixin {
    @Shadow
    public EndCrystal nearestCrystal;

    @Inject(method = "checkCrystals", at = @At("HEAD"))
    private void btcf$dropDried(CallbackInfo ci) {
        if (DriedCrystal.isDried(nearestCrystal)) {
            nearestCrystal = null;
        }
    }

    @ModifyVariable(method = "checkCrystals", at = @At("STORE"), ordinal = 0)
    private List<EndCrystal> btcf$healthyOnly(List<EndCrystal> crystals) {
        List<EndCrystal> healthy = new ArrayList<>(crystals);
        healthy.removeIf(DriedCrystal::isDried);
        return healthy;
    }
}
