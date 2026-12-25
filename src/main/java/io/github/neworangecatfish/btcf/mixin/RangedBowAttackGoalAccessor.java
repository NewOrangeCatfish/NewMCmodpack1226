package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Nightmare Mode: skeletons shoot from farther as the world goes on. */
@Mixin(RangedBowAttackGoal.class)
public interface RangedBowAttackGoalAccessor {
    @Accessor("attackRadiusSqr")
    float btcf$getAttackRadiusSqr();

    @Mutable
    @Accessor("attackRadiusSqr")
    void btcf$setAttackRadiusSqr(float radiusSqr);

    @Accessor("attackIntervalMin")
    int btcf$getAttackIntervalMin();
}
