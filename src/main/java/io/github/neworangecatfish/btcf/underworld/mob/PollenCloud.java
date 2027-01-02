package io.github.neworangecatfish.btcf.underworld.mob;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

/** A cloud of pollen that hangs for ten seconds and poisons what stands in it (Nightmare Mode, elmi2305, MIT; new code). */
public class PollenCloud extends Entity {
    private static final int LIFE = 200;
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(PollenCloud.class, EntityDataSerializers.FLOAT);
    private static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0.25F, 0.85F, 0.15F), 1.0F);

    private int life = LIFE;

    public PollenCloud(EntityType<? extends PollenCloud> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static PollenCloud at(Level level, double x, double y, double z, float radius) {
        PollenCloud cloud = new PollenCloud(UnderworldMobs.POLLEN_CLOUD.get(), level);
        cloud.setPos(x, y, z);
        cloud.entityData.set(RADIUS, radius);
        return cloud;
    }

    public float radius() {
        return entityData.get(RADIUS);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            particles();
            return;
        }
        if (--life <= 0) {
            discard();
            return;
        }
        float r = radius();
        for (LivingEntity living : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r, r * 0.7F, r))) {
            // a flower creeper is not caught by the cloud it stands in
            if (living instanceof io.github.neworangecatfish.btcf.mob.NightmareCreeper && living.distanceToSqr(this) < 1.0) {
                continue;
            }
            if (!living.hasEffect(MobEffects.POISON)) {
                living.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1), this);
            }
        }
    }

    private void particles() {
        double r = radius();
        for (int i = 0; i < (int) (4.6 * r); i++) {
            double theta = 2.0 * Math.PI * random.nextDouble();
            double phi = Math.acos(2.0 * random.nextDouble() - 1.0);
            double d = r * Math.cbrt(random.nextDouble());
            double x = getX() + d * Math.sin(phi) * Math.cos(theta);
            double y = getY() + d * Math.sin(phi) * Math.sin(theta);
            double z = getZ() + d * Math.cos(phi);
            level().addParticle(ParticleTypes.HAPPY_VILLAGER, x, y, z, 0.0, 0.08, 0.0);
            if (random.nextInt(3) == 0) {
                level().addParticle(GREEN, x, y, z, 0.0, 0.0, 0.0);
            }
            if (random.nextInt(4) == 0) {
                level().addParticle(ParticleTypes.LARGE_SMOKE, x, y - 0.3, z, 0.0, 0.02, 0.0);
            }
        }
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(RADIUS, 5.0F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        life = tag.contains("Life") ? tag.getInt("Life") : LIFE;
        if (tag.contains("Radius")) {
            entityData.set(RADIUS, tag.getFloat("Radius"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Life", life);
        tag.putFloat("Radius", radius());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
