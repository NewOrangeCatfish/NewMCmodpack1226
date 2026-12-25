package io.github.neworangecatfish.btcf.mob.squid;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Squid;

/** Swims at the squid's target at 0.4 per tick while staying below the surface (unless possessed). Added after the vanilla movement goal so it wins. */
public class SquidHuntGoal extends Goal {
    private final Squid squid;

    public SquidHuntGoal(Squid squid) {
        this.squid = squid;
    }

    @Override
    public boolean canUse() {
        SquidState s = SquidEvents.state(squid);
        return s != null && s.target != null && !squid.isPassenger();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        SquidState s = SquidEvents.state(squid);
        LivingEntity t = s == null ? null : s.target;
        if (t == null) {
            return;   // SquidEvents clears the target on tick; vanilla still ticks running goals on odd ticks
        }
        double dx = t.getX() - squid.getX();
        double dy = t.getY() + t.getEyeHeight() - (squid.getY() + squid.getBbHeight() / 2.0);
        double dz = t.getZ() - squid.getZ();
        double d2 = dx * dx + dy * dy + dz * dz;
        if (d2 <= 0.25) {
            squid.setMovementVector(0, 0, 0);
            return;
        }
        double d = Math.sqrt(d2);
        float vx = (float) (dx / d * 0.4), vy = (float) (dy / d * 0.4), vz = (float) (dz / d * 0.4);
        float depth = SquidEvents.depthBeneathSurface(squid, 1.0F);
        if (squid instanceof io.github.neworangecatfish.btcf.underworld.mob.VoidSquid) {
            // it swims in air: there is no surface to stay under
        } else if (!SquidEvents.isPossessed(squid)) {
            if (depth < SquidRules.ATTACK_DEPTH) {
                if (vy > -0.1F) {
                    vy = -0.1F;
                }
            } else if (vy > 0.0F && vy > depth - SquidRules.ATTACK_DEPTH) {
                vy = depth - SquidRules.ATTACK_DEPTH;
            }
        } else if (squid.isInWater() && depth < SquidRules.ATTACK_DEPTH && s.leapCountdown <= 0) {
            SquidEvents.possessedLeap(squid, s);
        }
        squid.setMovementVector(vx, vy, vz);
    }
}
