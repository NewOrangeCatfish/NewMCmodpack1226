package io.github.neworangecatfish.btcf.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import io.github.neworangecatfish.btcf.mob.ai.BreakBarricadeGoal;
import io.github.neworangecatfish.btcf.mob.ai.DireWolfHowlGoal;
import io.github.neworangecatfish.btcf.mob.ai.FindShadeGoal;
import java.util.List;

/**
 * The dire wolf (BTW "The Beast"): a wolf that ate rotten flesh turns into one. Always hostile, 40 health, speed 0.45, attack 6,
 * follow range 32, hunts players (32 blocks), villagers, chickens, cows, pigs and sheep (16) without needing line of sight.
 * It breaks barricade blocks, howls at night (80 ticks, 1 in 2400) and seeks shade in daylight (see the mob.ai package).
 */
public class DireWolf extends Monster {
    private int howlTicks;

    public DireWolf(EntityType<? extends DireWolf> type, Level level) {
        super(type, level);
    }

    public int howlTicks() { return howlTicks; }

    public void setHowlTicks(int ticks) { howlTicks = ticks; }

    /** Starts a howl and tells the other dire wolves within 32 blocks, which then howl too (BTW notifies other wolves). */
    public void startHowl() {
        howlTicks = DireWolfHowlGoal.HOWL_TICKS;
        level().playSound(null, blockPosition(), SoundEvents.WOLF_GROWL, net.minecraft.sounds.SoundSource.HOSTILE, 2.0F, 0.5F);
        List<DireWolf> others = level().getEntitiesOfClass(DireWolf.class, getBoundingBox().inflate(32.0D), w -> w != this && w.getTarget() == null);
        for (DireWolf w : others) {
            w.getNavigation().stop();
            w.howlTicks = DireWolfHowlGoal.HOWL_TICKS;
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.45D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new BreakBarricadeGoal(this));
        goalSelector.addGoal(1, new LeapAtTargetGoal(this, 0.4F));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, true));
        goalSelector.addGoal(5, new FindShadeGoal(this, 1.0D, 24, 6));
        goalSelector.addGoal(6, new DireWolfHowlGoal(this));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.6666667D));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(2, new HurtByTargetGoal(this));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 0, false, false, null));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Villager.class, 0, false, false, null));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Chicken.class, 0, false, false, null));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Cow.class, 0, false, false, null));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Pig.class, 0, false, false, null));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Sheep.class, 0, false, false, null));
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.WOLF_GROWL; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.WOLF_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.WOLF_DEATH; }
}
