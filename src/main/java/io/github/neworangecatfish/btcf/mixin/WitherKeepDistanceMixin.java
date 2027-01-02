package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.core.mea.MeaRules;
import io.github.neworangecatfish.btcf.mea.MeaState;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

/** M.E.A.: the Wither keeps a larger distance from its target and closes in more slowly (EntityWitherMixin, MIT). */
@Mixin(WitherBoss.class)
public abstract class WitherKeepDistanceMixin {
    private boolean btcf$applies() {
        return MeaState.enabled() && !((Object) this instanceof io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWither);
    }

    @ModifyConstant(method = "aiStep", constant = @Constant(doubleValue = 9.0D))
    private double btcf$stopFarther(double original) {
        return btcf$applies() ? MeaRules.WITHER_STOP_DISTANCE_SQ : original;
    }

    @Redirect(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;normalize()Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 btcf$closeInSlower(Vec3 toTarget) {
        Vec3 direction = toTarget.normalize();
        return btcf$applies() ? direction.scale(MeaRules.WITHER_APPROACH_SCALE) : direction;
    }
}
