package io.github.neworangecatfish.btcf.mob.ai;

import io.github.neworangecatfish.btcf.mob.AnimalEvents;
import io.github.neworangecatfish.btcf.mob.AnimalSpecies;
import io.github.neworangecatfish.btcf.mob.HungerCap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;

import java.util.EnumSet;

/** BTW MoveToGrazeBehavior: an animal that is hungry (or a baby, or under 12000 countdown) walks to something it can graze, within 8 blocks. */
public class MoveToGrazeGoal extends Goal {
    private static final int RANGE = 8;
    private static final int TRIES = 40;

    private final Animal animal;
    private final AnimalSpecies species;
    private int cooldown;
    private BlockPos goal;

    public MoveToGrazeGoal(Animal animal, AnimalSpecies species) {
        this.animal = animal;
        this.species = species;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        cooldown = reducedTickDelay(40);
        HungerCap c = AnimalEvents.cap(animal).orElse(null);
        if (c == null || !c.hunger.isHungryEnoughToMoveToGraze(animal.isBaby()) || !c.hunger.isHungryEnoughToGraze(species.grazeGain())
                || Grazing.target(animal, species, animal.blockPosition()) != null) {
            return false;
        }
        BlockPos origin = animal.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int i = 0; i < TRIES; i++) {
            BlockPos p = origin.offset(animal.getRandom().nextInt(2 * RANGE + 1) - RANGE, animal.getRandom().nextInt(5) - 2,
                    animal.getRandom().nextInt(2 * RANGE + 1) - RANGE);
            if (Grazing.target(animal, species, p) != null && animal.level().getBlockState(p).getCollisionShape(animal.level(), p).isEmpty()) {
                double d = p.distSqr(origin);
                if (d < bestDist) {
                    bestDist = d;
                    best = p;
                }
            }
        }
        goal = best;
        return goal != null;
    }

    @Override
    public void start() {
        animal.getNavigation().moveTo(goal.getX() + 0.5, goal.getY(), goal.getZ() + 0.5, 1.0D);
    }

    @Override
    public boolean canContinueToUse() {
        return !animal.getNavigation().isDone() && goal != null && Grazing.target(animal, species, animal.blockPosition()) == null;
    }

    @Override
    public void stop() {
        goal = null;
    }
}
