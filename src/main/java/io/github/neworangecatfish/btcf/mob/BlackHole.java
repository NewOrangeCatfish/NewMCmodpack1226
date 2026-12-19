package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.core.nightmare.BlackHoleRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/**
 * Nightmare Mode black hole (idea and numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): left by a Void Creeper.
 * For 200 ticks it drags every living thing nearby towards its centre, spinning close ones, then explodes and deals 14 magic damage
 * to everything within 7 by 5 blocks. It cannot be hurt or pushed.
 */
public class BlackHole extends Entity {
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(BlackHole.class, EntityDataSerializers.FLOAT);
    private int life = BlackHoleRules.LIFE_TICKS;

    public BlackHole(EntityType<? extends BlackHole> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static BlackHole create(Level level, double x, double y, double z, double radius) {
        BlackHole hole = new BlackHole(BtcfMobs.BLACK_HOLE.get(), level);
        hole.setPos(x, y + 0.8, z);
        hole.setRadius((float) radius);
        return hole;
    }

    public double radius() {
        return entityData.get(RADIUS);
    }

    public void setRadius(float radius) {
        entityData.set(RADIUS, radius);
    }

    /** For tests: set the ticks left before the blast. */
    public void setLife(int ticks) {
        life = ticks;
    }

    public int lifeLeft() {
        return life;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(RADIUS, 1.0F);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (--life <= 0) {
            explode();
            discard();
            return;
        }
        if (level().isClientSide) {
            particles();
        } else {
            pull();
        }
    }

    private void particles() {
        double r = radius();
        for (int i = 0; i < 18; i++) {
            double ox = (random.nextDouble() - 0.5) * r * 3.0 + (random.nextBoolean() ? 2 : -2);
            double oy = (random.nextDouble() - 0.5) * r * 2.6 + (random.nextBoolean() ? 2 : -2);
            double oz = (random.nextDouble() - 0.5) * r * 3.0 + (random.nextBoolean() ? 2 : -2);
            level().addParticle(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, getX() + ox, getY() + oy, getZ() + oz, -ox * 0.1, -oy * 0.1, -oz * 0.1);
            if (random.nextInt(4) == 0) {
                level().addParticle(net.minecraft.core.particles.ParticleTypes.PORTAL, getX() + ox, getY() + oy, getZ() + oz, -ox * 0.3, -oy * 0.3, -oz * 0.3);
            }
        }
    }

    private void pull() {
        double r = radius();
        AABB box = getBoundingBox().inflate(r * 5.5, r * 5.35, r * 5.5);
        for (LivingEntity living : level().getEntitiesOfClass(LivingEntity.class, box)) {
            double dx = getX() - living.getX();
            double dy = getY() + 0.6 - living.getY();
            double dz = getZ() - living.getZ();
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist < 0.5) {
                continue;
            }
            boolean player = living instanceof Player;
            double pull = BlackHoleRules.pull(dist, r, player);
            dx /= dist;
            dy /= dist;
            dz /= dist;
            double mx = dx * pull;
            double my = dy * pull * 0.75 + pull * 0.15;
            double mz = dz * pull;
            double spin = BlackHoleRules.spin(dist, r);
            if (spin > 0.0) {
                mx += -dz * spin;
                mz += dx * spin;
                if (random.nextInt(5) == 0) {
                    double fling = (1.0 - dist / (r * 0.35)) * 0.85;
                    mx += (random.nextDouble() - 0.5) * fling;
                    my += random.nextDouble() * fling;
                    mz += (random.nextDouble() - 0.5) * fling;
                }
            }
            living.setOnGround(false);
            living.hasImpulse = true;
            living.setDeltaMovement(living.getDeltaMovement().add(mx, my, mz));
            living.hurtMarked = true;
        }
    }

    private void explode() {
        if (level().isClientSide) {
            return;
        }
        level().explode(this, getX(), getY(), getZ(), BlackHoleRules.EXPLOSION_POWER, Level.ExplosionInteraction.MOB);
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(7.0, 5.0, 7.0))) {
            e.hurt(damageSources().magic(), BlackHoleRules.EXPLOSION_DAMAGE);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        life = tag.getInt("Life");
        setRadius(tag.getFloat("Radius"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Life", life);
        tag.putFloat("Radius", (float) radius());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
