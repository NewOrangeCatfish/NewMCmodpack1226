package io.github.neworangecatfish.btcf.mite;

import io.github.neworangecatfish.btcf.core.mite.MiteRules;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A commander of the dead. It calls skeletons to its side, no more than eight in its life, and those near it are quicker,
 * stronger and heal.
 */
public class BoneLord extends MiteMonster {
    public static final String SUMMONED = "btcf_mite_summoned";
    public static final int SUMMON_COOLDOWN = 300;
    public static final double AURA_RANGE = 12.0D;

    private int summoned;

    public BoneLord(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 25;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 40.0D).add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D).add(Attributes.ARMOR, 6.0D).add(Attributes.KNOCKBACK_RESISTANCE, 0.6D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new SummonGoal(this));
    }

    public int summoned() {
        return summoned;
    }

    /** Calls up to two skeletons beside itself; returns how many came. */
    public int summon(ServerLevel level) {
        int came = 0;
        for (int tries = 0; tries < 10 && came < 2 && summoned < MiteRules.BONE_LORD_SUMMONS; tries++) {
            BlockPos pos = blockPosition().offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
            if (!level.getBlockState(pos.below()).isSolid()
                    || !level.noCollision(EntityType.SKELETON.getAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) {
                continue;
            }
            Skeleton skeleton = EntityType.SKELETON.create(level);
            if (skeleton == null) {
                break;
            }
            skeleton.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, getYRot(), 0.0F);
            skeleton.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.MOB_SUMMONED, null, null);
            skeleton.getPersistentData().putBoolean(SUMMONED, true);
            skeleton.setTarget(getTarget());
            level.addFreshEntity(skeleton);
            summoned++;
            came++;
        }
        if (came > 0) {
            playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 1.0F, 0.6F);
        }
        return came;
    }

    /** Frenzies and mends the skeletons around it. */
    public void rally() {
        for (AbstractSkeleton skeleton : level().getEntitiesOfClass(AbstractSkeleton.class, getBoundingBox().inflate(AURA_RANGE))) {
            skeleton.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0), this);
            skeleton.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0), this);
            skeleton.heal(1.0F);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && isAlive() && !isNoAi() && tickCount % 40 == 0) {
            rally();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Summoned", summoned);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        summoned = tag.getInt("Summoned");
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        SpawnGroupData data, CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        setDropChance(EquipmentSlot.HEAD, 0.0F);
        return result;
    }

    @Override
    public MobType getMobType() {
        return MobType.UNDEAD;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WITHER_SKELETON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WITHER_SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_SKELETON_DEATH;
    }

    static final class SummonGoal extends Goal {
        private final BoneLord lord;
        private int cooldown = 20;

        SummonGoal(BoneLord lord) {
            this.lord = lord;
            setFlags(EnumSet.noneOf(Flag.class));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            LivingEntity target = lord.getTarget();
            return target != null && target.isAlive() && lord.summoned < MiteRules.BONE_LORD_SUMMONS;
        }

        @Override
        public void start() {
            if (lord.level() instanceof ServerLevel level) {
                lord.summon(level);
            }
            cooldown = reducedTickDelay(SUMMON_COOLDOWN);
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }
    }
}
