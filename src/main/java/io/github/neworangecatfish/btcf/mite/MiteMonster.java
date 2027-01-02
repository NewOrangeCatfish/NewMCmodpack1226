package io.github.neworangecatfish.btcf.mite;

import io.github.neworangecatfish.btcf.core.mite.MiteRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** A walking MITE monster that fights hand to hand. */
public abstract class MiteMonster extends Monster implements MiteMob {
    protected MiteMonster(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, false));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** The immunity of this mob, or null. */
    protected MiteRules.Ward ward() {
        return null;
    }

    /** Whether daylight sets this mob alight, as it does a zombie. */
    protected boolean burnsInSun() {
        return false;
    }

    @Override
    public void aiStep() {
        if (burnsInSun() && isAlive() && isSunBurnTick() && getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            setSecondsOnFire(8);
        }
        super.aiStep();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        MiteRules.Ward ward = ward();
        if (ward != null && !Unliving.passes(this, ward, source)) {
            return false;
        }
        return super.hurt(source, amount);
    }
}
