package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RangedAttackGoal.class)
public interface RangedAttackGoalAccessor {
    @Accessor("attackRadius")
    @Mutable
    void btcf$setAttackRadius(float radius);

    @Accessor("attackRadiusSqr")
    float btcf$getAttackRadiusSqr();

    @Accessor("attackRadiusSqr")
    @Mutable
    void btcf$setAttackRadiusSqr(float radiusSqr);
}
