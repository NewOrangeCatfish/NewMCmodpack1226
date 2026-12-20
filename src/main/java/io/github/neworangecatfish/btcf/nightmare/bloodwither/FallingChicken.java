package io.github.neworangecatfish.btcf.nightmare.bloodwither;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.sounds.SoundEvent;

/**
 * The Falling Chicken (Nightmare Mode 1.1.6 by elmi2305, MIT; new code): an invisible 200 health chicken that carries an end crystal
 * down from the sky in the Bloodwither's crystal storm. No AI, no sounds, no drops, no eggs, no fall damage, and it falls faster
 * every tick (the source multiplies the fall speed by 1.2). It removes itself under the world or after 1000 ticks.
 */
public class FallingChicken extends Chicken {
    public FallingChicken(EntityType<? extends Chicken> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.eggTime = Integer.MAX_VALUE;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Chicken.createAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public void aiStep() {
        super.aiStep();
        this.eggTime = Integer.MAX_VALUE;
        if (!this.onGround() && this.getDeltaMovement().y < 0.0) {
            // the vanilla chicken slows a fall to 0.6 a tick; the source speeds it up by 1.2, so undo and apply
            this.setDeltaMovement(this.getDeltaMovement().multiply(1.0, 2.0, 1.0));
        }
        if (!this.level().isClientSide && (this.getY() <= this.level().getMinBuildHeight() || this.tickCount > 1000)) {
            this.discard();
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return null;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }

    @Override
    protected net.minecraft.resources.ResourceLocation getDefaultLootTable() {
        return BuiltInLootTables.EMPTY;
    }

    @Override
    public double getPassengersRidingOffset() {
        return this.getBbHeight() * 1.3F;
    }
}
