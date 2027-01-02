package io.github.neworangecatfish.btcf.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

/**
 * The jungle spider: a small spider (10 health, 0.7 x 0.5) that spawns on leaves in jungles. Its bite poisons for 1, 3 or 7
 * seconds on easy, normal, hard and adds hunger for 30 seconds. No spider eyes, no jockeys, immune to fall damage.
 */
public class JungleSpider extends Spider {
    public JungleSpider(EntityType<? extends Spider> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Spider.createAttributes().add(Attributes.MAX_HEALTH, 10.0D);
    }

    /** Leaves only, above sea level minus 5, any light level. */
    public static boolean checkSpawnRules(EntityType<? extends JungleSpider> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        // The placement type is NO_RESTRICTIONS (ON_GROUND rejects leaves), so the free cells are checked here.
        return pos.getY() > level.getSeaLevel() - 5 && level.getBlockState(pos.below()).is(BlockTags.LEAVES)
                && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.getFluidState(pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!super.doHurtTarget(target)) {
            return false;
        }
        if (target instanceof LivingEntity living) {
            int poisonSeconds = switch (level().getDifficulty()) {
                case PEACEFUL, EASY -> 1;
                case NORMAL -> 3;
                case HARD -> 7;
            };
            living.addEffect(new MobEffectInstance(MobEffects.POISON, poisonSeconds * 20, 0), this);
            living.addEffect(new MobEffectInstance(MobEffects.HUNGER, Math.round(30 * 20 * MobRules.jungleSpiderFoodPoisoningMultiplier()), 0), this);
            nightmareBite(living);
        }
        return true;
    }

    /**
     * Nightmare Mode (1.1.6 by elmi2305, MIT; new code): a bitten player is blinded for 3 seconds, and from hardmode on also
     * slowed and poisoned for 5.
     */
    private void nightmareBite(LivingEntity target) {
        if (!(target instanceof net.minecraft.world.entity.player.Player)
                || !io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled()) {
            return;
        }
        if (io.github.neworangecatfish.btcf.nightmare.NightmareState.stage().progress() >= 1) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1), this);
            target.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1), this);
        }
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0), this);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        new java.util.ArrayList<>(getPassengers()).forEach(Entity::discard); // no jockeys
        return result;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }
}
