package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.mixin.CreeperAccessor;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * Nightmare Mode Fire Creeper (idea and numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): a creeper with a 25 tick
 * fuse, speed 0.29, immune to fire, whose blast sets things alight. On a Blood Moon it throws small fireballs at a target
 * farther than 8 blocks. One kill in 8 drops a fire charge. It only spawns while Nightmare Mode is enabled.
 */
public class FireCreeper extends Creeper {
    public FireCreeper(EntityType<? extends Creeper> type, Level level) {
        super(type, level);
        ((CreeperAccessor) this).btcf$setMaxSwell(NightmareRules.FIRE_CREEPER_FUSE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Creeper.createAttributes().add(Attributes.MOVEMENT_SPEED, 0.29D).add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(3, new FireballGoal(this));
    }

    /** Called from {@code CreeperMixin} in place of the vanilla blast. */
    public void fireExplode() {
        if (level().isClientSide) {
            return;
        }
        float radius = NightmareState.enabled() ? NightmareMobs.blastRadius(this) : 3.0F * (isPowered() ? 2.0F : 1.0F);
        level().explode(this, getX(), getY(), getZ(), radius, true, Level.ExplosionInteraction.MOB);
        discard();
    }

    @Override
    protected ResourceLocation getDefaultLootTable() {
        return EntityType.CREEPER.getDefaultLootTable();
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (random.nextInt(8) == 0) {
            spawnAtLocation(Items.FIRE_CHARGE);
        }
    }

    /** Only while Nightmare Mode is on; otherwise the usual monster rules. */
    public static boolean checkSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return NightmareState.enabled() && Monster.checkMonsterSpawnRules(type, level, reason, pos, random);
    }

    /** Blood Moon ranged attack: a small fireball every 50 to 79 ticks at a visible target more than 8 blocks away. */
    static final class FireballGoal extends Goal {
        private final FireCreeper creeper;
        private int cooldown = 20; // starts at 20 so it does not shoot the moment it spawns

        FireballGoal(FireCreeper creeper) {
            this.creeper = creeper;
        }

        @Override
        public boolean canUse() {
            return creeper.getTarget() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            cooldown = Math.max(cooldown - 1, 0);
            LivingEntity target = creeper.getTarget();
            if (cooldown > 0 || target == null || !NightmareState.enabled() || !NightmareState.bloodMoon()) {
                return;
            }
            if (creeper.distanceToSqr(target) > NightmareRules.FIRE_CREEPER_FIREBALL_RANGE_SQ && creeper.hasLineOfSight(target)) {
                double dx = target.getX() - creeper.getX();
                double dy = target.getY(0.5D) - creeper.getY(0.5D);
                double dz = target.getZ() - creeper.getZ();
                SmallFireball ball = new SmallFireball(creeper.level(), creeper, dx, dy, dz);
                ball.setPos(ball.getX(), creeper.getY(0.5D) + 0.5D, ball.getZ());
                creeper.level().addFreshEntity(ball);
                cooldown = NightmareRules.fireballCooldown(creeper.getRandom().nextInt(30));
            }
        }
    }
}
