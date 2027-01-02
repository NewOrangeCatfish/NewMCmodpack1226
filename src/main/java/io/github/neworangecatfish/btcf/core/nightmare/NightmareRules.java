package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Pure rules of Nightmare Mode: start time, night window, Blood Moon and eclipse schedule, hostile mob cap.
 * Written new from Nightmare Mode (elmi2305, MIT) numbers; see CREDITS.md.
 */
public final class NightmareRules {
    /** A new world starts at tick 18000 of day 1 (deep night). */
    public static final long START_TIME = 18000L;
    public static final int NIGHT_START = 12541;
    public static final int NIGHT_END = 23459;
    /** Hostile mob cap (vanilla BTW: 90), and the one while a Blood Moon or a solar eclipse is on. */
    public static final int MOB_CAP = 100;
    public static final int EVENT_MOB_CAP = 130;

    private NightmareRules() {}

    /** The owner's rule: the world stage does not raise the cap, only the two events do. */
    public static int mobCap(boolean bloodMoon, boolean eclipse) {
        return bloodMoon || eclipse ? EVENT_MOB_CAP : MOB_CAP;
    }

    public static boolean isNight(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        return t >= NIGHT_START && t <= NIGHT_END;
    }

    /**
     * Nightmare Mode's day number: the ceiling of the day count, plus one from the last 541 ticks of a day so that the
     * dawn belongs to the next day.
     */
    public static int dayCount(long dayTime) {
        int day = (int) Math.ceil(dayTime / 24000.0);
        return day + (Math.floorMod(dayTime, 24000L) >= 23459 ? 1 : 0);
    }

    /** Nightmare Mode's extra gloom counter a tick (EntityPlayerMPMixin, "gloom goes up 6x faster"). */
    public static final int GLOOM_EXTRA_COUNTER = 5;

    /**
     * Blood Moon: from the Nether on, in the overworld, at night on a full moon (phase 0) when the day count is 9 modulo 16.
     * Vanilla moon phase 0 is the full moon. Bloodmare config makes every night one.
     */
    public static boolean isBloodMoon(NightmareStage stage, boolean overworld, long dayTime, int moonPhase, boolean bloodmare) {
        if (!overworld) {
            return false;
        }
        if (bloodmare) {
            return isNight(dayTime); // every night, from the first one
        }
        if (stage == NightmareStage.PRE_HARDMODE) {
            return false;
        }
        return isNight(dayTime) && moonPhase == 0 && dayCount(dayTime) % 16 == 9;
    }

    /**
     * The Hell event (ideas from Nightmare Mode, MIT): a night on every 100th day, from the first Nether visit on. The night start
     * tick itself counts; the day tick 0 never does.
     */
    public static boolean isHell(NightmareStage stage, long dayTime) {
        return stage != NightmareStage.PRE_HARDMODE && isNight(dayTime) && dayCount(dayTime) > 0 && dayCount(dayTime) % 100 == 0;
    }

    /** Hell zombified piglin speed: 0.22 plus up to 0.1 (draw 0 to 99). */
    public static double hellPiglinSpeed(int draw0to99) {
        return 0.22 + 0.001 * Math.max(0, Math.min(99, draw0to99));
    }

    /** Solar eclipse: after the dragon, every even day, in daylight. */
    public static boolean isEclipse(NightmareStage stage, long dayTime) {
        if (stage.progress() <= NightmareStage.POST_WITHER.progress()) {
            return false;
        }
        return !isNight(dayTime) && dayCount(dayTime) % 2 == 0;
    }

    /** Huge brown mushrooms drop their mushrooms only from the hardmode on (Nightmare Mode MushroomCapBlockMixin, MIT). */
    public static boolean brownCapDrops(NightmareStage stage) {
        return stage != NightmareStage.PRE_HARDMODE;
    }

    /** Food points (BTW scale, 60 is full) a Perfect Start player begins with: 6 of the 10 shanks. */
    public static final int PERFECT_START_FOOD_POINTS = 36;

    /** Start time of a new world: tick 18000, or day 2 (24000) with Perfect Start. */
    public static long startTime(boolean perfectStart) {
        return perfectStart ? 24000L : START_TIME;
    }

    /**
     * Mob spawning stays off for 2100 ticks after the start (2400 with Bloodmare), and 2000 more on any BTW difficulty but Hostile,
     * then the game rule comes back on.
     */
    public static long graceEnd(boolean perfectStart, boolean bloodmare, boolean hostile) {
        return startTime(perfectStart) + (bloodmare ? 2400 : 2100) + (hostile ? 0 : 2000);
    }

    /** Total Eclipse: it is an eclipse whenever it is not night. */
    public static boolean isTotalEclipse(long dayTime) {
        return !isNight(dayTime);
    }

    /** The Crimson Bottle: when a Blood Moon is on, jump to the start of the next day; else to the next Blood Moon. */
    public static long crimsonBottleTime(long currentTime, boolean bloodMoonNow) {
        if (bloodMoonNow) {
            return (currentTime + 24000L) / 24000L * 24000L;
        }
        return nextBloodMoonTime(currentTime);
    }

    /** Bandage numbers (Nightmare Mode): 140 ticks to apply, heals 1 (half a heart), Regeneration II for 40 ticks, 200 tick wait, stacks to 2. */
    public static final int BANDAGE_USE_TICKS = 140;
    public static final float BANDAGE_HEAL = 1.0F;
    public static final int BANDAGE_REGEN_TICKS = 40;
    public static final int BANDAGE_COOLDOWN_TICKS = 200;
    public static final int BANDAGE_STACK = 2;
    /** All online players must drink a Crimson Bottle within this many ticks of each other. */
    public static final long BOTTLE_WINDOW_TICKS = 300L;

    /** Time of the next Blood Moon (18000 of the day), counting from {@code currentTime}. */
    public static long nextBloodMoonTime(long currentTime) {
        int currentDay = (int) Math.ceil(currentTime / 24000.0);
        int nextDay = currentDay + (15 - (currentDay % 16) + 9) % 16;
        return nextDay * 24000L + 18000L;
    }

    /** Vanilla moon phase of the new moon (the dark one). */
    public static final int NEW_MOON_PHASE = 4;

    /**
     * Gloom night: the sky gives no light, only light from blocks counts. It happens on every new moon night from the hardmode
     * on (the moon gives no light), and on every night after the Wither and before the dragon. Never on a Blood Moon.
     * Owner playtest 2 (2026-12-20): "gloom nights by moon phase, the moon doesn't give any light".
     */
    public static boolean isGloomNight(NightmareStage stage, long dayTime, int moonPhase, boolean bloodMoon) {
        if (!isNight(dayTime) || bloodMoon || stage == NightmareStage.PRE_HARDMODE) {
            return false;
        }
        return stage == NightmareStage.POST_WITHER || moonPhase == NEW_MOON_PHASE;
    }

    /** Distance squared a Blood Moon lets a mob spawn near a player (5 blocks; normally 24). */
    public static final double BLOOD_MOON_SPAWN_EXCLUSION_SQ = 25.0;

    /** Zombified piglin notice range: 8 blocks (11 eclipsed), halved for each gold armour piece the player wears; 30 on a Blood Moon. */
    /**
     * A blood zombie does not spawn more than 20 blocks above or below the nearest player, except high up (the player over
     * y 70 and the spot over y 60).
     */
    public static boolean bloodZombieHeightAllowed(double y, double playerY) {
        return Math.abs(y - playerY) <= 20 || playerY > 70 && y > 60;
    }

    public static double pigmanAggroRange(int goldPieces, boolean bloodMoon) {
        return pigmanAggroRange(goldPieces, bloodMoon, false);
    }

    public static double pigmanAggroRange(int goldPieces, boolean bloodMoon, boolean eclipsed) {
        if (bloodMoon) {
            return 30.0;
        }
        return (eclipsed ? 11.0 : 8.0) / (1 << Math.min(Math.max(goldPieces, 0), 4));
    }

    /** Squared distance inside which a zombie lunges (30, about 5.4 blocks). */
    public static final double LUNGE_RANGE_SQ = 30.0;

    /**
     * Zombie lunge: a hardmode zombie with an empty hand, a path and its feet on the ground jumps at a player within range.
     * The cooldown between lunges is 20 to 39 ticks.
     */
    public static boolean canLunge(double distanceSq, boolean onGround, boolean holdingItem, boolean hasPath) {
        return distanceSq <= LUNGE_RANGE_SQ && onGround && !holdingItem && hasPath;
    }

    public static int lungeCooldown(int draw0to19) {
        return 20 + draw0to19;
    }

    /** Zombie lunge speed toward the target: NM 0.2, four times that after the owner's playtest 2 (the hop was far too short). */
    public static final double LUNGE_HORIZONTAL = 0.8;
    public static final double LUNGE_UP = 0.34;

    /**
     * Creeper jump: NM hops 8 ticks before the blast (horizontal 0.18, up 0.38). Owner playtest 2: it hopped on sight, and the hop
     * was too weak, so it only happens in the last 8 ticks of the fuse and the horizontal part is three times NM's.
     */
    public static final int CREEPER_JUMP_TICKS_BEFORE_BLAST = 8;
    public static final double CREEPER_JUMP_HORIZONTAL = 0.54;
    public static final double CREEPER_JUMP_UP = 0.6;
    /** The jump aims at a player within this many blocks (NM: closest vulnerable player within 6). */
    public static final double CREEPER_JUMP_RANGE = 6.0;

    /** True on the one tick when a swelling creeper is exactly {@link #CREEPER_JUMP_TICKS_BEFORE_BLAST} ticks from its blast. */
    public static boolean creeperJumpDue(int swell, int maxSwell, int swellDir) {
        return swellDir > 0 && swell == Math.max(1, maxSwell - CREEPER_JUMP_TICKS_BEFORE_BLAST);
    }

    /**
     * Ticks a spider waits before it can spit a web again (NM: 1 in 10 spits come back after 10 ticks, otherwise
     * 16000 minus 3000 per world stage; the unmodded wait is 24000). {@code draw} is a number from 0 (inclusive) to 1.
     */
    public static int spiderWebDelay(int progress, double draw) {
        if (draw < 0.1) {
            return 10;
        }
        return 16000 - 3000 * Math.max(0, Math.min(progress, 3));
    }

    /** Blocks around a spider in which it hunts chickens (NM rain spider: 16 wide, 4 up and down). */
    public static final double SPIDER_CHICKEN_RANGE = 16.0;

    /**
     * Chance that a natural Blood Zombie spawn attempt goes through: only on a Blood Moon or a new moon (phase 4), 0.7 plus 0.1 per
     * stage, and 85 percent less below y 51 or above y 69. Needs y 40 or more.
     */
    public static double bloodZombieSpawnChance(int p, boolean bloodMoon, int moonPhase, double y) {
        if (y < 40) {
            return 0.0;
        }
        double chance = (bloodMoon || moonPhase == 4) ? 0.7 + p * 0.1 : 0.0;
        if (y <= 50 || y >= 70) {
            chance *= 0.15;
        }
        return chance;
    }

    /** Fire Creeper: fuse 25 ticks, small fireballs on a Blood Moon from farther than 8 blocks, one hit in 8 drops a fire charge. */
    public static final int FIRE_CREEPER_FUSE = 25;
    public static final double FIRE_CREEPER_FIREBALL_RANGE_SQ = 64.0;

    public static int fireballCooldown(int draw0to29) {
        return 50 + draw0to29;
    }

    /** Fire Creeper follow range: 24, plus 12 once the Nether was reached. */
    public static double fireCreeperFollowRange(int p) {
        return 24.0 + (p >= 1 ? 12 : 0);
    }

    /** Lightning Creeper fuse: 90 ticks minus 10 per stage. */
    public static int lightningCreeperFuse(int p) {
        return 90 - p * 10;
    }

    /** Obsidian Creeper: health (24 + 6 per stage, 1.25 times on a Blood Moon), armour 6 + 2 per stage, speed 0.18. */
    public static double obsidianCreeperHealth(int p, boolean bloodMoon) {
        return (24 + p * 6) * (bloodMoon ? 1.25 : 1.0);
    }

    public static double obsidianCreeperArmor(int p) {
        return 6 + p * 2;
    }

    public static final double OBSIDIAN_CREEPER_SPEED = 0.18;
    public static final double NITRO_BLAST_FACTOR = 2.8; // radius 6 against 3, times 1.4
    public static final double OBSIDIAN_BLAST_FACTOR = 1.5;
    public static final double GEL_CREEPER_HEALTH = 4.0;

    /** Nightmare Mode End gloom: the End is a gloom place unless the player wears Ender Spectacles. */
    public static boolean endGloom(boolean enabled, boolean inEnd, boolean spectacles) {
        return enabled && inEnd && !spectacles;
    }

    /**
     * Nightmare Mode: once a dragon of the End fight has died (an elemental dragon, the Ender Dragon, or a world that
     * already killed it) the End spawns Shadow Zombies ("Ender zombies") and no more Endermen (NM: Enderman spawns stop
     * with the first dragon's death).
     */
    public static boolean endermenGone(boolean nightmare, int killedMask, io.github.neworangecatfish.btcf.core.endfight.EndFightPhase phase, boolean dragonDefeated) {
        return nightmare && (killedMask != 0 || dragonDefeated
                || phase == io.github.neworangecatfish.btcf.core.endfight.EndFightPhase.INTERLUDE
                || phase == io.github.neworangecatfish.btcf.core.endfight.EndFightPhase.EMPEROR
                || phase == io.github.neworangecatfish.btcf.core.endfight.EndFightPhase.DONE);
    }

    /** Health of a Shadow Zombie made from an Enderman when the dragon dies: 20 plus 3 for a roll of 0 to 9. */
    public static double dragonDeathShadowHealth(int roll) {
        return 20.0 + 3.0 * Math.max(0, Math.min(9, roll));
    }

    /** Dragon death replaces every Enderman inside this box (width, height, depth). */
    public static final int[] DRAGON_DEATH_BOX = {200, 150, 200};

    /** Until this day time Nightmare Mode keeps the sky dry (unless Dark Stormy Night is on or cheats are allowed). */
    public static final long DRY_SKY_UNTIL = 140000L;

    public static boolean rainAllowed(boolean darkStormyNight, boolean commandsAllowed, long dayTime) {
        return darkStormyNight || commandsAllowed || dayTime >= DRY_SKY_UNTIL;
    }

    /** NoHit challenge: a player has half a heart. */
    public static final double NO_HIT_MAX_HEALTH = 1.0;

    /**
     * Records a Crimson Bottle drinker. True once every online player has drunk within {@link #BOTTLE_WINDOW_TICKS}; the record
     * is then cleared. Players who left and drinks that are too old are forgotten.
     */
    public static <T> boolean everyoneDrank(java.util.Map<T, Long> drinkers, java.util.Set<T> online, T drinker, long gameTime) {
        drinkers.keySet().retainAll(online);
        drinkers.entrySet().removeIf(e -> gameTime - e.getValue() > BOTTLE_WINDOW_TICKS);
        drinkers.put(drinker, gameTime);
        if (!drinkers.keySet().containsAll(online)) {
            return false;
        }
        drinkers.clear();
        return true;
    }
}
