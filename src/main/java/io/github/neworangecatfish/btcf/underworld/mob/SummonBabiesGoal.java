package io.github.neworangecatfish.btcf.underworld.mob;

import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/** Calls three baby zombies up out of the soil around the mob (Nightmare Mode, elmi2305, MIT; new code). */
public class SummonBabiesGoal extends Goal {
    private static final int COOLDOWN = 400;
    private static final double DEPTH = 3.0;
    private static final int RISE_TICKS = 16;

    private record Rising(Zombie baby, Vec3 top) {
    }

    private final Mob mob;
    private final List<Rising> rising = new ArrayList<>();
    private Player target;
    private int rise;
    private int ready = 20;

    public SummonBabiesGoal(Mob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (mob.tickCount < ready) {
            return false;
        }
        Player player = mob.level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), 20.0, EntitySelector.NO_CREATIVE_OR_SPECTATOR);
        if (player == null || mob.distanceToSqr(player) > 36.0) {
            return false;
        }
        target = player;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return !rising.isEmpty();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        rising.clear();
        rise = 0;
        for (int attempt = 0; attempt < 50 && rising.size() < 3; attempt++) {
            double radius = 2.5 + mob.getRandom().nextDouble() * 2.5;
            double angle = mob.getRandom().nextDouble() * 2.0 * Math.PI;
            double x = mob.getX() + Math.cos(angle) * radius;
            double z = mob.getZ() + Math.sin(angle) * radius;
            if (square(x - target.getX()) + square(z - target.getZ()) < 4.0) {
                continue;
            }
            int top = mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
            if (top < mob.getY() - 5 || top > mob.getY() + 10) {
                continue;
            }
            Zombie baby = EntityType.ZOMBIE.create(mob.level());
            if (baby == null) {
                continue;
            }
            baby.setBaby(true);
            baby.moveTo(x, top - DEPTH, z, mob.getRandom().nextFloat() * 360.0F, 0.0F);
            baby.noPhysics = true;
            if (mob.level().addFreshEntity(baby)) {
                rising.add(new Rising(baby, new Vec3(x, top, z)));
            }
        }
        mob.getNavigation().stop();
        if (rising.isEmpty()) {
            ready = mob.tickCount + COOLDOWN;
        }
    }

    private static double square(double d) {
        return d * d;
    }

    @Override
    public void tick() {
        if (++rise >= RISE_TICKS) {
            finish();
            return;
        }
        for (Rising r : rising) {
            if (r.baby().isAlive()) {
                r.baby().setPos(r.top().x, r.top().y - DEPTH + DEPTH * rise / RISE_TICKS, r.top().z);
                r.baby().setDeltaMovement(Vec3.ZERO);
                r.baby().noPhysics = true;
            }
        }
    }

    private void finish() {
        for (Rising r : rising) {
            if (r.baby().isAlive()) {
                r.baby().setPos(r.top().x, r.top().y, r.top().z);
                r.baby().setDeltaMovement(Vec3.ZERO);
                r.baby().noPhysics = false;
                r.baby().setTarget(target);
            }
        }
        rising.clear();
        ready = mob.tickCount + COOLDOWN;
    }

    @Override
    public void stop() {
        if (!rising.isEmpty()) {
            finish();
        }
    }
}
