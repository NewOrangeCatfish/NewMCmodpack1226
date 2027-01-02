package io.github.neworangecatfish.btcf.mob;

import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * Nightmare Mode Blood Zombie (idea and numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): a fast zombie (speed
 * 0.39, follow range 120, 18 health plus 6 per stage) that spawns at night near players on a Blood Moon or new moon, does not
 * burn in sunlight and drops raw pork half the time. It does not count toward the monster cap, goes for any player within
 * 80 blocks whether it sees them or not, does not wander, and breaks blocks very fast. It only spawns while Nightmare Mode is
 * enabled.
 */
public class BloodZombie extends Zombie {
    public BloodZombie(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes().add(Attributes.MOVEMENT_SPEED, 0.39D).add(Attributes.MAX_HEALTH, 18.0D)
                .add(Attributes.FOLLOW_RANGE, 120.0D);
    }

    public static final double HUNT_RANGE = 80.0;
    private static final double FAR_SQ = 32.0 * 32.0;

    @Override
    protected void addBehaviourGoals() {
        super.addBehaviourGoals();
        goalSelector.removeAllGoals(g -> g instanceof WaterAvoidingRandomStrollGoal);
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false) {
            @Override
            protected double getFollowDistance() {
                return HUNT_RANGE;
            }
        });
    }

    /** Blood Zombies do not fill the monster cap. */
    @Override
    public MobCategory getClassification(boolean forSpawnCount) {
        return forSpawnCount ? MobCategory.MISC : super.getClassification(false);
    }

    /** More than 32 blocks from its target it only breaks blocks 10 seconds in every 25. */
    public boolean mayBreakNow() {
        return getTarget() == null || distanceToSqr(getTarget()) <= FAR_SQ || tickCount % 500 > 300;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && getTarget() != null && getNavigation().isDone() && !isNoAi() && distanceToSqr(getTarget()) > FAR_SQ) {
            getMoveControl().setWantedPosition(getTarget().getX(), getTarget().getY(), getTarget().getZ(), 1.0);
        }
    }

    @Override
    protected boolean isSunBurnTick() {
        return false;
    }

    @Override
    protected ResourceLocation getDefaultLootTable() {
        return net.minecraft.world.level.storage.loot.BuiltInLootTables.EMPTY;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (recentlyHit && random.nextBoolean()) {
            spawnAtLocation(Items.PORKCHOP);
        }
    }

    /** Night, y 40 or more, a player within 70 blocks, then the chance from {@link NightmareRules#bloodZombieSpawnChance}. */
    public static boolean checkSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (!NightmareState.enabled()) {
            return false;
        }
        if (reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION) {
            net.minecraft.world.entity.player.Player near = level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 70.0D, true);
            if (!NightmareRules.isNight(level.dayTime()) || near == null
                    || !NightmareRules.bloodZombieHeightAllowed(pos.getY(), near.getY())) {
                return false;
            }
            double chance = NightmareRules.bloodZombieSpawnChance(NightmareState.stage().progress(), NightmareState.bloodMoon(),
                    level.getMoonPhase(), pos.getY());
            if (random.nextDouble() >= chance) {
                return false;
            }
        }
        return Monster.checkMonsterSpawnRules(type, level, reason, pos, random);
    }

    /** Nightmare Mode: never spawns with tools or armour. */
    @Override
    protected void populateDefaultEquipmentSlots(net.minecraft.util.RandomSource random, net.minecraft.world.DifficultyInstance difficulty) {
    }
}
