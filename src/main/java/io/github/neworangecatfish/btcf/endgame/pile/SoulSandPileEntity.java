package io.github.neworangecatfish.btcf.endgame.pile;

import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/**
 * The flying soul sand a pile releases (BTW SoulSandEntity): drifts toward a target at 0.97 of the heading speed, rises or sinks toward
 * the target height, and vanishes after 80 ticks leaving a trail of particles. It only shows the way; it does nothing else.
 */
public class SoulSandPileEntity extends Entity {
    public static final int LIFETIME = 80;
    private double targetX, targetY, targetZ;
    private int age;

    public SoulSandPileEntity(EntityType<? extends SoulSandPileEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public SoulSandPileEntity(Level level, double x, double y, double z) {
        this(EndgameRegistry.PILE.get(), level);
        setPos(x, y, z);
    }

    /** BTW moveTowards: aim at the point, or 6 blocks along the way when it is farther than 3 blocks. */
    public void moveTowards(double x, double z) {
        double dx = x - getX(), dz = z - getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist > 3.0) {
            targetX = getX() + dx / dist * 6.0;
            targetZ = getZ() + dz / dist * 6.0;
        } else {
            targetX = x;
            targetZ = z;
        }
        targetY = getY() + 0.1;
        age = 0;
    }

    public double targetX() {
        return targetX;
    }

    public double targetZ() {
        return targetZ;
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {
        t.putDouble("TargetX", targetX);
        t.putDouble("TargetY", targetY);
        t.putDouble("TargetZ", targetZ);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {
        targetX = t.getDouble("TargetX");
        targetY = t.getDouble("TargetY");
        targetZ = t.getDouble("TargetZ");
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = getDeltaMovement();
        setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.SOUL, getX(), getY(), getZ(), 0, 0.02, 0);
            return;
        }
        double dx = targetX - getX(), dz = targetZ - getZ();
        float dist = (float) Math.sqrt(dx * dx + dz * dz);
        float speed = (float) Math.sqrt(v.x * v.x + v.z * v.z);
        double sp = speed + (dist - speed) * 6.0E-4;
        float angle = (float) Math.atan2(dz, dx);
        double vy = v.y;
        if (dist < 1.0F) {
            sp *= 0.8;
            vy *= 0.8;
        }
        vy = getY() < targetY ? vy + (1.0 - vy) * 0.015F : vy + (-1.0 - vy) * 0.015F;
        setDeltaMovement(Math.cos(angle) * sp * 0.97, vy, Math.sin(angle) * sp * 0.97);
        if (++age > LIFETIME) discard();
    }
}
