package io.github.neworangecatfish.btcf.underworld.mob;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Flower Skeleton (Nightmare Mode, elmi2305, MIT; new code): its arrows poison and burst into a cloud of pollen. */
public class FlowerSkeleton extends Skeleton implements FlowerMob {
    private static final float VELOCITY = 1.6F;
    private static final float SPREAD = 8.0F;

    public FlowerSkeleton(EntityType<? extends Skeleton> type, Level level) {
        super(type, level);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        SporeArrow arrow = new SporeArrow(level(), this);
        arrow.setPos(getX(), getEyeY() - 0.1, getZ());
        arrow.shoot(target.getX() - getX(), target.getEyeY() - 1.1 - arrow.getY(), target.getZ() - getZ(), VELOCITY, SPREAD);
        arrow.setCritArrow(random.nextFloat() < 0.3F);
        level().addFreshEntity(arrow);
        playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 1.0F / (random.nextFloat() * 0.4F + 0.8F));
    }

    @Override
    protected ResourceLocation getDefaultLootTable() {
        return EntityType.SKELETON.getDefaultLootTable();
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (recentlyHit && random.nextInt(Math.max(1, 3 - looting)) == 0) {
            spawnAtLocation(new ItemStack(UnderworldMobs.BLOOM_POLLEN.get()));
        }
    }
}
