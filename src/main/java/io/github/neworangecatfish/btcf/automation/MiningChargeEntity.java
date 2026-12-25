package io.github.neworangecatfish.btcf.automation;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/**
 * A lit mining charge (BTW CE MiningChargeEntity and MiningChargeExplosion, read). It burns 80 ticks (a block hit by an
 * explosion starts it at 1), stays glued to the block it is anchored to, falls when that block goes, and then breaks the
 * blocks given by {@link BlastShape} and hurts everything within 6 blocks.
 */
public class MiningChargeEntity extends Entity {
    public static final int DEFAULT_FUSE = 80;
    public static final float RADIUS = 6.0F;
    private static final EntityDataAccessor<Integer> DATA_FACING = SynchedEntityData.defineId(MiningChargeEntity.class, EntityDataSerializers.INT);

    /**
     * Fuse and attached flag as the client sees them (flashing, falling). The server sends changes every 10 ticks, so the client takes
     * the fuse when it arrives and counts down on its own in between; reading it every tick froze the value and the charge never flashed.
     */
    private static final EntityDataAccessor<Integer> DATA_FUSE = SynchedEntityData.defineId(MiningChargeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_ATTACHED = SynchedEntityData.defineId(MiningChargeEntity.class, EntityDataSerializers.BOOLEAN);

    public int fuse = DEFAULT_FUSE;
    public boolean attached = true;

    public MiningChargeEntity(EntityType<? extends MiningChargeEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
        this.noPhysics = false;
    }

    public MiningChargeEntity(Level level, BlockPos pos, Direction facing, int fuse) {
        this(AutomationRegistry.MINING_CHARGE.get(), level);
        this.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        this.xo = getX();
        this.yo = getY();
        this.zo = getZ();
        setFacing(facing);
        this.fuse = fuse;
    }

    public Direction facing() {
        return Direction.from3DDataValue(entityData.get(DATA_FACING));
    }

    public void setFacing(Direction d) {
        entityData.set(DATA_FACING, d.get3DDataValue());
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DATA_FACING, Direction.DOWN.get3DDataValue());
        entityData.define(DATA_FUSE, DEFAULT_FUSE);
        entityData.define(DATA_ATTACHED, true);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_FUSE.equals(key) && level().isClientSide) fuse = entityData.get(DATA_FUSE);
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION) && fuse > 1) fuse = 1;
        return false;
    }

    /** BTW keeps the charge on the block it was placed on; a solid block (or, when it points down, a solid top) must be there. */
    private boolean stillAttached() {
        BlockPos at = blockPosition().relative(facing());
        BlockState s = level().getBlockState(at);
        return s.isFaceSturdy(level(), at, facing().getOpposite()) || s.isCollisionShapeFullBlock(level(), at);
    }

    @Override
    public void tick() {
        xo = getX();
        yo = getY();
        zo = getZ();
        if (level().isClientSide) {
            attached = entityData.get(DATA_ATTACHED);
        } else {
            if (attached) attached = stillAttached();
            if (!attached && getY() < level().getMinBuildHeight() - 64) {
                discard();   // fell out of the world (this tick does not call Entity.tick)
                return;
            }
            entityData.set(DATA_FUSE, fuse);
            entityData.set(DATA_ATTACHED, attached);
        }
        if (!attached) {
            if (facing() == Direction.UP) setFacing(Direction.DOWN);
            setDeltaMovement(getDeltaMovement().add(0, -0.04, 0));
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.98));
            if (onGround()) setDeltaMovement(getDeltaMovement().multiply(0.7, -0.5, 0.7));
        }
        if (fuse-- <= 0) {
            if (!level().isClientSide) {
                discard();
                explode((ServerLevel) level(), position(), facing());
            } else {
                fuse = 0;
            }
        } else if (level().isClientSide) {
            level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.5, getZ(), 0, 0, 0);
        }
    }

    // ---------------------------------------------------------------- the explosion
    /** Blocks that the explosion at this point would break, for tests and for {@link #explode}. */
    public static List<BlockPos> blocksFor(Level level, Vec3 at, Direction facing) {
        BlockPos source = BlockPos.containing(at);
        return BlastShape.blocks(source, facing, p -> {
            BlockState s = level.getBlockState(p);
            return s.isAir() ? -1.0 : s.getBlock().getExplosionResistance();
        });
    }

    /** Blocks that give a gravel when a mining charge destroys them (tag `btcf:mining_charge_gravel`). */
    public static final net.minecraft.tags.TagKey<Block> GRAVEL_INSTEAD = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.BLOCK, new net.minecraft.resources.ResourceLocation("btcf", "mining_charge_gravel"));

    public static void explode(ServerLevel level, Vec3 at, Direction facing) {
        damageEntities(level, at);
        for (BlockPos p : blocksFor(level, at, facing)) {
            // drops come from the block's loot table, as if it were broken, except cobblestone, which BTW turns into gravel
            // (dropItemsOnDestroyedByMiningCharge of CobblestoneBlock, LooseCobblestoneBlock and white cobble)
            if (level.getBlockState(p).is(GRAVEL_INSTEAD)) {
                level.destroyBlock(p, false);
                Block.popResource(level, p, new ItemStack(Items.GRAVEL));
            } else {
                level.destroyBlock(p, true);
            }
        }
        level.playSound(null, BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 4.0F, 0.9F);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 3, 0.8, 0.8, 0.8, 0.0);
    }

    private static boolean isSpared(Item item) {
        return item == Items.COAL || item == Items.REDSTONE || item == Items.FLINT || item == Items.RAW_GOLD || item == Items.RAW_IRON
                || item == Items.LAPIS_LAZULI || item == Items.INK_SAC || item == Items.BONE_MEAL || item == Items.COCOA_BEANS;
    }

    private static void damageEntities(ServerLevel level, Vec3 at) {
        AABB box = new AABB(at.x - RADIUS - 1, at.y - RADIUS - 1, at.z - RADIUS - 1, at.x + RADIUS + 1, at.y + RADIUS + 1, at.z + RADIUS + 1);
        DamageSource src = level.damageSources().explosion(null);
        for (Entity e : level.getEntities((Entity) null, box)) {
            double dist = Math.sqrt(e.distanceToSqr(at)) / RADIUS;
            if (dist > 1.0) continue;
            Vec3 dir = e.position().subtract(at);
            double len = dir.length();
            if (len > 0) dir = dir.scale(1.0 / len);
            double d13 = (1.0 - dist) * Explosion.getSeenPercent(at, e);
            int damage = (int) ((d13 * d13 + d13) / 2.0 * 8.0 * RADIUS + 1.0);
            if (e instanceof ItemEntity ie) {
                // BTW: coal, redstone, dyes, flint and raw metals are not hurt (they are still thrown); other items take at most 3
                if (!isSpared(ie.getItem().getItem())) e.hurt(src, Math.min(damage, 3));
            } else {
                e.hurt(src, damage);
            }
            if (!(e instanceof MiningChargeEntity)) e.setDeltaMovement(e.getDeltaMovement().add(dir.scale(d13)));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putShort("Fuse", (short) fuse);
        tag.putByte("Facing", (byte) facing().get3DDataValue());
        tag.putBoolean("Attached", attached);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        fuse = tag.getShort("Fuse");
        setFacing(Direction.from3DDataValue(tag.getByte("Facing")));
        attached = tag.getBoolean("Attached");
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
