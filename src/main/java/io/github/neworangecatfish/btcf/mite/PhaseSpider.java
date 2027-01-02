package io.github.neworangecatfish.btcf.mite;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** A spider that steps out of the world and back in: next to its prey, or away from a blow. */
public class PhaseSpider extends Spider implements MiteMob {
    public PhaseSpider(EntityType<? extends Spider> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Spider.createAttributes().add(Attributes.MAX_HEALTH, 16.0D).add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new PhaseGoal(this));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && isAlive() && source.getEntity() instanceof LivingEntity && random.nextInt(3) == 0) {
            phaseNear(blockPosition(), 4, 7);
        }
        return hurt;
    }

    /** Moves to a spot {@code min} to {@code max} blocks from {@code center} with a floor and room; returns whether it did. */
    public boolean phaseNear(BlockPos center, int min, int max) {
        for (int tries = 0; tries < 16; tries++) {
            int dx = (random.nextBoolean() ? 1 : -1) * (min + random.nextInt(max - min + 1));
            int dz = random.nextInt(max * 2 + 1) - max;
            if (random.nextBoolean()) {
                int swap = dx;
                dx = dz;
                dz = swap;
            }
            for (int dy = 2; dy >= -2; dy--) {
                BlockPos pos = center.offset(dx, dy, dz);
                if (!level().hasChunkAt(pos) || !level().getBlockState(pos.below()).isSolid()
                        || !level().getFluidState(pos).isEmpty()) {
                    continue;
                }
                if (level().noCollision(this, getType().getDimensions().makeBoundingBox(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) {
                    puff();
                    teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                    getNavigation().stop();
                    puff();
                    playSound(SoundEvents.ENDERMAN_TELEPORT, 0.7F, 1.4F);
                    return true;
                }
            }
        }
        return false;
    }

    private void puff() {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 0.5, getZ(), 24, 0.5, 0.3, 0.5, 0.1);
        }
    }

    /** No skeleton riders: they would be left behind when it phases. */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        SpawnGroupData data, CompoundTag tag) {
        return data;
    }

    static final class PhaseGoal extends Goal {
        private final PhaseSpider spider;
        private int cooldown = 40;

        PhaseGoal(PhaseSpider spider) {
            this.spider = spider;
            setFlags(EnumSet.noneOf(Flag.class));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            LivingEntity target = spider.getTarget();
            if (target == null || !target.isAlive()) {
                return false;
            }
            double distance = spider.distanceToSqr(target);
            return distance > 16.0D && distance < 256.0D;
        }

        @Override
        public void start() {
            LivingEntity target = spider.getTarget();
            if (target != null) {
                spider.phaseNear(target.blockPosition(), 2, 3);
            }
            cooldown = reducedTickDelay(60 + spider.getRandom().nextInt(60));
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }
    }
}
