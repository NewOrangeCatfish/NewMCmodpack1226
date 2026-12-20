package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.core.nightmare.MobScaling;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * Nightmare Mode Shadow Zombie (idea and numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): a fast, tough zombie
 * that ignores knockback, fire, lava, falling and being stuck in a wall, teleports next to its target within 20 blocks
 * (80 on a Blood Moon), and teleports away from a player's arrow, which it destroys. Does not lunge. Not ported: wandering
 * teleports and the eclipse effects. Only spawns while Nightmare Mode is on, and in the Nether only on a Blood Moon.
 */
public class ShadowZombie extends Zombie {
    public ShadowZombie(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes().add(Attributes.MOVEMENT_SPEED, 0.26D).add(Attributes.ARMOR, 4.0D)
                .add(Attributes.FOLLOW_RANGE, 40.0D).add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void addBehaviourGoals() {
        super.addBehaviourGoals();
        this.goalSelector.addGoal(2, new TeleportToTargetGoal(this));
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected boolean isSunBurnTick() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.FALL) || source.is(DamageTypeTags.IS_FIRE)) {
            return false;
        }
        if (source.getDirectEntity() instanceof AbstractArrow arrow && arrow.getOwner() instanceof Player shooter) {
            arrow.discard();
            teleportNear(shooter, 1);
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (NightmareState.enabled() && NightmareState.stage().progress() >= 2 && random.nextInt(12) == 0) {
            spawnAtLocation(Items.ENDER_PEARL);
        }
    }

    /** Puts the zombie on a free floor cell 1 to 3 blocks (min to 3) from {@code target}; returns whether it moved. */
    public boolean teleportNear(Entity target, int minOffset) {
        for (int tries = 0; tries < 6; tries++) {
            int x = (int) Math.floor(target.getX() + (random.nextBoolean() ? -1 : 1) * (random.nextInt(3) + minOffset));
            int y = (int) Math.floor(target.getY() + 0.01); // a mob resting on a block can sit at 0.99999
            int z = (int) Math.floor(target.getZ() + (random.nextBoolean() ? -1 : 1) * (random.nextInt(3) + minOffset));
            BlockPos pos = new BlockPos(x, y, z);
            if (level().isEmptyBlock(pos) && level().isEmptyBlock(pos.above()) && !level().isEmptyBlock(pos.below())) {
                teleportTo(x + 0.5, y, z + 0.5);
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 2.0F, 1.0F);
                return true;
            }
        }
        return false;
    }

    public static boolean checkSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (!NightmareState.enabled()) {
            return false;
        }
        if (level.getLevel().dimension() == Level.NETHER && !NightmareState.bloodMoon()) {
            return false;
        }
        if (level.getLevel().dimension() == Level.END
                && (level.getLevel().getServer() == null || !io.github.neworangecatfish.btcf.nightmare.EndRules.endermenGone(level.getLevel().getServer()))) {
            return false; // the End keeps its Endermen until a dragon of the End fight has died
        }
        return Monster.checkMonsterSpawnRules(type, level, reason, pos, random);
    }

    /** While its target is a player in range, hops next to the player every 21 to 40 ticks (11 to 30 on a Blood Moon). */
    static final class TeleportToTargetGoal extends Goal {
        private final ShadowZombie zombie;
        private int cooldown;

        TeleportToTargetGoal(ShadowZombie zombie) {
            this.zombie = zombie;
        }

        @Override
        public boolean canUse() {
            return NightmareState.enabled() && zombie.getTarget() instanceof Player player
                    && zombie.distanceToSqr(player) <= MobScaling.shadowTeleportRangeSq(NightmareState.bloodMoon());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (cooldown > 0) {
                cooldown--;
                return;
            }
            if (zombie.getTarget() instanceof Player player && zombie.teleportNear(player, NightmareState.bloodMoon() ? 0 : 1)) {
                cooldown = MobScaling.shadowTeleportCooldown(NightmareState.bloodMoon(), zombie.getRandom().nextInt(20));
            }
        }
    }
}
