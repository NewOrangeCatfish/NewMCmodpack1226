package io.github.neworangecatfish.btcf.underworld.mob;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** The Flower Skeleton's arrow: it poisons what it hits and bursts into pollen (Nightmare Mode, elmi2305, MIT; new code). */
public class SporeArrow extends AbstractArrow {
    public SporeArrow(EntityType<? extends SporeArrow> type, Level level) {
        super(type, level);
    }

    public SporeArrow(Level level, LivingEntity shooter) {
        super(UnderworldMobs.SPORE_ARROW.get(), shooter, level);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && !inGround) {
            Vec3 motion = getDeltaMovement();
            for (int i = 0; i < 4; i++) {
                level().addParticle(ParticleTypes.HAPPY_VILLAGER, getX() + motion.x * i * 0.25, getY() + motion.y * i * 0.25 + 0.1,
                        getZ() + motion.z * i * 0.25, 0.0, 0.05, 0.0);
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (level().isClientSide) {
            return;
        }
        Entity target = hit.getEntity();
        float damage = (float) (getDeltaMovement().length() * 2.0) * (isCritArrow() ? 1.5F : 1.0F);
        Entity owner = getOwner();
        if (target.hurt(damageSources().arrow(this, owner == null ? this : owner), damage) && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 1), owner);
        }
        burst(hit.getLocation());
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        if (!level().isClientSide) {
            burst(hit.getLocation());
        }
    }

    private void burst(Vec3 at) {
        level().addFreshEntity(PollenCloud.at(level(), at.x, at.y + 0.6, at.z, 3.0F + random.nextFloat()));
        playSound(SoundEvents.ARROW_HIT, 1.0F, 1.2F / (random.nextFloat() * 0.2F + 0.9F));
        discard();
    }

    @Override
    protected ItemStack getPickupItem() {
        return ItemStack.EMPTY;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
