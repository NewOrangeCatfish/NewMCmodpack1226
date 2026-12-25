package io.github.neworangecatfish.btcf.core.hunger;

/**
 * BTW hunger rules on a 0 to 60 food scale (3 points per vanilla shank). Pure Java.
 * Numbers from E7 data/player-systems.json section "hunger" (read from BTW CE 3.1.1, CC BY 4.0).
 * The order of steps inside {@link #tick} follows BTW's {@code HungerManager.update} (read).
 */
public final class HungerModel {
    public static final int MAX_FOOD = 60;
    public static final int POINTS_PER_SHANK = 3;
    public static final float MAX_SATURATION = 20f;
    public static final float SATURATION_DIVISOR = 3f;
    public static final float EXHAUSTION_CAP = 40f;
    public static final float EXHAUSTION_PER_FOOD_POINT = 1.33f;
    public static final float FAT_BURN_STEP = 0.5f;
    public static final float FAT_BURN_SATURATION = 0.125f;
    public static final int REGEN_MIN_FOOD_EXCLUSIVE = 24;
    public static final float REGEN_BASE_DELAY = 400f;
    public static final float STARVE_SATURATION_MAX = 0.01f;
    public static final int STARVE_INTERVAL = 80;
    public static final int TIME_EXHAUSTION_TICKS = 600;
    public static final float TIME_EXHAUSTION_AMOUNT = 0.5f;

    private int food = MAX_FOOD;
    /** Most food the player can hold: 60, or less under the challenge NITE (see NiteRules). */
    private int cap = MAX_FOOD;
    private float saturation;
    private float exhaustion;
    private int regenTimer;
    private int timeTimer;

    /** What one tick wants done to the player. */
    public record Result(float heal, float starveDamage) {
        public static final Result NONE = new Result(0f, 0f);
    }

    /** Inputs read from the world each tick. */
    public record Input(boolean peaceful, boolean naturalRegen, float health, float maxHealth,
                        double regenDelayMultiplier, boolean timeExhaustion) {
    }

    public int food() {
        return food;
    }

    public float saturation() {
        return saturation;
    }

    public float exhaustion() {
        return exhaustion;
    }

    public int regenTimer() {
        return regenTimer;
    }

    public void setFood(int food) {
        this.food = Math.max(0, Math.min(cap, food));
    }

    public int cap() {
        return cap;
    }

    /** Changes the most food the player can hold (0 to 60); food above the new cap is cut off. */
    public void setCap(int cap) {
        this.cap = Math.max(1, Math.min(MAX_FOOD, cap));
        if (food > this.cap) {
            food = this.cap;
        }
    }

    public void setSaturation(float s) {
        this.saturation = Math.max(0f, Math.min(MAX_SATURATION, s));
    }

    public void setExhaustion(float e) {
        this.exhaustion = Math.max(0f, Math.min(EXHAUSTION_CAP, e));
    }

    public void restore(int food, float saturation, float exhaustion, int regenTimer, int timeTimer) {
        setFood(food);
        setSaturation(saturation);
        setExhaustion(exhaustion);
        this.regenTimer = regenTimer;
        this.timeTimer = timeTimer;
    }

    public int timeTimer() {
        return timeTimer;
    }

    public void addExhaustion(float amount) {
        setExhaustion(exhaustion + amount);
    }

    /** True while exhaustion takes saturation instead of food: saturation above 2 * ((food + 5) / 6). */
    public boolean burnsFatFirst() {
        return saturation > 2f * ((food + 5) / 6);
    }

    public boolean needsFood() {
        return food < cap;
    }

    /**
     * Eats {@code points} food points. Food is capped at 60. The part that does not fit (the excess)
     * turns into saturation (fat): excess times the item's saturation value divided by 3, capped at 20.
     * Read from BTW's {@code HungerManager.add} (port-food-death thread; the earlier M1 reading, "gained
     * points times saturation", was wrong).
     */
    public void eat(int points, float itemSaturation) {
        if (points <= 0) {
            return;
        }
        int before = food;
        food = Math.min(points + food, cap);
        int excess = points - (food - before);
        if (excess > 0) {
            saturation = Math.min(saturation + excess * itemSaturation / SATURATION_DIVISOR, MAX_SATURATION);
        }
    }

    /**
     * Vanilla-scale shanks for the HUD and the vanilla packets: food / 3 rounded up. With a lower cap (NITE) the scale stretches so a
     * full pool still fills the bar: food * 60 / cap / 3.
     */
    public int vanillaFoodLevel() {
        if (cap < MAX_FOOD) {
            return (food * (MAX_FOOD / POINTS_PER_SHANK) + cap - 1) / cap;
        }
        return (food + POINTS_PER_SHANK - 1) / POINTS_PER_SHANK;
    }

    /** The food points the hunger bar shows, 0 to 60: the food, stretched like {@link #vanillaFoodLevel} when the cap is lower. */
    public int barPoints() {
        return cap < MAX_FOOD ? (food * MAX_FOOD + cap - 1) / cap : food;
    }

    public Result tick(Input in) {
        if (in.peaceful()) {
            exhaustion = 0f;
        }
        if (in.timeExhaustion()) {
            if (++timeTimer >= TIME_EXHAUSTION_TICKS) {
                timeTimer = 0;
                addExhaustion(TIME_EXHAUSTION_AMOUNT);
            }
        }
        // spend exhaustion: all of it at once, fat first while there is plenty
        if (!in.peaceful()) {
            while (food > 0 && exhaustion >= EXHAUSTION_PER_FOOD_POINT && !burnsFatFirst()) {
                exhaustion -= EXHAUSTION_PER_FOOD_POINT;
                food--;
            }
            while (exhaustion >= FAT_BURN_STEP && burnsFatFirst()) {
                exhaustion -= FAT_BURN_STEP;
                saturation = Math.max(saturation - FAT_BURN_SATURATION, 0f);
            }
        }
        // regeneration and starvation share one timer, as in vanilla
        float heal = 0f;
        float damage = 0f;
        boolean hurt = in.health() > 0f && in.health() < in.maxHealth();
        int regenMin = cap >= MAX_FOOD ? REGEN_MIN_FOOD_EXCLUSIVE : REGEN_MIN_FOOD_EXCLUSIVE * cap / MAX_FOOD;
        if (in.naturalRegen() && food > regenMin && hurt) {
            int delay = (int) (REGEN_BASE_DELAY * in.regenDelayMultiplier());
            if (++regenTimer >= delay) {
                heal = 1f;
                regenTimer = 0;
            }
        } else if (food <= 0 && saturation <= STARVE_SATURATION_MAX) {
            if (++regenTimer >= STARVE_INTERVAL) {
                if (!in.peaceful()) {
                    damage = 1f;
                }
                regenTimer = 0;
            }
            exhaustion = 0f; // a starving player runs up no debt
        } else {
            regenTimer = 0;
        }
        return heal == 0f && damage == 0f ? Result.NONE : new Result(heal, damage);
    }
}
