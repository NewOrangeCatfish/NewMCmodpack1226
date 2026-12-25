package io.github.neworangecatfish.btcf.mob.ai;

import io.github.neworangecatfish.btcf.mob.AnimalEvents;
import io.github.neworangecatfish.btcf.mob.AnimalSpecies;
import io.github.neworangecatfish.btcf.mob.HungerCap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;

import java.util.EnumSet;

/**
 * BTW GrazeBehavior: a hungry animal standing on something edible stops for 40 ticks (chicken 20, pig 80) and eats it; the food
 * value 200 x species multiplier is added at tick 4. It checks every 10 ticks.
 */
public class GrazeGoal extends Goal {
    public static final int CHECK_INTERVAL = 10;
    public static final int APPLY_AT = 4;

    private final Animal animal;
    private final AnimalSpecies species;
    private int cooldown;
    private int progress;
    private BlockPos target;

    public GrazeGoal(Animal animal, AnimalSpecies species) {
        this.animal = animal;
        this.species = species;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        cooldown = reducedTickDelay(CHECK_INTERVAL);
        HungerCap c = AnimalEvents.cap(animal).orElse(null);
        if (c == null || !c.hunger.isHungryEnoughToGraze(species.grazeGain())) {
            return false;
        }
        target = Grazing.target(animal, species, animal.blockPosition());
        return target != null;
    }

    @Override
    public void start() {
        progress = 0;
        animal.getNavigation().stop();
    }

    @Override
    public boolean canContinueToUse() {
        return progress < species.grazeDuration;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        progress++;
        if (progress == APPLY_AT) {
            BlockPos t = Grazing.target(animal, species, animal.blockPosition());
            HungerCap c = AnimalEvents.cap(animal).orElse(null);
            if (t != null && c != null) {
                Grazing.consume(animal, t);
                c.hunger.addFood(species.grazeGain());
            } else {
                progress = species.grazeDuration;
            }
        }
    }

    @Override
    public void stop() {
        progress = 0;
        target = null;
    }
}
