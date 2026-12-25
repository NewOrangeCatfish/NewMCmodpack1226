package io.github.neworangecatfish.btcf.underworld.mob;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Flower Zombie (Nightmare Mode, elmi2305, MIT; new code): tougher than a zombie, it digs under the ground to come up next
 * to its target and calls baby zombies out of the soil when one gets close. Hitting it by hand can sting the attacker.
 */
public class FlowerZombie extends Zombie implements FlowerMob {
    public FlowerZombie(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes()
                .add(Attributes.MAX_HEALTH, 32.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                // the source halves how far it is knocked back
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    protected void addBehaviourGoals() {
        super.addBehaviourGoals();
        goalSelector.addGoal(1, new BurrowGoal(this, 5, 0.0));
        goalSelector.addGoal(1, new SummonBabiesGoal(this));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.IN_WALL)) {
            return false;
        }
        if (!level().isClientSide && source.getDirectEntity() instanceof LivingEntity attacker) {
            if (random.nextBoolean()) {
                attacker.hurt(damageSources().generic(), 2.0F);
            }
            if (getHealth() < getMaxHealth() / 2) {
                amount /= 2;
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0), this);
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0), this);
        }
        return super.doHurtTarget(target);
    }

    @Override
    protected boolean convertsInWater() {
        return false;
    }

    @Override
    protected ResourceLocation getDefaultLootTable() {
        return EntityType.ZOMBIE.getDefaultLootTable();
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (recentlyHit && random.nextInt(Math.max(1, 3 - looting)) == 0) {
            spawnAtLocation(new ItemStack(UnderworldMobs.BLOOM_POLLEN.get()));
        }
    }
}
