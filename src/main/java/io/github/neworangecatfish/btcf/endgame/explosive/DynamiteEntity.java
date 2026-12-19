package io.github.neworangecatfish.btcf.endgame.explosive;

import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/**
 * Thrown dynamite (BTW DynamiteEntity). A lit stick burns 100 ticks and then makes an explosion of power 1.5 that breaks blocks.
 * Lava or fire lights it, a stick that comes to rest unlit turns back into an item, and a blast in water can throw up fish.
 */
public class DynamiteEntity extends Entity implements ItemSupplier {
    public static final int FUSE_TICKS = 100;
    public static final float POWER = 1.5F;
    public static final int REDNECK_FISH_CHANCE = 25;

    /** Fuse as the client sees it (smoke trail); the server counts it down and sends it every tick. */
    private static final EntityDataAccessor<Integer> DATA_FUSE = SynchedEntityData.defineId(DynamiteEntity.class, EntityDataSerializers.INT);

    /** Ticks left on the fuse, -1 while unlit. */
    private int fuse = -1;

    public DynamiteEntity(EntityType<? extends DynamiteEntity> type, Level level) {
        super(type, level);
    }

    public DynamiteEntity(Level level, double x, double y, double z) {
        this(EndgameRegistry.DYNAMITE.get(), level);
        setPos(x, y, z);
    }

    /** Thrown by a living thrower: starts at the eyes, speed 0.75 plus the thrower's own motion, as in BTW. */
    public static DynamiteEntity thrownBy(Level level, LivingEntity thrower, boolean lit) {
        DynamiteEntity d = new DynamiteEntity(level, thrower.getX(), thrower.getEyeY() - 0.1, thrower.getZ());
        d.shootFromHeading(thrower.getLookAngle(), 0.75F, 1.0F, level.getRandom());
        if (lit) d.fuse = FUSE_TICKS;
        return d;
    }

    /** BTW setVelocity: normalise, add gaussian noise of 0.0075 times the random factor, then scale by the speed. */
    public void shootFromHeading(Vec3 dir, float speed, float randomFactor, net.minecraft.util.RandomSource rand) {
        Vec3 n = dir.normalize();
        double k = 0.0075 * randomFactor;
        setDeltaMovement(new Vec3(n.x + rand.nextGaussian() * k, n.y + rand.nextGaussian() * k, n.z + rand.nextGaussian() * k).scale(speed));
    }

    public int fuse() {
        return fuse;
    }

    /** The fuse value the client receives. */
    public int syncedFuse() {
        return entityData.get(DATA_FUSE);
    }

    public void light() {
        fuse = FUSE_TICKS;
    }

    public boolean isLit() {
        return fuse > 0;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DATA_FUSE, -1);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Fuse", fuse);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        fuse = tag.contains("Fuse") ? tag.getInt("Fuse") : -1;
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(EndgameRegistry.dynamite());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            fuse = entityData.get(DATA_FUSE);
            if (fuse > 0) smoke();
            physics();
            return;
        }
        BlockPos here = blockPosition();
        var state = level().getBlockState(here);
        if (state.getFluidState().is(FluidTags.LAVA)) fuse = Math.min(fuse < 0 ? 1 : fuse, 1);
        if (fuse > 0) {
            fuse--;
            if (fuse == 0) {
                discard();
                explode();
                return;
            }
        } else if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)) {
            fuse = FUSE_TICKS;
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.TNT_PRIMED, SoundSource.NEUTRAL, 1.0F, 1.0F);
        } else if (onGround() && getDeltaMovement().horizontalDistanceSqr() < 0.0001) {
            // (y never settles below ~0.013: bounce and gravity have a fixed point, so only the horizontal speed counts)
            level().addFreshEntity(new ItemEntity(level(), getX(), getY(), getZ(), new ItemStack(EndgameRegistry.dynamite())));
            discard();
            return;
        }
        entityData.set(DATA_FUSE, fuse);
        physics();
    }

    private void smoke() {
        Vec3 m = getDeltaMovement();
        level().addParticle(ParticleTypes.SMOKE, getX() - m.x * 0.25, getY() + 0.5 - m.y * 0.25, getZ() - m.z * 0.25, m.x * 0.1, m.y * 0.1, m.z * 0.1);
    }

    private void physics() {
        Vec3 v = getDeltaMovement().add(0, -0.04, 0);
        move(net.minecraft.world.entity.MoverType.SELF, v);
        v = v.scale(0.98);
        if (onGround()) v = new Vec3(v.x * 0.7, v.y * -0.5, v.z * 0.7);
        setDeltaMovement(v);
    }

    private void explode() {
        ServerLevelHelper.explode(level(), this);
    }

    /** Server side: the blast, then the fishing trick if it went off in a pool. */
    static final class ServerLevelHelper {
        static void explode(Level level, DynamiteEntity d) {
            level.explode(null, d.getX(), d.getY(), d.getZ(), POWER, Level.ExplosionInteraction.TNT);
            BlockPos at = BlockPos.containing(d.getX(), d.getY(), d.getZ());
            if (level.getFluidState(at).is(FluidTags.WATER)) redneckFishing(level, at);
        }

        static void redneckFishing(Level level, BlockPos c) {
            for (int dx = -2; dx <= 2; dx++) for (int dy = 0; dy <= 4; dy++) for (int dz = -2; dz <= 2; dz++) {
                BlockPos p = c.offset(dx, dy, dz);
                if (waterAround(level, p) && level.getRandom().nextInt(REDNECK_FISH_CHANCE) == 0) {
                    ItemEntity fish = new ItemEntity(level, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, redneckFish(level));
                    io.github.neworangecatfish.btcf.item.SpecialItemEntities.markFloating(fish);
                    level.addFreshEntity(fish);
                    // BTW fires RedneckFishingEvent for players within 16 blocks of the blast, once per fish
                    if (level instanceof net.minecraft.server.level.ServerLevel sl) {
                        io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi.fireNear(sl, c, 16.0, "redneck_fishing", java.util.Map.of());
                    }
                }
            }
        }

        /** BTW spawnRedneckFish: raw fish, but in modes with ShouldRedneckFishingBurnFish 3 of 4 are burned meat. */
        static ItemStack redneckFish(Level level) {
            boolean burn = level.getServer() != null
                    && io.github.neworangecatfish.btcf.difficulty.DifficultyData.current(level.getServer()).getBool("ShouldRedneckFishingBurnFish");
            if (burn && level.getRandom().nextFloat() < 0.75F) {
                return new ItemStack(io.github.neworangecatfish.btcf.registry.BtcfItems.get("burned_meat"));
            }
            return new ItemStack(Items.COD);
        }

        /** BTW isValidBlockForRedneckFishing: the 3 by 2 by 3 box below and around is all water. */
        static boolean waterAround(Level level, BlockPos p) {
            for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 0; dy++) for (int dz = -1; dz <= 1; dz++) {
                if (!level.getFluidState(p.offset(dx, dy, dz)).is(FluidTags.WATER)) return false;
            }
            return true;
        }
    }

    /** The fishing trick of a blast centred in water (also called by the tests). */
    public static void redneckFishing(Level level, BlockPos centre) {
        ServerLevelHelper.redneckFishing(level, centre);
    }

    public static Item item() {
        return EndgameRegistry.dynamite();
    }
}
