package io.github.neworangecatfish.btcf.mob.ai;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * BTW PanicOnHeadCrabBehavior: while a squid sits on its head, the animal runs to random spots (radius 5, 4 up and down)
 * at speed 1.0 until the squid is gone.
 */
public class PanicOnHeadCrabGoal extends Goal {
    private final PathfinderMob mob;
    private final double speed;
    private Vec3 spot;

    public PanicOnHeadCrabGoal(PathfinderMob mob, double speed) {
        this.mob = mob;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    public static boolean hasHeadCrab(net.minecraft.world.entity.Entity e) {
        return e.getPassengers().stream().anyMatch(p -> p instanceof Squid);
    }

    @Override
    public boolean canUse() {
        if (!hasHeadCrab(mob)) {
            return false;
        }
        spot = DefaultRandomPos.getPos(mob, 5, 4);
        return spot != null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        mob.getNavigation().moveTo(spot.x, spot.y, spot.z, speed);
    }

    @Override
    public boolean canContinueToUse() {
        return !mob.getNavigation().isDone() && hasHeadCrab(mob);
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }
}
