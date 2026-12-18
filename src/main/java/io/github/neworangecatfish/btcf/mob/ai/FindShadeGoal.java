package io.github.neworangecatfish.btcf.mob.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * BTW FindShadeBehavior and RestrictSunWithoutTarget for the dire wolf: in daylight, standing under open sky, it looks for a
 * covered spot within 24 blocks (6 up and down) and walks there. It does this when it has no target, or has one it cannot reach.
 */
public class FindShadeGoal extends Goal {
    private final PathfinderMob mob;
    private final double speed;
    private final int horizontal;
    private final int vertical;
    private BlockPos shade;
    private int cooldown;

    public FindShadeGoal(PathfinderMob mob, double speed, int horizontal, int vertical) {
        this.mob = mob;
        this.speed = speed;
        this.horizontal = horizontal;
        this.vertical = vertical;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    public static boolean isExposedDaylight(PathfinderMob mob) {
        return mob.level().isDay() && !mob.level().isRaining() && mob.level().canSeeSky(mob.blockPosition());
    }

    @Override
    public boolean canUse() {
        if (!isExposedDaylight(mob)) {
            return false;
        }
        boolean hasReachableTarget = mob.getTarget() != null && mob.getNavigation().getPath() != null;
        if (hasReachableTarget) {
            return false;
        }
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        cooldown = 40;
        shade = findShade();
        return shade != null;
    }

    private BlockPos findShade() {
        BlockPos origin = mob.blockPosition();
        for (int i = 0; i < 12; i++) {
            BlockPos c = origin.offset(mob.getRandom().nextInt(2 * horizontal + 1) - horizontal,
                    mob.getRandom().nextInt(2 * vertical + 1) - vertical, mob.getRandom().nextInt(2 * horizontal + 1) - horizontal);
            if (!mob.level().canSeeSky(c) && mob.level().getBlockState(c).isAir() && mob.level().getBlockState(c.below()).isSolid()
                    && mob.getNavigation().createPath(c, 0) != null) {
                return c;
            }
        }
        return null;
    }

    @Override
    public void start() {
        mob.getNavigation().moveTo(shade.getX() + 0.5, shade.getY(), shade.getZ() + 0.5, speed);
    }

    @Override
    public boolean canContinueToUse() {
        return !mob.getNavigation().isDone() && isExposedDaylight(mob);
    }

    @Override
    public void stop() {
        shade = null;
    }
}
