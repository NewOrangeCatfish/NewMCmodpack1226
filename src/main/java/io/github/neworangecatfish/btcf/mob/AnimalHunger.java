package io.github.neworangecatfish.btcf.mob;

/**
 * Pure animal hunger state (no Minecraft classes), written from the rules in data/mobs.json systems.animal_hunger
 * (BTW CE 3.1.1, CC BY 4.0). Level 0 is fully fed, 1 famished, 2 starving. The countdown drops 1 per tick (2 for a
 * baby); at 0 the level goes up and the countdown resets to {@link #FULL_HUNGER_COUNT}. Eating adds food value to the
 * countdown; above {@link #LEVEL_DOWN_HUNGER_COUNT} the level drops by one and a full period is taken off.
 */
public final class AnimalHunger {
    public static final int FULL_HUNGER_COUNT = 24000;
    public static final int LEVEL_DOWN_HUNGER_COUNT = 25500;
    public static final int MAX_LEVEL = 2;
    public static final int HEALING_PERIOD = 24000;
    /** Food value of one hand-fed or eaten food item before the species multiplier (inferred: the table is not in the data). */
    public static final int BASE_FOOD_VALUE = 6000;
    public static final int DEFAULT_FOOD_MULTIPLIER = 2;

    public enum Event { NONE, LEVEL_UP, STARVE_DAMAGE }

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

    /** One tick of hunger. STARVE_DAMAGE means the countdown ran out while already starving. */
    public Event tick(boolean baby) {
        countdown -= baby ? 2 : 1;
        if (countdown > 0) {
            return Event.NONE;
        }
        countdown = FULL_HUNGER_COUNT;
        if (level >= MAX_LEVEL) {
            return Event.STARVE_DAMAGE;
        }
        level++;
        return Event.LEVEL_UP;
    }

    /** Eating. Returns true if the hunger level dropped. */
    public boolean addFood(int value) {
        countdown += value;
        boolean dropped = false;
        if (countdown > LEVEL_DOWN_HUNGER_COUNT && level > 0) {
            level--;
            countdown -= FULL_HUNGER_COUNT;
            dropped = true;
        }
        if (level == 0 && countdown > LEVEL_DOWN_HUNGER_COUNT) {
            countdown = LEVEL_DOWN_HUNGER_COUNT; // cannot store more than a full stomach (inferred)
        }
        return dropped;
    }

    /** Healing countdown, runs only while fully fed (inferred reading of "not too hungry to heal"). True = heal 1 health now. */
    public boolean tickHealing(boolean wounded) {
        if (!wounded || level > 0) {
            return false;
        }
        if (--healing > 0) {
            return false;
        }
        healing = HEALING_PERIOD;
        return true;
    }

    public boolean isFullyFed() { return level == 0; }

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

    /** Movement speed multiplier change per level (inferred magnitudes; the jar only names the modifiers). */
    public static double speedPenalty(int level) {
        return level <= 0 ? 0.0 : level == 1 ? -0.10 : -0.25;
    }
}
