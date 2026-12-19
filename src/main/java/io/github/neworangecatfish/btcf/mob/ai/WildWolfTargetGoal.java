package io.github.neworangecatfish.btcf.mob.ai;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Wolf;

import java.util.function.Predicate;

/** A wild wolf target goal that only runs while the wolf's mood matches (BTW WildWolfTargetIf...Behavior). */
public class WildWolfTargetGoal<T extends LivingEntity> extends NearestAttackableTargetGoal<T> {
    private final Wolf wolf;
    private final Predicate<Wolf> mood;

    public WildWolfTargetGoal(Wolf wolf, Class<T> target, Predicate<Wolf> mood) {
        super(wolf, target, 10, false, false, e -> mood.test(wolf));
        this.wolf = wolf;
        this.mood = mood;
        targetConditions.ignoreLineOfSight(); // BTW: no line of sight needed
    }

    @Override
    public boolean canUse() {
        return mood.test(wolf) && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return mood.test(wolf) && super.canContinueToUse();
    }
}
