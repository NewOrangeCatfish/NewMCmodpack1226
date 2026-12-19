package io.github.neworangecatfish.btcf.mob.ai;

import io.github.neworangecatfish.btcf.mob.AnimalEvents;
import io.github.neworangecatfish.btcf.mob.HungerCap;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.Level;

/**
 * Wild wolf moods from BTW CE (WolfEntity patch): hungry = not tame and not fully fed (hunts chickens, sheep, pigs); starving also
 * hunts cows; hostile = not tame and (starving, angry, or a full moon night after the first day) hunts players and villagers.
 */
public final class WildWolfRules {
    private WildWolfRules() {}

    public static boolean isWildAndHungry(Wolf wolf) {
        return !wolf.isTame() && AnimalEvents.cap(wolf).map(c -> !c.hunger.isFullyFed()).orElse(false);
    }

    public static boolean isWildAndStarving(Wolf wolf) {
        return !wolf.isTame() && AnimalEvents.cap(wolf).map(c -> c.hunger.isStarving()).orElse(false);
    }

    public static boolean isWildAndHostile(Wolf wolf) {
        if (wolf.isTame()) {
            return false;
        }
        HungerCap c = AnimalEvents.cap(wolf).orElse(null);
        if (c != null && c.hunger.isStarving()) {
            return true;
        }
        if (wolf.isAngry()) {
            return true;
        }
        Level level = wolf.level();
        return isFullMoonNight(level.getDayTime(), level.getMoonPhase());
    }

    /** Night window 13500 to 22500 on a full moon (phase 0), but not on the first day. */
    public static boolean isFullMoonNight(long dayTime, int moonPhase) {
        long t = dayTime % 24000L;
        return t > 13500 && t < 22500 && moonPhase == 0 && dayTime > 24000L;
    }
}
