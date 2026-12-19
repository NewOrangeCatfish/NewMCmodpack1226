package io.github.neworangecatfish.btcf.mob;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.AbstractHorse;

/**
 * Per species hunger numbers read from BTW CE 3.1.1: food value multiplier (cow, horse 2; sheep, pig 3; chicken 1), graze
 * duration in ticks (default 40, chicken 20, pig 80) and which food list gives food value. Graze hunger gain is 200 x multiplier.
 */
public enum AnimalSpecies {
    COW(2, 40, "herbivore"), SHEEP(3, 40, "herbivore"), HORSE(2, 40, "herbivore"), PIG(3, 80, "pig"),
    CHICKEN(1, 20, "chicken"), WOLF(2, 40, "wolf"), OCELOT(2, 40, "none");

    public final int multiplier;
    public final int grazeDuration;
    public final String foodList;

    AnimalSpecies(int multiplier, int grazeDuration, String foodList) {
        this.multiplier = multiplier;
        this.grazeDuration = grazeDuration;
        this.foodList = foodList;
    }

    public int grazeGain() { return 200 * multiplier; }

    public static AnimalSpecies of(Entity e) {
        if (e instanceof Sheep) return SHEEP;
        if (e instanceof Cow) return COW; // mooshroom too
        if (e instanceof Pig) return PIG;
        if (e instanceof Chicken) return CHICKEN;
        if (e instanceof AbstractHorse) return HORSE;
        if (e instanceof Wolf) return WOLF;
        if (e instanceof Ocelot) return OCELOT;
        return null;
    }
}
