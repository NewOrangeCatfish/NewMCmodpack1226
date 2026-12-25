package io.github.neworangecatfish.btcf.mob;

import java.util.function.IntUnaryOperator;

/**
 * Pure animal hunger state (no Minecraft classes), written from BTW CE 3.1.1 (CC BY 4.0) AnimalEntity as read from the
 * patch: level 0 fully fed, 1 famished, 2 starving; the countdown drops 1 per tick (2 for a baby); at 0 an adult goes one
 * level down and the countdown resets to 24000, a starving adult takes 5 damage; a baby whose countdown is 0 or less takes 1
 * damage every tick. Eating adds food value; above 25500 the level drops by one and 24000 is taken off.
 */
public final class AnimalHunger {
    public static final int FULL_HUNGER_COUNT = 24000;
    public static final int LEVEL_DOWN_HUNGER_COUNT = 25500;
    public static final int MAX_LEVEL = 2;
    public static final int HEALING_PERIOD = 24000;
    /** An adult only heals while fully fed with a countdown of at least this (isTooHungryToHeal). */
    public static final int HEAL_MIN_COUNTDOWN = 18000;
    public static final float ADULT_STARVE_DAMAGE = 5.0F;
    public static final float BABY_STARVE_DAMAGE = 1.0F;
    /** Speed modifiers (operation multiply total): famished -0.25, starving -0.5 (read from the AnimalEntity static initializer). */
    public static final double FAMISHED_SPEED = -0.25;
    public static final double STARVING_SPEED = -0.5;

    public enum Event { NONE, LEVEL_UP, STARVE_DAMAGE_ADULT, STARVE_DAMAGE_BABY }

    private int level;
    private int countdown = FULL_HUNGER_COUNT;
    private int healing = HEALING_PERIOD;

    public int level() { return level; }
    public int countdown() { return countdown; }
    public int healing() { return healing; }

    public void load(int level, int countdown, int healing) {
        this.level = Math.max(0, Math.min(MAX_LEVEL, level));
        this.countdown = countdown;
        this.healing = healing;
    }

    /** New animals start with a countdown of 24000 - rand(grazeGain), so a herd does not get hungry on the same tick. */
    public void initWithVariance(int grazeGain, IntUnaryOperator rng) {
        countdown = FULL_HUNGER_COUNT - (grazeGain > 0 ? rng.applyAsInt(grazeGain) : 0);
    }

    /** One tick of hunger. */
    public Event tick(boolean baby) {
        countdown -= baby ? 2 : 1;
        if (countdown > 0) {
            return Event.NONE;
        }
        if (baby) {
            return Event.STARVE_DAMAGE_BABY;
        }
        countdown = FULL_HUNGER_COUNT;
        if (level >= MAX_LEVEL) {
            return Event.STARVE_DAMAGE_ADULT;
        }
        level++;
        return Event.LEVEL_UP;
    }

    /** BTW cows that collect milk get hungry one tick faster: an extra countdown tick that never changes the level. */
    public void drainOne() {
        if (countdown > 1) {
            countdown--;
        }
    }

    /** Eating. Returns true if the hunger level dropped. */
    public boolean addFood(int value) {
        countdown += value;
        if (countdown > LEVEL_DOWN_HUNGER_COUNT && level > 0) {
            level--;
            countdown -= FULL_HUNGER_COUNT;
            return true;
        }
        return false;
    }

    /** A wolf that eats lowers the level by one (if above 0) and resets the countdown. */
    public void wolfEat() {
        if (level > 0) {
            level--;
        }
        countdown = FULL_HUNGER_COUNT;
    }

    public boolean isFullyFed() { return level == 0; }
    public boolean isFamished() { return level == 1; }
    public boolean isStarving() { return level >= 2; }

    public boolean isTooHungryToHeal() { return level > 0 || countdown < HEAL_MIN_COUNTDOWN; }

    /** Healing countdown for adults: stays reset while too hungry, otherwise counts down and heals 1 at 0. True = heal 1 now. */
    public boolean tickHealing() {
        if (isTooHungryToHeal()) {
            healing = HEALING_PERIOD;
            return false;
        }
        if (--healing > 0) {
            return false;
        }
        healing = HEALING_PERIOD;
        return true;
    }

    /** Loose food and hand feeding are accepted when not fully fed, or when the countdown is at most 24000. */
    public boolean isHungryEnoughToEat() { return !isFullyFed() || countdown <= FULL_HUNGER_COUNT; }

    /** Chickens eat earlier: a baby, or hungry enough when 3/4 of a graze gain still fits. */
    public boolean isHungryEnoughToEatChicken(boolean baby, int grazeGain) {
        return baby || !isFullyFed() || countdown + grazeGain * 3 / 4 <= FULL_HUNGER_COUNT;
    }

    public boolean isHungryEnoughToGraze(int grazeGain) { return !isFullyFed() || countdown + grazeGain <= FULL_HUNGER_COUNT; }

    public boolean isHungryEnoughToMoveToGraze(boolean baby) { return baby || !isFullyFed() || countdown < 12000; }

    /** Wolves: not fully fed, or a baby with a countdown under 8000. */
    public boolean isWolfHungryEnoughToEat(boolean baby) { return !isFullyFed() || baby && countdown < 8000; }

    /** Counts of drops scale with hunger: mode "meat" = full, half if famished, none if starving; "halve" = half from famished on; "fed" = only fully fed. */
    public static int scaleDrop(String mode, int count, int level) {
        if (mode == null) {
            return count;
        }
        switch (mode) {
            case "meat":
                return level == 0 ? count : level == 1 ? count / 2 : 0;
            case "halve":
                return level == 0 ? count : count / 2;
            case "fed":
                return level == 0 ? count : 0;
            default:
                throw new IllegalArgumentException("unknown hunger mode " + mode);
        }
    }

    public static double speedModifier(int level) {
        return level <= 0 ? 0.0 : level == 1 ? FAMISHED_SPEED : STARVING_SPEED;
    }
}
