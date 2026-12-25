package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.mob.FireSpider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.SmallFireball;

/**
 * What Nightmare Mode spiders throw in place of, or with, their web (ideas and numbers from Nightmare Mode 1.1.6 by elmi2305,
 * MIT; new code). A fire spider throws a small fireball. Another spider now and then throws a large one; an eclipsed spider
 * never webs and throws a small fireball, a jungle spider or a creeper riding a large one.
 */
public final class SpiderShots {
    public static final int FIRE_DELAY = 600;
    public static final int BURNING_FIRE_DELAY = 100;

    public enum Shot { NONE, SMALL, LARGE, LARGE_WITH_SPIDER, LARGE_WITH_CREEPER }

    private SpiderShots() {}

    /** The shot for a spider that is not a fire spider: {@code rare} is the 1 in 200 (1 in 4 eclipsed) large fireball. */
    public static Shot pick(boolean eclipsed, boolean rare, int roll3) {
        if (rare) {
            return Shot.LARGE;
        }
        if (!eclipsed) {
            return Shot.NONE;
        }
        return roll3 == 0 ? Shot.SMALL : roll3 == 1 ? Shot.LARGE_WITH_SPIDER : Shot.LARGE_WITH_CREEPER;
    }

    public static void shoot(Spider spider, LivingEntity target, Shot shot) {
        if (shot == Shot.NONE) {
            return;
        }
        var level = spider.level();
        double dx = target.getX() - spider.getX();
        double dy = target.getY(0.5D) - spider.getY(0.5D) - 0.5D;
        double dz = target.getZ() - spider.getZ();
        if (shot == Shot.LARGE_WITH_SPIDER || shot == Shot.LARGE_WITH_CREEPER) {
            dy -= 0.5D;
        }
        AbstractHurtingProjectile ball = shot == Shot.SMALL
                ? new SmallFireball(level, spider, dx, dy, dz)
                : new LargeFireball(level, spider, dx, dy, dz, 1);
        ball.setPos(spider.getX(), spider.getY(0.5D) + 0.5D, spider.getZ());
        level.addFreshEntity(ball);
        level.levelEvent(null, 1018, spider.blockPosition(), 0);
        Mob rider = shot == Shot.LARGE_WITH_SPIDER ? BtcfMobs.JUNGLE_SPIDER.get().create(level)
                : shot == Shot.LARGE_WITH_CREEPER ? net.minecraft.world.entity.EntityType.CREEPER.create(level) : null;
        if (rider != null) {
            rider.moveTo(spider.getX(), spider.getY(), spider.getZ(), spider.getYRot(), 0.0F);
            level.addFreshEntity(rider);
            rider.startRiding(ball, true);
        }
    }

    /**
     * Throws what a Nightmare spider throws. Returns the number of ticks until the next shot, or -1 when the web and its own
     * delay go ahead as usual.
     */
    public static int onSpit(Spider spider, LivingEntity target) {
        if (!NightmareState.enabled()) {
            return -1;
        }
        if (spider instanceof FireSpider) {
            shoot(spider, target, Shot.SMALL);
            return spider.isOnFire() ? BURNING_FIRE_DELAY : FIRE_DELAY;
        }
        var random = spider.getRandom();
        boolean eclipsed = NightmareMobs.isEclipsed(spider);
        Shot shot = pick(eclipsed, random.nextInt(eclipsed ? 4 : 200) == 0, random.nextInt(3));
        shoot(spider, target, shot);
        // Not eclipsed, the web flies as well and sets the delay.
        return eclipsed ? (random.nextInt(3) + 1) * 100 : -1;
    }
}
