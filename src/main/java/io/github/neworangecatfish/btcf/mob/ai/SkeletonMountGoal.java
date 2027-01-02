package io.github.neworangecatfish.btcf.mob.ai;

import io.github.neworangecatfish.btcf.mob.MobRules;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * BTW SkeletonMountBehavior: a skeleton walks to a spider without a rider within 16 blocks (4 up and down) and climbs on it
 * once closer than about 2.3 blocks. Only when the difficulty parameter ShouldSkeletonsSeekSpiderMounts is on (default off).
 */
public class SkeletonMountGoal extends Goal {
    private static final double RANGE = 16.0D;
    private static final double MOUNT_DIST_SQ = 5.25D;

    private final Mob skeleton;
    private final double speed;
    private Spider spider;
    private int cooldown;
    private int repath;

    public SkeletonMountGoal(Mob skeleton, double speed) {
        this.skeleton = skeleton;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!MobRules.skeletonsSeekSpiderMounts() || skeleton.isPassenger() || skeleton.isVehicle() || skeleton.getTarget() != null) {
            return false;
        }
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        cooldown = reducedTickDelay(20);
        AABB box = skeleton.getBoundingBox().inflate(RANGE, 4.0D, RANGE);
        List<Spider> spiders = skeleton.level().getEntitiesOfClass(Spider.class, box, s -> s.isAlive() && s.getPassengers().isEmpty()
                && !(s instanceof io.github.neworangecatfish.btcf.mite.MiteMob));
        spider = spiders.stream().min(Comparator.comparingDouble(skeleton::distanceToSqr)).orElse(null);
        return spider != null;
    }

    @Override
    public boolean canContinueToUse() {
        return spider != null && spider.isAlive() && spider.getPassengers().isEmpty() && !skeleton.isPassenger() && skeleton.getTarget() == null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (skeleton.distanceToSqr(spider) < MOUNT_DIST_SQ) {
            skeleton.startRiding(spider);
            return;
        }
        if (--repath <= 0) {
            repath = 10;
            skeleton.getNavigation().moveTo(spider, speed);
        }
    }

    @Override
    public void stop() {
        spider = null;
    }
}
