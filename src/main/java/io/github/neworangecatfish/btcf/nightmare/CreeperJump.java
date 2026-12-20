package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Nightmare Mode creeper hop: a creeper that is lit jumps at the nearest player in the last 8 ticks of its fuse, so there is no
 * time to run once it has left the ground (NM EntityCreeperMixin.jumpBeforeExploding, MIT, new code). Owner playtest 2
 * (2026-12-20): it used to hop on sight; now it only hops right before the blast, three times as far as NM's hop.
 */
public final class CreeperJump {
    private CreeperJump() {}

    /** Called once per creeper tick with its fuse numbers. Returns true when it jumped. */
    public static boolean onTick(Creeper creeper, int swell, int maxSwell, int swellDir) {
        if (creeper.level().isClientSide() || !NightmareState.enabled() || !NightmareRules.creeperJumpDue(swell, maxSwell, swellDir)) {
            return false;
        }
        Player target = creeper.getTarget() instanceof Player p && p.isAlive() ? p
                : creeper.level().getNearestPlayer(creeper, NightmareRules.CREEPER_JUMP_RANGE);
        if (target == null) {
            return false;
        }
        jump(creeper, target);
        return true;
    }

    /** One hop toward the player. */
    public static void jump(Creeper creeper, Player target) {
        Vec3 d = target.position().subtract(creeper.position());
        Vec3 flat = new Vec3(d.x, 0, d.z);
        flat = flat.lengthSqr() < 1.0E-6 ? Vec3.ZERO : flat.normalize();
        creeper.setDeltaMovement(flat.x * NightmareRules.CREEPER_JUMP_HORIZONTAL, NightmareRules.CREEPER_JUMP_UP,
                flat.z * NightmareRules.CREEPER_JUMP_HORIZONTAL);
        creeper.hasImpulse = true;
        creeper.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
    }
}
