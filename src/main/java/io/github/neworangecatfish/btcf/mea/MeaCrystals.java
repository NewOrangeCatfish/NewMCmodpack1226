package io.github.neworangecatfish.btcf.mea;

import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.endfight.EmperorEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;

/**
 * M.E.A.'s End crystals (after M.E.A. 0.3.1 by Pot_Tx, MIT; new code). A hit crystal still explodes but stays, dried:
 * it cannot be hurt and heals no dragon, and the attacker is struck by lightning. A healthy crystal within 32 blocks
 * that is not healing a dragon or charging another one charges it, and after 640 ticks of that it works again.
 * Needs {@code mea.enabled} and {@code mea.dried-crystals}. Crystals riding a mob (Nightmare's) are left alone.
 */
public final class MeaCrystals {
    public static final double RANGE = 32;
    public static final int CHARGE_TICKS = 640;
    private static final float BLAST_POWER = 6.0F;
    private static Boolean forced;

    private MeaCrystals() {}

    public static boolean active() {
        return forced != null ? forced : MeaState.enabled() && BtcfConfig.meaDriedCrystals();
    }

    /** Test hook. */
    public static void force(Boolean on) {
        forced = on;
    }

    /** What a hit on a crystal returns, or null to leave it to the game. */
    public static Boolean onHurt(EndCrystal crystal, DamageSource source) {
        if (!(crystal.level() instanceof ServerLevel level) || !active() || crystal.isPassenger() || crystal.isRemoved()) {
            return null;
        }
        DriedCrystal dried = (DriedCrystal) crystal;
        if (dried.btcf$isDried()) {
            return false;
        }
        if (crystal.isInvulnerableTo(source) || source.getEntity() instanceof EnderDragon) {
            return null;
        }
        dried.btcf$setDried(true);
        dried.btcf$setCharge(0);
        dried.btcf$setCharger(null);
        crystal.setBeamTarget(null);
        // Like vanilla: a crystal broken by a blast does not blast again.
        if (!source.is(DamageTypeTags.IS_EXPLOSION)) {
            Entity attacker = source.getEntity();
            DamageSource blast = attacker != null ? crystal.damageSources().explosion(crystal, attacker) : null;
            level.explode(crystal, blast, null, crystal.getX(), crystal.getY(), crystal.getZ(), BLAST_POWER, false,
                    Level.ExplosionInteraction.BLOCK);
            // Nightmare's own crystal lightning (EmperorEvents) takes the place of this one when it is on.
            if (attacker instanceof LivingEntity && !EmperorEvents.on(crystal)) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.moveTo(attacker.position());
                    level.addFreshEntity(bolt);
                }
            }
        }
        return true;
    }

    /** One server tick of a dried crystal. */
    public static void tickDried(ServerLevel level, EndCrystal crystal) {
        DriedCrystal dried = (DriedCrystal) crystal;
        if (!active()) {
            revive(crystal);
            return;
        }
        BlockPos at = crystal.blockPosition();
        if (level.getBlockState(at).getBlock() instanceof BaseFireBlock) {
            level.removeBlock(at, false);
        }
        EndCrystal charger = dried.btcf$charger();
        if (charger != null && (charger.isRemoved() || DriedCrystal.isDried(charger))) {
            charger = null;
        }
        if (crystal.time % 10 == 0) {
            charger = pickCharger(level, crystal, charger);
            level.sendParticles(ParticleTypes.SMOKE, crystal.getX(), crystal.getY() + 1.0, crystal.getZ(), 8, 0.4, 0.4, 0.4, 0.01);
        }
        dried.btcf$setCharger(charger);
        // The beam is the game's own crystal beam, so the client needs nothing new.
        crystal.setBeamTarget(charger == null ? null : charger.blockPosition());
        if (charger != null) {
            dried.btcf$setCharge(dried.btcf$charge() + 1);
            if (dried.btcf$charge() >= CHARGE_TICKS) {
                revive(crystal);
            }
        }
    }

    private static void revive(EndCrystal crystal) {
        DriedCrystal dried = (DriedCrystal) crystal;
        dried.btcf$setDried(false);
        dried.btcf$setCharge(0);
        dried.btcf$setCharger(null);
        crystal.setBeamTarget(null);
    }

    private static EndCrystal pickCharger(ServerLevel level, EndCrystal dried, EndCrystal current) {
        EndCrystal best = null;
        double bestDistance = Double.MAX_VALUE;
        for (EndCrystal c : level.getEntitiesOfClass(EndCrystal.class, dried.getBoundingBox().inflate(RANGE))) {
            if (c == dried || !c.isAlive() || c.isPassenger() || DriedCrystal.isDried(c) || healsADragon(level, c)
                    || (c != current && charges(level, c))) {
                continue;
            }
            double d = c.distanceToSqr(dried);
            if (d < bestDistance) {
                bestDistance = d;
                best = c;
            }
        }
        return best;
    }

    private static boolean healsADragon(ServerLevel level, EndCrystal crystal) {
        for (EnderDragon dragon : level.getDragons()) {
            if (dragon.nearestCrystal == crystal) {
                return true;
            }
        }
        return false;
    }

    /** Whether this healthy crystal is already busy charging a dried one. */
    private static boolean charges(ServerLevel level, EndCrystal crystal) {
        return !level.getEntitiesOfClass(EndCrystal.class, crystal.getBoundingBox().inflate(RANGE + 1),
                o -> DriedCrystal.isDried(o) && ((DriedCrystal) o).btcf$charger() == crystal).isEmpty();
    }
}
