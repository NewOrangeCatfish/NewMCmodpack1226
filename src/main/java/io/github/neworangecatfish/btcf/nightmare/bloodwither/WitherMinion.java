package io.github.neworangecatfish.btcf.nightmare.bloodwither;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

/**
 * The Wither Minion (the iron golem "NmGolem" of Nightmare Mode 1.1.6 by elmi2305, MIT; new code): 200 health, follow range 40, speed
 * 0.27, hunts only players from 30 blocks, drops nothing. The Bloodwither calls them and uses them in its horde.
 */
public class WitherMinion extends IronGolem {
    public WitherMinion(EntityType<? extends IronGolem> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return IronGolem.createAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.targetSelector.removeAllGoals(g -> true);
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 0, false, false, null));
    }

    @Override
    public boolean canAttackType(EntityType<?> type) {
        return type == EntityType.PLAYER;
    }

    @Override
    protected net.minecraft.resources.ResourceLocation getDefaultLootTable() {
        return BuiltInLootTables.EMPTY;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
    }

    @Override
    public void aiStep() {
        if (!this.level().isClientSide && !(this.getTarget() instanceof Player)) {
            Player p = this.level().getNearestPlayer(this.getX(), this.getY(), this.getZ(), 30.0, net.minecraft.world.entity.EntitySelector.NO_CREATIVE_OR_SPECTATOR);
            if (p != null) {
                this.setTarget(p);
            }
        }
        super.aiStep();
    }
}
