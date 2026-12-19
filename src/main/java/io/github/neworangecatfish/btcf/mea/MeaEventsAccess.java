package io.github.neworangecatfish.btcf.mea;

import net.minecraft.world.entity.LivingEntity;

/** Test entry to the per-mob tick rules of {@link MeaEvents}. */
public final class MeaEventsAccess {
    private MeaEventsAccess() {}

    public static void tick(LivingEntity mob) {
        MeaEvents.tickMob(mob);
    }

    public static boolean angerAt(net.minecraft.world.entity.monster.ZombifiedPiglin piglin, net.minecraft.world.entity.player.Player player, double radius) {
        return MeaEvents.angerAt(piglin, player, radius);
    }
}
