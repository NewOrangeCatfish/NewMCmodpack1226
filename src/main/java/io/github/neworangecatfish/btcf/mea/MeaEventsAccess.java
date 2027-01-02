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

    public static void curseOne(net.minecraft.world.entity.player.Player player) {
        MeaEvents.curseOne(player);
    }

    public static int curse(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        return MeaEvents.curse(level, pos);
    }

    public static boolean summonSkeletonNear(net.minecraft.world.entity.Mob wither) {
        return MeaEvents.summonSkeletonNear(wither);
    }

    public static void witherSummon(net.minecraft.world.entity.boss.wither.WitherBoss wither) {
        MeaEvents.witherSummon(wither);
    }

    public static void endermanMoveTarget(net.minecraft.world.entity.monster.EnderMan em) {
        MeaEvents.endermanMoveTarget(em);
    }
}
