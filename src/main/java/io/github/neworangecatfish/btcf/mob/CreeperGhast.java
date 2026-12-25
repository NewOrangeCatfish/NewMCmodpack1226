package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;

/**
 * Nightmare Mode Creeper Ghast (idea from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): a ghast with a creeper face that
 * only spawns during an eclipse, in the overworld as well as the Nether. It scales with the stage as any ghast, but instead of
 * shooting it screams, flies into the player and blows up. One that was not spawned in an eclipse vanishes on seeing a player.
 */
public class CreeperGhast extends Ghast {
    public CreeperGhast(EntityType<? extends Ghast> type, Level level) {
        super(type, level);
    }

    public static final float BLAST_POWER = 6.0F;
    private static final String SCREAMED = "btcf_nm_screamed";

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (target != null && NightmareState.enabled() && distanceToSqr(target) < 4096.0D && hasLineOfSight(target)) {
            dive(target);
        }
    }

    /** One tick of the attack. */
    public void dive(LivingEntity target) {
        if (!NightmareMobs.isEclipsed(this)) {
            if (!isPersistenceRequired()) {
                discard();
            }
            return;
        }
        addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 0));
        if (!getPersistentData().getBoolean(SCREAMED)) {
            getPersistentData().putBoolean(SCREAMED, true);
            level().playSound(null, target.blockPosition(), SoundEvents.GHAST_SCREAM, SoundSource.HOSTILE, 1.0F, 0.8F);
        }
        if (distanceToSqr(target) > 4.0D) {
            if (invulnerableTime <= 8) {
                // A tenth of the whole way each tick (inferred reading of the source's vector math).
                setDeltaMovement(target.position().subtract(position()).scale(0.1D));
            }
        } else {
            level().explode(this, getX(), getY(), getZ(), BLAST_POWER, Level.ExplosionInteraction.MOB);
            discard();
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Ghast.createAttributes();
    }

    public static boolean checkSpawnRules(EntityType<CreeperGhast> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (!NightmareState.enabled() || !NightmareState.eclipse()) {
            return false;
        }
        return level.getDifficulty() != Difficulty.PEACEFUL && random.nextInt(20) == 0 && Mob.checkMobSpawnRules(type, level, reason, pos, random);
    }
}
