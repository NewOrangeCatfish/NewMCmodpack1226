package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Stage-scaled base stats of vanilla hostile mobs in Nightmare Mode (hostile numbers). Formulas follow Nightmare Mode
 * (elmi2305, MIT). {@code bloodMoon} multiplies or adds as in the original. Eclipse and "nite" modifiers are not ported yet.
 * Speed values are relative to vanilla because 1.6.4 and 1.20.1 base speeds differ (inferred).
 */
public final class MobScaling {
    private MobScaling() {}

    public static double zombieHealth(int p, boolean bloodMoon) {
        return (bloodMoon ? 24 : 20) + p * (bloodMoon ? 8 : 6);
    }

    /** Blood Zombie: 18 health plus 6 per stage (the Blood Moon bonus does not apply). */
    public static double bloodZombieHealth(int p) {
        return 18 + p * 6;
    }

    /** Skeleton walking speed: 0.29 plus 0.005 per stage, wither skeletons 0.3. */
    public static double skeletonSpeed(int p, boolean wither) {
        return wither ? 0.3 : 0.29 + p * 0.005;
    }

    /** Arrow spread of a skeleton: 8, 6, 4, 2 by stage. */
    public static float arrowSpread(int p) {
        return 8.0F - p * 2.0F;
    }

    /** Experience of a monster at stage {@code p}: base up to 10 times (p+1)/1.5, never less than the base. */
    public static int stagedXp(int base, int p) {
        return (int) Math.max(Math.min(base, 10) * (p + 1) / 1.5F, base);
    }

    /** Food stacks to 16 in Nightmare Mode before the Dragon falls, 32 after it (NMUtils.setItemStackSizes, MIT); potions stack to half of that. */
    public static int foodStack(boolean dragonDefeated) {
        return dragonDefeated ? 32 : 16;
    }

    public static int potionStack(boolean dragonDefeated) {
        return foodStack(dragonDefeated) / 2;
    }

    /** Only food that stacks to more than 4 is cut down (the source's {@code getMaxStackSize() > 4} test). */
    public static boolean foodStackApplies(int currentMax) {
        return currentMax > 4;
    }

    /** Golden apples stack to 1 in Nightmare Mode (vanilla 64). */
    public static final int GOLDEN_APPLE_STACK = 1;

    /** Stone Zombie health: 28 + 6 per stage (Blood Moon 32 + 8 per stage), 20 more in an eclipse. */
    public static double stoneZombieHealth(int p, boolean bloodMoon, boolean eclipse) {
        return (bloodMoon ? 32 + p * 8 : 28 + p * 6) + (eclipse ? 20 : 0);
    }

    /** Shadow Zombie: health 26 + 5 per stage (Blood Moon 28 + 8 per stage), damage 4 + 2 per stage, speed 0.26 (0.29 on a Blood Moon). */
    public static double shadowZombieHealth(int p, boolean bloodMoon) {
        return bloodMoon ? 28 + p * 8 : 26 + p * 5;
    }

    public static double shadowZombieDamage(int p) {
        return 4.0 + p * 2;
    }

    public static double shadowZombieSpeed(boolean bloodMoon) {
        return bloodMoon ? 0.29 : 0.26;
    }

    /** Squared range in which a shadow zombie teleports next to its target: 400, times 4 on a Blood Moon. */
    public static double shadowTeleportRangeSq(boolean bloodMoon) {
        return bloodMoon ? 1600.0 : 400.0;
    }

    /** Ticks between teleports: 20 (10 on a Blood Moon) plus 1 to 20. */
    public static int shadowTeleportCooldown(boolean bloodMoon, int draw0to19) {
        return (bloodMoon ? 10 : 20) + draw0to19 + 1;
    }

    /** Ghast health: 20 plus 8 per stage. */
    public static double ghastHealth(int p) {
        return 20 + 8 * p;
    }

    /** Explosion power of a ghast fireball: 1, or 3 on a Blood Moon. */
    public static int ghastExplosionPower(boolean bloodMoon) {
        return bloodMoon ? 3 : 1;
    }

    /** After a player hurts it a ghast rages for 100 ticks and fires a fireball every 4 ticks at a player within 100 blocks. */
    public static final int GHAST_RAGE_TICKS = 100;
    public static final int GHAST_RAGE_INTERVAL = 4;

    public static double zombieArmor(int p, boolean bloodMoon) {
        return 2.0 + p * (bloodMoon ? 1.5 : 1.0);
    }

    public static double zombieKnockbackResistance(int p, boolean bloodMoon) {
        return Math.min(1.0, p / (bloodMoon ? 5.0 : 10.0));
    }

    /** Chance that a zombie joins with an iron sword or shovel: 0.05, plus 0.03 a stage (twice that on a Blood Moon), 0.3 at the last. */
    public static float zombieIronToolChance(int p, boolean bloodMoon) {
        return p >= 3 ? 0.3F : (float) (0.05 + p * 0.03 * (bloodMoon ? 2 : 1));
    }

    /** What a skeleton hits for with its hands or a weapon's base: 4, 5, 6, 7 by stage. */
    public static double skeletonMeleeDamage(int p) {
        return 3.0 + (p + 1);
    }

    public static double zombieDamage(int p) {
        return 3.0 + (p > 0 ? 1 : 0);
    }

    public static double pigmanHealth(int p) {
        return 16 + 4 * p;
    }

    public static double pigmanDamage(int p) {
        return 3 + 2 * p;
    }

    public static double skeletonHealth(int p, boolean bloodMoon) {
        return Math.floor((16.0 + p * 7) * (bloodMoon ? 1.4 : 1.0));
    }

    public static double witherSkeletonHealth(int p) {
        return 24 + p * 4;
    }

    /** 16, 26, 36, 46 (EntityBlazeMixin). */
    public static double blazeHealth(int p) {
        return 16 + p * 10;
    }

    /** What a skeleton's arrow that is not alight hits for before armour: 4, 6, 8, 10 by world stage. */
    public static double skeletonArrowHit(int p) {
        return 4 + p * 2;
    }

    /** The arrow's damage factor for that hit: the game multiplies it by the arrow's speed (1.6 off the bow, less after
     * a few blocks) and rounds up, so dividing by a little over 1.6 keeps the hit on the number. */
    public static double skeletonArrowBaseDamage(int p) {
        return skeletonArrowHit(p) / 1.65;
    }

    public static double skeletonFollowRange(int p, boolean bloodMoon) {
        return bloodMoon ? 24 : Math.floor(20.0 + p * 1.5);
    }

    public static double creeperHealth(int p, boolean bloodMoon) {
        return (20 + p * 6) * (bloodMoon ? 1.25 : 1.0);
    }

    /** Blast radius of a creeper (Nightmare Mode: 3.375 before hardmode, 3.6 in hardmode, 4.2 later, +0.25 on a Blood Moon). */
    public static double creeperBlastRadius(int p, boolean bloodMoon) {
        double base = p >= 2 ? 4.2 : p == 1 ? 3.6 : 3.375;
        return base + (bloodMoon ? 0.25 : 0.0);
    }

    /** Squared distance at which a creeper starts its fuse: 36, 81, 121, 121; three times that on a Blood Moon. */
    public static double creeperBreachRangeSq(int p, boolean bloodMoon) {
        double base = p >= 2 ? 121 : p == 1 ? 81 : 36;
        return base * (bloodMoon ? 3 : 1);
    }

    /** Chance that a new overworld creeper is charged: none before hardmode, then 0.15 + 0.03 per stage past hardmode. */
    public static double creeperChargeChance(int p) {
        return p <= 0 ? 0.0 : 0.15 + (p - 1) * 0.03;
    }

    /** Experience of a hostile mob: 5, or 20 on a Blood Moon and 40 on a Blood Moon after the Wither. */
    public static int bloodMoonXp(int p, boolean bloodMoon) {
        if (!bloodMoon) {
            return 5;
        }
        return p >= 2 ? 40 : 20;
    }

    /** Explosion power when a creeper is sheared: 3, or 8 when charged, times 1.25 on a Blood Moon. */
    public static double shearedCreeperPower(boolean charged, boolean bloodMoon) {
        return (charged ? 8.0 : 3.0) * (bloodMoon ? 1.25 : 1.0);
    }

    /** Damage a creeper takes from explosions: one fifth. */
    public static final double CREEPER_EXPLOSION_DAMAGE_FACTOR = 0.2;

    /** One in this many new creepers gets a Speed effect: 8 - 2 per stage, at least 2. */
    public static int creeperSpeedOdds(int p) {
        return Math.max(8 - p * 2, 2);
    }

    /** One in this many new spiders (not jungle spiders) is invisible: 20 - stage. */
    public static int spiderInvisibleOdds(int p) {
        return 20 - p;
    }

    /** One in this many new skeletons is a wither skeleton: 16 on a Blood Moon, else 10 after the Wither, else never (0). */
    public static int witherSkeletonOdds(int p, boolean bloodMoon) {
        if (bloodMoon) {
            return 16;
        }
        return p >= 2 ? 10 : 0;
    }

    /** Highest Y (exclusive) where a new overworld skeleton may be a wither skeleton under Nightmare (BTW's 50 lowered to 30). */
    public static final double UNDERGROUND_WITHER_MAX_Y = 30.0;

    /** One in this many new underground overworld skeletons is a wither skeleton: 12, 9, 6, 3 by stage. */
    public static int undergroundWitherOdds(int p) {
        return Math.max(1, 12 - p * 3);
    }

    /** On a Blood Moon in the Nether a new skeleton is a Fire Skeleton one time in 4 and a wither skeleton otherwise (roll 0 to 3). */
    public static boolean bloodMoonNetherSkeletonIsFire(int roll4) {
        return roll4 == 0;
    }

    /** Mooshrooms have 30 health under Nightmare Mode (a cow has 10). */
    public static final double MOOSHROOM_HEALTH = 30.0;

    public static double witchHealth(int p, boolean bloodMoon) {
        return (20.0 + p * 4) * (bloodMoon ? 1.5 : 1.0);
    }

    public static final double WITCH_FOLLOW_RANGE = 40.0;
    /** Witch speed 0.4 against the 1.6.4 vanilla 0.25. */
    public static final double WITCH_SPEED_FACTOR = 0.4 / 0.25;

    /**
     * Health of the skeleton a zombie turns into when the sun kills it: the skeleton's maximum minus 2 minus a draw
     * from 0 to 6, plus 2 per stage, never above the maximum and at least 1. {@code draw} is {@code nextInt(7)}.
     */
    public static double sunSkeletonHealth(double skeletonMaxHealth, int p, int draw) {
        return Math.max(1.0, Math.min(skeletonMaxHealth - draw - 2 + p * 2, skeletonMaxHealth));
    }

    /** Creeper speed 0.28 against the 1.6.4 vanilla 0.25. */
    public static final double CREEPER_SPEED_FACTOR = 0.28 / 0.25;

    public static double spiderHealth(int p, boolean bloodMoon) {
        if (p == 0) {
            return 16.0 * (bloodMoon ? 1.5 : 1.0);
        }
        return (13.0 + p * 7) * (bloodMoon ? 1.5 : 1.0);
    }

    /** Hardmode and later; before it the damage stays vanilla. */
    public static double spiderDamage(int p, boolean bloodMoon) {
        return Math.floor((4.0 + p * 2) * (bloodMoon ? 1.25 : 1.0));
    }

    /** Spider speed 0.85 against the 1.6.4 vanilla 0.8, hardmode and later. */
    public static final double SPIDER_SPEED_FACTOR = 0.85 / 0.8;

    /** Chance a spider bite poisons: 0.4 plus 0.2 per stage. */
    public static double spiderVenomChance(int p) {
        return 0.4 + p * 0.2;
    }

    /** Spider hunt range: 16 blocks plus 4 per stage. */
    public static double spiderFollowRange(int p) {
        return 16.0 + p * 4.0;
    }

    /** Venom ticks and amplifier: poison I for 50 ticks up to hardmode, poison II for 40 ticks and hunger for 80 after. */
    public static final int VENOM_EARLY_TICKS = 50;
    public static final int VENOM_LATE_TICKS = 40;
    public static final int VENOM_HUNGER_TICKS = 80;

    public static double jungleSpiderHealth(int p) {
        return 11.0 + p * 4;
    }

    /** Before hardmode a spider is a little faster than vanilla (0.825 for 0.8). */
    public static final double SPIDER_EARLY_SPEED_FACTOR = 0.825 / 0.8;

    public static double endermanDamage(int p, boolean bloodMoon) {
        return 6.0 + p * 2 + (bloodMoon ? 1.5 : 1.0);
    }

    public static double endermanHealth(int p) {
        return 40 + p * 20;
    }

    /** Enderman speed: 0.35 before hardmode, 0.38 from it, plus 0.04 on a Blood Moon (1.6.4 and 1.20.1 both start at 0.3). */
    public static double endermanSpeed(int p, boolean bloodMoon) {
        return (p > 0 ? 0.38 : 0.35) + (bloodMoon ? 0.04 : 0.0);
    }

    /** A fireball hit back does this much to a ghast (vanilla 1000). */
    public static final float GHAST_REFLECTED_DAMAGE = 5.0F;

    /**
     * Charge time at which a ghast fires: 40 in the overworld unless eclipsed; in the Nether 24, or (20 - 1.5 p - 2) below half
     * health or after the Wither; 20 elsewhere.
     */
    public static int ghastFireThreshold(boolean overworld, boolean nether, boolean eclipsed, int p, boolean belowHalfHealth) {
        if (overworld && !eclipsed) {
            return 40;
        }
        if (!nether) {
            return 20;
        }
        return belowHalfHealth || p > 1 ? (int) (20 - p * 1.5 - 2) : 24;
    }

    /** A creeper less than 1.41 blocks to the side of its target and 1 to 3.6 blocks above it starts its fuse. */
    public static boolean creeperDropsOn(double dx, double dy, double dz) {
        return dx * dx + dz * dz < 2.0 && dy > 1.0 && dy < 3.6;
    }
}
