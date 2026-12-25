package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Nightmare Mode zombie lunge: close to a player and with an empty hand, the zombie hops toward the player every 20 to 39
 * ticks (horizontal 0.8 = four times NM's 0.2 after owner playtest 2, up 0.34). Idea from Nightmare Mode (elmi2305, MIT), new code.
 */
public class LungeGoal extends Goal {
    private final Zombie zombie;
    private int cooldown;

    public LungeGoal(Zombie zombie) {
        this.zombie = zombie;
        this.setFlags(EnumSet.noneOf(Flag.class));
    }

    private boolean fits() {
        return NightmareState.enabled() && zombie.getTarget() instanceof Player target && target.isAlive()
                && NightmareRules.canLunge(zombie.distanceToSqr(target), zombie.onGround(),
                        !zombie.getMainHandItem().isEmpty(), !zombie.getNavigation().isDone());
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
            lunge();
            cooldown = NightmareRules.lungeCooldown(zombie.getRandom().nextInt(20));
        }
        cooldown--;
    }

    /** One hop toward the target. */
    public void lunge() {
        if (zombie.getTarget() == null) {
            return;
        }
        Vec3 d = zombie.getTarget().position().subtract(zombie.position());
        Vec3 flat = new Vec3(d.x, 0, d.z);
        if (flat.lengthSqr() < 1.0E-6) {
            flat = new Vec3(0, 0, 0);
        } else {
            flat = flat.normalize();
        }
        zombie.setDeltaMovement(flat.x * NightmareRules.LUNGE_HORIZONTAL, NightmareRules.LUNGE_UP, flat.z * NightmareRules.LUNGE_HORIZONTAL);
        zombie.hasImpulse = true;
    }
}
