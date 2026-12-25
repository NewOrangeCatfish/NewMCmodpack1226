package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.MobScaling;
import io.github.neworangecatfish.btcf.mixin.GhastAccessor;
import io.github.neworangecatfish.btcf.mob.CreeperGhast;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.Level;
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
 * fireballs of power 3 on a Blood Moon, a slower fire rate that depends on the dimension and stage, a reflected fireball that
 * does 5 damage instead of killing, and after such a hit a rage of 100 ticks (a fireball every 4 ticks at the nearest
 * player within 100 blocks). Not ported: keeping its distance, overworld spawn rules.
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
                && !(ghast instanceof CreeperGhast) && isReflected(e.getSource()) && rage(ghast) == 0) {
            startRage(ghast);
        }
    }

    /** A large fireball a player hit back. */
    public static boolean isReflected(DamageSource source) {
        return source.getDirectEntity() instanceof LargeFireball && source.getEntity() instanceof Player;
    }

    /** Damage of a reflected fireball: 5 under Nightmare Mode, otherwise the vanilla 1000. */
    public static float reflectedDamage(float vanilla) {
        return NightmareState.enabled() ? MobScaling.GHAST_REFLECTED_DAMAGE : vanilla;
    }

    /** The charge time at which a ghast fires (vanilla 20). */
    public static int fireThreshold(Ghast ghast, int vanilla) {
        if (!NightmareState.enabled()) {
            return vanilla;
        }
        return MobScaling.ghastFireThreshold(ghast.level().dimension() == Level.OVERWORLD, ghast.level().dimension() == Level.NETHER,
                NightmareMobs.isEclipsed(ghast), NightmareState.stage().progress(), ghast.getHealth() <= ghast.getMaxHealth() * 0.5F);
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
