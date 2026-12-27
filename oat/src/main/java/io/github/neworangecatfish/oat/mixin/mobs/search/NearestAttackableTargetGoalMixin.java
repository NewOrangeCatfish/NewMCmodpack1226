package io.github.neworangecatfish.oat.mixin.mobs.search;

import java.util.List;

import io.github.neworangecatfish.oat.mobs.NearestSearch;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** See {@link NearestSearch}. {@code require = 0}: if another mod got here first, its way stays. */
@Mixin(NearestAttackableTargetGoal.class)
public abstract class NearestAttackableTargetGoalMixin {
    @Redirect(method = "findTarget", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getNearestEntity(Ljava/util/List;Lnet/minecraft/world/entity/ai/targeting/TargetingConditions;Lnet/minecraft/world/entity/LivingEntity;DDD)Lnet/minecraft/world/entity/LivingEntity;"))
    private LivingEntity oat$nearest(Level level, List<? extends LivingEntity> candidates, TargetingConditions conditions,
                                     LivingEntity attacker, double x, double y, double z) {
        return NearestSearch.find(candidates, conditions, attacker, x, y, z);
    }
}
