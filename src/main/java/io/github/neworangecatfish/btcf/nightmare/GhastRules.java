package io.github.neworangecatfish.btcf.nightmare;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.Difficulty;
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
 * player within 100 blocks). It backs off to stay
 * away from a player within 16 blocks, and on a Blood Moon in the Nether (or at a carved pumpkin) sees through walls from twice
 * as far. Overworld ghasts come on a Blood Moon, in an eclipse or on a Hell night.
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

    /**
     * The charge time a ghast is set to after firing (vanilla -40): -10 to -30, and in the Nether times 0.7 after the Wither,
     * else 0.8 below half health, else 1.2. Nightmare ghasts so fire again sooner than vanilla ones.
     */
    public static int cooldown(Ghast ghast, int vanilla) {
        if (!NightmareState.enabled()) {
            return vanilla;
        }
        int base = -10 - ghast.getRandom().nextInt(21);
        if (ghast.level().dimension() != Level.NETHER) {
            return base;
        }
        float factor = NightmareState.stage().progress() >= 2 ? 0.7F : ghast.getHealth() <= ghast.getMaxHealth() * 0.5F ? 0.8F : 1.2F;
        return (int) (base * factor);
    }

    /** The charge time at which the warning cry sounds (vanilla 10). */
    public static int warnThreshold(Ghast ghast, int vanilla) {
        if (!NightmareState.enabled()) {
            return vanilla;
        }
        if (ghast.level().dimension() == Level.OVERWORLD && !NightmareMobs.isEclipsed(ghast)) {
            return vanilla * 2;
        }
        int p = NightmareState.stage().progress();
        return p > 0 ? vanilla - p * 2 - 1 : vanilla;
    }

    /** A Blood Moon in the Nether, or a target wearing a carved pumpkin: long sight, through walls. */
    public static boolean longSight(Ghast ghast, net.minecraft.world.entity.LivingEntity target) {
        if (!NightmareState.enabled() || ghast instanceof CreeperGhast) {
            return false;
        }
        return NightmareState.bloodMoon() && ghast.level().dimension() == Level.NETHER
                || target instanceof Player p && p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD)
                        .is(net.minecraft.world.item.Items.CARVED_PUMPKIN);
    }

    public static final double KEEP_AWAY_SQ = 256.0;
    public static final double KEEP_AWAY_TARGET = 24.0;

    /** A ghast closer than 16 blocks to its target heads for a point 24 blocks further away; true when it did. */
    public static boolean backOff(Ghast ghast) {
        net.minecraft.world.entity.LivingEntity target = ghast.getTarget();
        if (target == null || !target.isAlive() || ghast.distanceToSqr(target) >= KEEP_AWAY_SQ) {
            return false;
        }
        net.minecraft.world.phys.Vec3 away = ghast.position().subtract(target.position());
        double len = away.length();
        if (len < 1.0E-4) {
            return false;
        }
        ghast.getMoveControl().setWantedPosition(ghast.getX() + away.x / len * KEEP_AWAY_TARGET,
                ghast.getY() + away.y / len * KEEP_AWAY_TARGET + ghast.getRandom().nextDouble() * 8.0 - 4.0,
                ghast.getZ() + away.z / len * KEEP_AWAY_TARGET, 1.0);
        return true;
    }

    @SubscribeEvent
    public static void onMove(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof Ghast ghast) || ghast instanceof CreeperGhast || ghast.level().isClientSide
                || ghast.tickCount % 10 != 0 || !NightmareState.enabled()) {
            return;
        }
        if (ghast.getTarget() == null && NightmareState.bloodMoon() && ghast.level().dimension() == Level.NETHER) {
            Player far = ghast.level().getNearestPlayer(ghast.getX(), ghast.getY(), ghast.getZ(), 128.0, true);
            if (far != null && !far.isCreative()) {
                ghast.setTarget(far);
            }
        }
        backOff(ghast);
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

    /**
     * Ghasts in the overworld (the biome modifier ghast_overworld adds them, weight 1): only on a Blood Moon, in an eclipse or on a
     * Hell night, at height 63 or above, one try in eight.
     */
    @SubscribeEvent
    public static void overworldSpawn(MobSpawnEvent.SpawnPlacementCheck e) {
        if (e.getEntityType() != EntityType.GHAST || e.getLevel().getLevel().dimension() != Level.OVERWORLD
                || e.getSpawnType() != MobSpawnType.NATURAL && e.getSpawnType() != MobSpawnType.CHUNK_GENERATION) {
            return;
        }
        boolean night = NightmareState.enabled() && (NightmareState.bloodMoon() || NightmareState.eclipse() || NightmareState.hell());
        boolean allowed = night && e.getPos().getY() >= 63 && e.getRandom().nextInt(8) == 0
                && e.getLevel().getDifficulty() != Difficulty.PEACEFUL
                && e.getLevel().getBlockState(e.getPos().below()).isValidSpawn(e.getLevel(), e.getPos().below(), EntityType.GHAST);
        e.setResult(allowed ? Event.Result.ALLOW : Event.Result.DENY);
    }
}
