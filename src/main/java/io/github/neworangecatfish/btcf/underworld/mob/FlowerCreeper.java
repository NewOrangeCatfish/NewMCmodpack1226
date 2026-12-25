package io.github.neworangecatfish.btcf.underworld.mob;

import io.github.neworangecatfish.btcf.mob.NightmareCreeper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Flower Creeper (Nightmare Mode, elmi2305, MIT; new code): a slow fuse, a small blast, and a cloud of pollen wherever it
 * dies. It digs under the ground to come up three blocks from its target.
 */
public class FlowerCreeper extends NightmareCreeper implements FlowerMob {
    private static final float RADIUS = 2.0F;

    public FlowerCreeper(EntityType<? extends Creeper> type, Level level) {
        super(type, level, 60);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Creeper.createAttributes();
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new BurrowGoal(this, 5, 3.0));
    }

    @Override
    public int chargeMode() {
        return -1;
    }

    @Override
    public void variantExplode() {
        if (level().isClientSide) {
            return;
        }
        level().explode(this, getX(), getY(), getZ(), RADIUS * (isPowered() ? 2.0F : 1.0F), Level.ExplosionInteraction.MOB);
        cloud();
        discard();
    }

    private void cloud() {
        level().addFreshEntity(PollenCloud.at(level(), getX(), getY() + 0.6, getZ(), 5.0F));
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && !dead) {
            cloud();
        }
        super.die(source);
    }

    @Override
    protected ResourceLocation getDefaultLootTable() {
        return EntityType.CREEPER.getDefaultLootTable();
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (recentlyHit) {
            spawnAtLocation(new ItemStack(UnderworldMobs.BLOOM_POLLEN.get(), 1 + random.nextInt(2 + Math.max(0, looting))));
        }
    }
}
