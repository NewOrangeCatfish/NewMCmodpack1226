package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Nightmare Mode: a creeper with a player in sight leaps at them from 2 to 7 blocks away, every 30 to 49 ticks, before it
 * blows up (changelog "creepers leap at the player before exploding"). Idea from Nightmare Mode (MIT), new code; the distances
 * and the hop strength are inferred (the NM leap code was not read), so they need a playtest.
 */
public class CreeperLeapGoal extends Goal {
    private final Creeper creeper;
    private int cooldown;

    public CreeperLeapGoal(Creeper creeper) {
        this.creeper = creeper;
        this.setFlags(EnumSet.noneOf(Flag.class));
    }

    private boolean fits() {
        return NightmareState.enabled() && creeper.getTarget() instanceof Player target && target.isAlive()
                && NightmareRules.canCreeperLeap(creeper.distanceToSqr(target), creeper.onGround(), creeper.getSensing().hasLineOfSight(target));
    }

    @Override
    public boolean canUse() {
        return fits();
    }

    @Override
    public boolean canContinueToUse() {
        return fits();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (cooldown <= 0) {
            leap();
            cooldown = NightmareRules.creeperLeapCooldown(creeper.getRandom().nextInt(20));
        }
        cooldown--;
    }

    /** One hop toward the target. */
    public void leap() {
        if (creeper.getTarget() == null) {
            return;
        }
        Vec3 d = creeper.getTarget().position().subtract(creeper.position());
        Vec3 flat = new Vec3(d.x, 0, d.z);
        flat = flat.lengthSqr() < 1.0E-6 ? Vec3.ZERO : flat.normalize();
        creeper.setDeltaMovement(flat.x * NightmareRules.CREEPER_LEAP_HORIZONTAL, NightmareRules.CREEPER_LEAP_UP, flat.z * NightmareRules.CREEPER_LEAP_HORIZONTAL);
        creeper.hasImpulse = true;
    }
}
