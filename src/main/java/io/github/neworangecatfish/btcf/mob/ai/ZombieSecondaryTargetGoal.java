package io.github.neworangecatfish.btcf.mob.ai;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;

/**
 * BTW zombie secondary targets (isValidZombieSecondaryTarget): cows, sheep, pigs, horses and villagers are always fair game.
 * Squids are not targets (owner playtest 2, 2026-12-20: zombies must not kill squids): the squids go for the zombies
 * (SquidEvents.findSecondaryTarget), and an idle zombie goes to get one to wear ({@link FetchSquidGoal}). The zombie's own melee
 * goal does the attacking.
 */
public class ZombieSecondaryTargetGoal extends NearestAttackableTargetGoal<LivingEntity> {
    public ZombieSecondaryTargetGoal(Zombie zombie) {
        super(zombie, LivingEntity.class, 10, false, false, e -> isValidSecondaryTarget(zombie, e));
        targetConditions.ignoreLineOfSight(); // BTW: no line of sight needed
    }

    public static boolean isValidSecondaryTarget(Zombie zombie, LivingEntity e) {
        return e instanceof Cow || e instanceof Sheep || e instanceof Pig || e instanceof AbstractHorse || e instanceof Villager;
    }
}
