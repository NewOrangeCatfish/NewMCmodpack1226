package io.github.neworangecatfish.btcf.mite;

import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A hound of the Nether. From a few blocks off it breathes fire; its bite burns too. */
public class Hellhound extends MiteMonster {
    public static final int BREATH_COOLDOWN = 80;
    public static final double BREATH_RANGE = 6.0D;
    public static final float BREATH_DAMAGE = 3.0F;

    public Hellhound(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 20.0D).add(Attributes.MOVEMENT_SPEED, 0.32D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D).add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new BreatheFireGoal(this));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            target.setSecondsOnFire(3);
        }
        return hit;
    }

    /** One breath at the target: flames along the way, a burn and a little damage. */
    public void breathe(LivingEntity target) {
        if (level() instanceof ServerLevel server) {
            Vec3 mouth = position().add(0, getBbHeight() * 0.8, 0);
            Vec3 way = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(mouth);
            for (int i = 1; i <= 12; i++) {
                Vec3 at = mouth.add(way.scale(i / 12.0));
                server.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 3, 0.05 * i / 3, 0.05 * i / 3, 0.05 * i / 3, 0.01);
            }
        }
        playSound(SoundEvents.BLAZE_SHOOT, 1.0F, 0.8F);
        if (!target.fireImmune() && target.hurt(damageSources().mobAttack(this), BREATH_DAMAGE)) {
            target.setSecondsOnFire(5);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WOLF_GROWL;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOLF_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOLF_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.7F;
    }

    static final class BreatheFireGoal extends Goal {
        private final Hellhound hound;
        private int cooldown = 20;

        BreatheFireGoal(Hellhound hound) {
            this.hound = hound;
            setFlags(EnumSet.noneOf(Flag.class));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            LivingEntity target = hound.getTarget();
            return target != null && target.isAlive() && hound.distanceToSqr(target) <= BREATH_RANGE * BREATH_RANGE
                    && hound.distanceToSqr(target) > 4.0D && hound.getSensing().hasLineOfSight(target);
        }

        @Override
        public void start() {
            LivingEntity target = hound.getTarget();
            if (target != null) {
                hound.breathe(target);
                cooldown = reducedTickDelay(BREATH_COOLDOWN);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }
    }
}
