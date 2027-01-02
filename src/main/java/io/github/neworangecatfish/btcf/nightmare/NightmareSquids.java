package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.core.nightmare.SquidNightmareRules;
import io.github.neworangecatfish.btcf.mob.squid.SquidRules;
import io.github.neworangecatfish.btcf.mob.squid.SquidState;
import io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWither;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Nightmare Mode squids (nm054), read from Nightmare Mode 1.1.6 (elmi2305, MIT; new code): stage health, a tentacle that sees through walls
 * from 8 blocks and teleports its prey to the squid, parrying with a sword, faster tentacles, blinding and poisoning heads, hunting
 * from the Nether on, and no squids near the Bloodwither. Numbers in {@link SquidNightmareRules}. Hooked in from
 * {@link io.github.neworangecatfish.btcf.mob.squid.SquidEvents}; everything is off while Nightmare Mode is off.
 */
public final class NightmareSquids {
    private NightmareSquids() {}

    private static int stage() {
        return NightmareState.stage().progress();
    }

    /** 1, or 2 with the challenge Buffed Squids; Cancer Mode's "Buff Squids" button adds 0.013 a press. */
    public static double bonus() {
        return (NightmareToggles.buffedSquids() ? 2.0 : 1.0) * (NightmareToggles.cancer() ? CancerSession.squidStrength() : 1.0);
    }

    private static boolean on() {
        return NightmareState.enabled();
    }

    public static boolean eclipsed(Squid squid) {
        return NightmareMobs.isEclipsed(squid);
    }

    /** Stage health and the eclipse mark, set once when a new squid joins. */
    public static void onJoin(Squid squid, boolean loadedFromDisk) {
        if (!on() || loadedFromDisk) {
            return;
        }
        if (NightmareState.eclipse() || NightmareState.evolvedMobs() && squid.getRandom().nextInt(24) == 0) {
            squid.getPersistentData().putBoolean(NightmareMobs.ECLIPSED, true);
        }
        double nite = NiteMode.mobMultiplier(squid);
        NightmareMobs.setBase(squid, Attributes.MAX_HEALTH, SquidNightmareRules.health(stage(), bonus(), nite));
        squid.setHealth(squid.getMaxHealth());
    }

    public static int cooldownDrain() {
        return on() ? SquidNightmareRules.cooldownDrain(stage(), bonus()) : 1;
    }

    public static int cooldown() {
        return on() ? SquidNightmareRules.tentacleCooldown(stage()) : SquidRules.TENTACLE_COOLDOWN;
    }

    public static int headPeriod() {
        return on() ? SquidNightmareRules.headBitePeriod(bonus()) : SquidRules.HEAD_CRAB_PERIOD;
    }

    public static int headDelay() {
        return on() ? SquidNightmareRules.headBiteDelay(bonus()) : SquidRules.HEAD_CRAB_DELAY;
    }

    public static double aggroRange(Squid squid, double base) {
        return on() ? SquidNightmareRules.aggroRange(NightmareState.eclipse(), squid.getY(), stage(), NightmareToggles.buffedSquids(), base) : base;
    }

    public static double tentacleLength(Squid squid) {
        return on() ? SquidNightmareRules.tentacleLength(eclipsed(squid), bonus()) : SquidRules.TENTACLE_RANGE;
    }

    public static double startRangeSq(Squid squid) {
        return on() ? SquidNightmareRules.tentacleStartRangeSq(eclipsed(squid), bonus()) : SquidRules.TENTACLE_RANGE * SquidRules.TENTACLE_RANGE;
    }

    public static boolean seesThroughWalls() {
        return on();
    }

    public static boolean attacksSwimmers() {
        return on();
    }

    public static boolean alwaysHostile() {
        return on() && SquidNightmareRules.alwaysHostile(stage());
    }

    /** A player who already carries a squid on the head is left alone by the others. */
    public static boolean skipHeadCrabbed(Entity target) {
        return on() && target.getPassengers().stream().anyMatch(e -> e instanceof Squid);
    }

    /** A player blocking with a sword or tool who faces the squid parries the tentacle: it takes damage and the tentacle goes back. */
    public static boolean parried(Squid squid, SquidState s, Entity hit) {
        if (!on() || !(hit instanceof Player p) || !io.github.neworangecatfish.btcf.item.ToolBlocking.isBlocking(p)) {
            return false;
        }
        Vec3 toSquid = new Vec3(squid.getX() - p.getX(), squid.getY() - (p.getY() + p.getEyeHeight()), squid.getZ() - p.getZ()).normalize();
        if (p.getLookAngle().dot(toSquid) <= SquidNightmareRules.PARRY_DOT) {
            return false;
        }
        net.minecraft.world.item.ItemStack held = p.getUseItem();
        p.stopUsingItem();
        if (!held.isEmpty()) {
            held.hurtAndBreak(SquidNightmareRules.parryDamage(squid.getRandom().nextInt(6), s.recentParries), p,
                    pl -> pl.broadcastBreakEvent(p.getUsedItemHand()));
        }
        s.recentParries++;
        return true;
    }

    /** Instead of flinging its prey the squid pulls it to itself. Returns false when Nightmare Mode is off. */
    public static boolean teleportInstead(Squid squid, Entity victim) {
        if (!on()) {
            return false;
        }
        if (victim.isPassenger()) {
            victim.stopRiding();
        }
        if (victim instanceof ServerPlayer sp && sp.connection != null) {
            sp.connection.teleport(squid.getX(), squid.getY(), squid.getZ(), sp.getYRot(), sp.getXRot());
        } else {
            victim.moveTo(squid.getX(), squid.getY(), squid.getZ(), victim.getYRot(), victim.getXRot());
        }
        float vol = victim instanceof Player ? 2.0F : 1.0F;
        squid.level().playSound(null, squid.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, vol,
                0.9F + squid.getRandom().nextFloat() * 0.1F);
        return true;
    }

    /** Per tick: forget parries, clear squids out of the boss arena, flying squids, the scary squid on a head. */
    public static void tick(Squid squid, SquidState s) {
        if (!on()) {
            return;
        }
        if (squid.tickCount % SquidNightmareRules.PARRY_FORGET_TICKS == 0) {
            s.recentParries = Math.max(s.recentParries - 1, 0);
        }
        if (squid.getY() <= 200 && BloodWither.isBossActive(squid.level())) {
            squid.discard();
            return;
        }
        if (SquidNightmareRules.flies(eclipsed(squid), bonus())) {
            squid.setNoGravity(true);
            Entity t = s.target;
            if (t != null && squid.getY() < t.getY() + t.getEyeHeight() + 1 && !t.isInWater() && !skipHeadCrabbed(t)) {
                Vec3 v = squid.getDeltaMovement();
                squid.setDeltaMovement(v.x, 0.2, v.z);
            }
        }
        if (squid.getVehicle() instanceof Player p) {
            s.onHeadTicks++;
            if (squid.getRandom().nextInt(60) == 0) {
                squid.level().playSound(null, squid.blockPosition(), SoundEvents.GHAST_SCREAM, SoundSource.HOSTILE, 0.3F,
                        0.9F + squid.getRandom().nextFloat() * 0.1F);
            }
            if (s.onHeadTicks > SquidNightmareRules.BLIND_AFTER && !BloodWither.isBossActive(squid.level())) {
                p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, SquidNightmareRules.BLIND_TICKS, 0));
            }
            int ticks = SquidNightmareRules.headEffectTicks(stage(), bonus());
            if (ticks > 0) {
                var effect = SquidNightmareRules.headEffectIsWither(stage()) ? MobEffects.WITHER : MobEffects.POISON;
                if (!p.hasEffect(effect)) {
                    p.addEffect(new MobEffectInstance(effect, ticks, 0));
                }
            }
        } else {
            s.onHeadTicks = 0;
        }
    }
}
