package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Eclipse numbers and the mob regeneration rule of Nightmare Mode (read from Nightmare Mode 1.1.6 by elmi2305, MIT, and checked
 * against the owner's recorder log, see docs/NIGHTMARE_DATA.md; new code). Speed factors turn the 1.6.4 values into factors on the
 * 1.20.1 base speed. An eclipsed mob keeps its bonuses after the eclipse ends.
 */
public final class EclipseRules {
    private EclipseRules() {
    }

    public static final double ZOMBIE_HEALTH = 20.0;
    public static final double PIGMAN_HEALTH = 10.0;
    public static final double BLAZE_HEALTH = 10.0;
    public static final double SKELETON_HEALTH = 15.0;
    public static final double SPIDER_HEALTH = 20.0;
    public static final double CREEPER_HEALTH = 20.0;
    public static final double WITCH_HEALTH = 30.0;
    public static final double SKELETON_DAMAGE = 1.0;
    public static final double SPIDER_DAMAGE = 1.0;
    public static final double SKELETON_FOLLOW_RANGE = 24.0;
    /** Spider speed 0.9 against the normal 0.85. */
    public static final double SPIDER_SPEED_FACTOR = 0.9 / 0.85;
    /** Creeper speed 0.38 against the normal 0.28. */
    public static final double CREEPER_SPEED_FACTOR = 0.38 / 0.28;
    /** Enderman speed plus 0.07 on 0.35. */
    public static final double ENDERMAN_SPEED_FACTOR = 0.42 / 0.35;
    public static final float CREEPER_BLAST_BONUS = 0.15F;
    public static final int CREEPER_CHARGE_ODDS = 6;
    public static final int ZOMBIE_POISON_ODDS = 3;
    public static final int ZOMBIE_POISON_TICKS = 40;

    /** Extra zombie armour: 2 to 4 points for a draw of 0 to 2. */
    public static int zombieArmorBonus(int draw0to2) {
        return 2 + draw0to2;
    }

    /** Mobs regenerate 1 health every {@code 120 - 10 x stage} ticks of age, after 140 ticks without being hit. */
    public static int regenInterval(int stage) {
        return 120 - 10 * stage;
    }

    public static final int REGEN_QUIET_TICKS = 140;

    public static boolean shouldRegen(int age, long ticksSinceHurt, int stage) {
        return age > 0 && age % regenInterval(stage) == 0 && ticksSinceHurt > REGEN_QUIET_TICKS;
    }

    /** Animal health factors while an eclipse is on (measured in the owner's game: chicken 10 to 40, cow 30 to 75, pig 25 to 60, sheep 23 to 57.5, horse 24 to 36). They drop back when it ends. */
    public static final double CHICKEN_HEALTH_FACTOR = 4.0;
    public static final double COW_HEALTH_FACTOR = 2.5;
    public static final double PIG_HEALTH_FACTOR = 2.4;
    public static final double SHEEP_HEALTH_FACTOR = 2.5;
    public static final double HORSE_HEALTH_FACTOR = 1.5;
    /** Horse speed 0.225 becomes 0.4. */
    public static final double HORSE_SPEED_FACTOR = 0.4 / 0.225;
}
