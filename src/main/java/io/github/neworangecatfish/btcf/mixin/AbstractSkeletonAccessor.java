package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read the skeleton's bow goal (GameTests). */
@Mixin(AbstractSkeleton.class)
public interface AbstractSkeletonAccessor {
    @Accessor("bowGoal")
    RangedBowAttackGoal<AbstractSkeleton> btcf$getBowGoal();
}
