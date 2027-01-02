package io.github.neworangecatfish.btcf.mob.ai;

import io.github.neworangecatfish.btcf.mob.squid.SquidEvents;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;

/**
 * An idle zombie goes into the water for a squid, takes it on its head and walks back out with it (owner, 2027-01-02: seen in
 * Nightmare Mode). Neither BTW CE 3.1.1 nor Nightmare Mode 1.1.6 has a rule that sends a zombie into water (read): BTW's zombies
 * go after squids that are out of it. So every number here is our own (inferred) and kept small, so that zombies do not all end up
 * in the sea: shallow squids only, within {@link #RANGE}, now and then, and not while two others nearby already wear one.
 * The squid does the jumping (SquidEvents); it stays on the zombie until the zombie dies.
 */
public class FetchSquidGoal extends Goal {
    public static final double RANGE = 12.0;
    /** A squid with no floor this close under it is out of a wading zombie's reach. */
    public static final int MAX_DEPTH = 3;
    public static final int LOOK_EVERY = 40;
    /** One look in this many goes, when there is a squid to get. */
    public static final int CHANCE = 3;
    public static final int FETCH_TICKS = 300;
    public static final int RETURN_TICKS = 400;
    public static final int REST_TICKS = 1200;
    public static final int NEARBY_LIMIT = 2;
    private static final double NEARBY = 32.0;

    private final Zombie zombie;
    private Squid squid;
    private BlockPos home;
    private long next;
    private int ticks;
    private boolean returning;

    public FetchSquidGoal(Zombie zombie) {
        this.zombie = zombie;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** The drowned live in the water already, and the other zombie kinds keep their own ways. */
    public static boolean fetches(Zombie z) {
        return z.getType() == EntityType.ZOMBIE || z.getType() == EntityType.HUSK || z.getType() == EntityType.ZOMBIE_VILLAGER;
    }

    @Override
    public boolean canUse() {
        long now = zombie.level().getGameTime();
        if (now < next) {
            return false;
        }
        next = now + LOOK_EVERY;
        if (zombie.getRandom().nextInt(CHANCE) != 0 || !free()) {
            return false;
        }
        squid = find();
        return squid != null;
    }

    private boolean free() {
        return zombie.isAlive() && !zombie.isBaby() && !zombie.isVehicle() && !zombie.isPassenger() && zombie.getTarget() == null;
    }

    /** The nearest squid this zombie could wade or swim to, or null. */
    public Squid find() {
        if (zombie.level().getEntitiesOfClass(Zombie.class, zombie.getBoundingBox().inflate(NEARBY), SquidEvents::carriesSquid)
                .size() >= NEARBY_LIMIT) {
            return null;
        }
        List<Squid> squids = zombie.level().getEntitiesOfClass(Squid.class, zombie.getBoundingBox().inflate(RANGE, RANGE / 2, RANGE),
                s -> s.getType() == EntityType.SQUID && reachable(s));
        Squid best = null;
        for (Squid s : squids) {
            if (best == null || s.distanceToSqr(zombie) < best.distanceToSqr(zombie)) {
                best = s;
            }
        }
        return best;
    }

    private static boolean reachable(Squid s) {
        if (!s.isAlive() || s.isPassenger() || !s.isInWater()) {
            return false;
        }
        BlockPos pos = s.blockPosition();
        for (int i = 1; i <= MAX_DEPTH; i++) {
            if (!s.level().getBlockState(pos.below(i)).getCollisionShape(s.level(), pos.below(i)).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void start() {
        home = zombie.blockPosition();
        ticks = 0;
        returning = false;
    }

    @Override
    public boolean canContinueToUse() {
        if (!zombie.isAlive() || zombie.getTarget() instanceof Player) {
            return false;
        }
        if (returning) {
            return ticks < RETURN_TICKS && zombie.isVehicle() && (zombie.isInWater() || !zombie.blockPosition().closerThan(home, 3.0));
        }
        return ticks < FETCH_TICKS && squid != null && squid.isAlive() && (squid.getVehicle() == null || squid.getVehicle() == zombie);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (!returning && squid.getVehicle() == zombie) {
            returning = true;
            ticks = 0;
            zombie.getNavigation().stop();
            // a path out over the surface, not along the bottom
            zombie.getNavigation().setCanFloat(true);
        }
        if (returning) {
            if (ticks % 20 == 0) {
                zombie.getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.0);
            }
            // swim up and scramble out over the edge
            if (zombie.isInWater()) {
                zombie.getJumpControl().jump();
                if (zombie.getNavigation().isDone()) {
                    zombie.getMoveControl().setWantedPosition(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.0);
                }
            }
        } else {
            zombie.getLookControl().setLookAt(squid);
            if (ticks % 10 == 0) {
                zombie.getNavigation().moveTo(squid.getX(), squid.getY(), squid.getZ(), 1.0);
            }
            if (zombie.getNavigation().isDone()) {
                zombie.getMoveControl().setWantedPosition(squid.getX(), squid.getY(), squid.getZ(), 1.0);
            }
            if (zombie.isInWater() && squid.getY() > zombie.getY() + 1.0) {
                zombie.getJumpControl().jump();
            }
        }
        ticks++;
    }

    @Override
    public void stop() {
        squid = null;
        zombie.getNavigation().stop();
        zombie.getNavigation().setCanFloat(false);
        next = zombie.level().getGameTime() + REST_TICKS;
    }
}
