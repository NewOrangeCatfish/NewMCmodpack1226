package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.mea.MeaSenses;
import io.github.neworangecatfish.btcf.mea.MeaState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.sensing.Sensing;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** M.E.A.: choosing a target uses the realistic sight check (cone, multi point, xray mobs ignore walls). */
@Mixin(TargetingConditions.class)
public abstract class TargetingConditionsMixin {
    @Redirect(method = "test", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/sensing/Sensing;hasLineOfSight(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean btcf$realisticSight(Sensing sensing, Entity target) {
        if (MeaState.enabled() && target instanceof LivingEntity living) {
            return MeaSenses.canPickTarget(((SensingAccessor) sensing).btcf$mob(), living);
        }
        return sensing.hasLineOfSight(target);
    }
}
