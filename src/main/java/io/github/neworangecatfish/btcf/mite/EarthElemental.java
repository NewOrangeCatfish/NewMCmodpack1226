package io.github.neworangecatfish.btcf.mite;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.mite.EarthKind;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Rock that walks. Only a tool that can mine its stone hurts it (a pickaxe; for clay a shovel or axe), besides explosions and
 * iron golems. It breaks through stone and wooden doors to reach its target.
 */
public class EarthElemental extends MiteMonster {
    public static final TagKey<Block> DIGS = TagKey.create(Registries.BLOCK, new ResourceLocation(BtcfInfo.MOD_ID, "earth_elemental_digs"));
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(EarthElemental.class, EntityDataSerializers.INT);

    public EarthElemental(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 12;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30.0D).add(Attributes.MOVEMENT_SPEED, 0.2D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D).add(Attributes.ARMOR, 6.0D).add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new DigGoal(this));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(KIND, 0);
    }

    public EarthKind kind() {
        return EarthKind.byId(entityData.get(KIND));
    }

    public void setKind(EarthKind kind) {
        entityData.set(KIND, kind.ordinal());
    }

    /** The vanilla block this one is made of. */
    public BlockState stoneState() {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(kind().block()));
        return block.defaultBlockState();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", kind().block());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(EarthKind.of(tag.getString("Kind")));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        SpawnGroupData data, CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        ResourceLocation ground = ForgeRegistries.BLOCKS.getKey(level.getBlockState(blockPosition().below()).getBlock());
        setKind(EarthKind.of(ground == null ? "" : ground.getPath()));
        return result;
    }

    /** Whether {@code tool} can mine this elemental's stone, and so hurt it. */
    public boolean minedBy(ItemStack tool) {
        BlockState stone = stoneState();
        if (kind() == EarthKind.CLAY) {
            return tool.getDestroySpeed(stone) > 1.0F || tool.canPerformAction(net.minecraftforge.common.ToolActions.AXE_DIG);
        }
        return tool.isCorrectToolForDrops(stone);
    }

    public boolean takes(DamageSource source) {
        if (source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypeTags.IS_EXPLOSION)) {
            return true;
        }
        Entity direct = source.getDirectEntity();
        if (direct instanceof IronGolem) {
            return true;
        }
        return direct instanceof LivingEntity attacker && minedBy(attacker.getMainHandItem());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!takes(source)) {
            if (!level().isClientSide && source.getEntity() instanceof Player player) {
                player.displayClientMessage(Component.translatable("message.btcf.mite_rock", getDisplayName()), true);
                playSound(SoundEvents.STONE_HIT, 1.0F, 0.6F);
            }
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.STONE_STEP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.STONE_BREAK;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    /**
     * Breaks the two blocks between it and its target when they are rock or a wooden door. Nothing drops from rock, so it is
     * no free quarry; a door drops as itself. Obsidian stands, whatever the elemental is made of.
     */
    public boolean digToward(Entity target) {
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        Direction way = Direction.getNearest(dx, 0, dz);
        BlockPos feet = blockPosition().relative(way);
        boolean dug = false;
        for (BlockPos pos : new BlockPos[] {feet.above(), feet}) {
            BlockState state = level().getBlockState(pos);
            if (state.is(DIGS) && !state.is(Blocks.OBSIDIAN)) {
                dug |= level().destroyBlock(pos, state.is(BlockTags.DOORS), this);
            }
        }
        return dug;
    }

    static final class DigGoal extends Goal {
        private final EarthElemental elemental;
        private int wait;

        DigGoal(EarthElemental elemental) {
            this.elemental = elemental;
            setFlags(EnumSet.noneOf(Flag.class));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = elemental.getTarget();
            if (target == null || !ForgeEventFactory.getMobGriefingEvent(elemental.level(), elemental)) {
                wait = 0;
                return false;
            }
            if (!elemental.horizontalCollision && !elemental.getNavigation().isDone()) {
                wait = 0;
                return false;
            }
            if (elemental.distanceToSqr(target) < 4.0D) {
                return false;
            }
            return ++wait >= reducedTickDelay(30);
        }

        @Override
        public void start() {
            wait = 0;
            LivingEntity target = elemental.getTarget();
            if (target != null) {
                elemental.digToward(target);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }
    }
}
