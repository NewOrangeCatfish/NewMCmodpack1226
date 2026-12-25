package io.github.neworangecatfish.btcf.underworld.mob;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Sinks into the ground, waits a moment and comes up beside the player (Nightmare Mode's burrow, elmi2305, MIT; new code).
 * Unlike the source it stays where it is when the ground beside the player is far above or below them.
 */
public class BurrowGoal extends Goal {
    private static final double DEPTH = 3.0;
    private static final double STEP = 0.2;
    private static final int COOLDOWN = 80;

    private final Mob mob;
    private final int wait;
    private final double minDistance;
    private Player target;
    private Vec3 from;
    private Vec3 to;
    private int phase;
    private int timer;
    private int ready = 20;

    public BurrowGoal(Mob mob, int wait, double minDistance) {
        this.mob = mob;
        this.wait = wait;
        this.minDistance = minDistance;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (mob.tickCount < ready || !mob.onGround()) {
            return false;
        }
        Player player = mob.level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), 25.0, EntitySelector.NO_CREATIVE_OR_SPECTATOR);
        if (player == null || mob.distanceToSqr(player) < 36.0) {
            return false;
        }
        target = player;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return phase != 0;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        from = mob.position();
        to = from;
        phase = 1;
        mob.getNavigation().stop();
        mob.noPhysics = true;
    }

    private void place(double x, double y, double z) {
        mob.setPos(x, y, z);
        mob.setDeltaMovement(Vec3.ZERO);
        mob.fallDistance = 0.0F;
    }

    @Override
    public void tick() {
        if (phase == 1) {
            if (mob.tickCount % 4 == 0) {
                mob.playSound(SoundEvents.GRAVEL_BREAK, 1.0F, 0.9F);
            }
            double y = Math.max(from.y - DEPTH, mob.getY() - STEP);
            place(from.x, y, from.z);
            if (y <= from.y - DEPTH + 0.05) {
                mob.setInvisible(true);
                timer = wait;
                phase = 2;
            }
        } else if (phase == 2) {
            place(from.x, from.y - DEPTH, from.z);
            if (--timer <= 0) {
                to = spot();
                place(to.x, to.y - DEPTH, to.z);
                mob.setInvisible(false);
                phase = 3;
            }
        } else if (phase == 3) {
            if (mob.tickCount % 3 == 0) {
                mob.playSound(SoundEvents.GRAVEL_BREAK, 1.0F, 0.9F);
            }
            double y = Math.min(to.y, mob.getY() + STEP);
            place(to.x, y, to.z);
            if (y >= to.y - 0.05) {
                surface();
                mob.setTarget(target);
            }
        }
    }

    /** A point on the ground beside the player, or where the mob went down when there is none near their height. */
    private Vec3 spot() {
        double radius = Math.max(0.75, minDistance) + mob.getRandom().nextDouble() * 0.25;
        double angle = mob.getRandom().nextDouble() * 2.0 * Math.PI;
        double x = target.getX() + Math.cos(angle) * radius;
        double z = target.getZ() + Math.sin(angle) * radius;
        int top = mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
        return Math.abs(top - target.getY()) > 5.0 ? from : new Vec3(x, top, z);
    }

    private void surface() {
        place(to.x, to.y, to.z);
        phase = 0;
        mob.noPhysics = false;
        mob.setInvisible(false);
    }

    @Override
    public void stop() {
        if (phase != 0) {
            surface();
        }
        ready = mob.tickCount + COOLDOWN;
    }
}
