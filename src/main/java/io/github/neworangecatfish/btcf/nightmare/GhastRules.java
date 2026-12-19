package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.MobScaling;
import io.github.neworangecatfish.btcf.mixin.GhastAccessor;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode ghast rules (numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): health 20 plus 8 per stage,
 * fireballs of power 3 on a Blood Moon, and a rage of 100 ticks after a player hurts it (a fireball every 4 ticks at the
 * nearest player within 100 blocks). Not ported: keeping its distance, overworld spawn rules, eclipse behaviour.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class GhastRules {
    private static final String RAGE = "btcf_nm_rage";

    private GhastRules() {}

    public static void applySpawn(Ghast ghast, boolean bloodMoon) {
        ((GhastAccessor) ghast).btcf$setExplosionPower(MobScaling.ghastExplosionPower(bloodMoon));
    }

    public static void startRage(Ghast ghast) {
        ghast.getPersistentData().putInt(RAGE, 1);
    }

    public static int rage(Ghast ghast) {
        return ghast.getPersistentData().getInt(RAGE);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (e.getEntity() instanceof Ghast ghast && !ghast.level().isClientSide && NightmareState.enabled()
                && e.getSource().getEntity() instanceof Player && rage(ghast) == 0) {
            startRage(ghast);
        }
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (e.getEntity() instanceof Ghast ghast && !ghast.level().isClientSide && NightmareState.enabled() && rage(ghast) > 0) {
            Player target = ghast.level().getNearestPlayer(ghast, 100.0D);
            rageStep(ghast, target);
        }
    }

    /** One tick of rage: counts up, shoots on every 4th tick when there is a target, ends after 100. */
    public static boolean rageStep(Ghast ghast, Player target) {
        int r = rage(ghast) + 1;
        boolean shot = false;
        if (target != null && r % MobScaling.GHAST_RAGE_INTERVAL == 0) {
            Vec3 look = ghast.getViewVector(1.0F);
            double sx = ghast.getX() + look.x;
            double sy = ghast.getY(0.5D);
            double sz = ghast.getZ() + look.z;
            double dx = target.getX() - sx;
            double dy = target.getEyeY() - sy;
            double dz = target.getZ() - sz;
            LargeFireball ball = new LargeFireball(ghast.level(), ghast, dx, dy, dz, 1);
            ball.setPos(sx + look.x * 2.0, sy, sz + look.z * 2.0);
            ghast.level().addFreshEntity(ball);
            shot = true;
        }
        ghast.getPersistentData().putInt(RAGE, r > MobScaling.GHAST_RAGE_TICKS ? 0 : r);
        return shot;
    }
}
