package io.github.neworangecatfish.btcf.mob;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.levelgen.Heightmap;
import io.github.neworangecatfish.btcf.core.nightmare.MoonSpawnRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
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
 * (80 on a Blood Moon), and teleports away from a player's arrow, which it destroys. Does not lunge. With nothing to hunt it
 * now and then jumps across the surface, toward high ground and wooden roofs. Eclipsed, it gets behind a player who hits it,
 * and its blows slow, weaken and blind. Only spawns while Nightmare Mode is on, and in the Nether only on a Blood Moon.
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
        if (source.getDirectEntity() instanceof Player attacker && !level().isClientSide && NightmareState.enabled()
                && NightmareMobs.isEclipsed(this)) {
            teleportBehind(attacker, 5 + random.nextInt(6));
        }
        return super.hurt(source, amount);
    }

    /** Jumps to the far side of the player's back, {@code distance} blocks off, if there is room to stand there. */
    public boolean teleportBehind(Player player, int distance) {
        double yaw = Math.toRadians(player.getYRot() + 180.0F);
        BlockPos pos = BlockPos.containing(player.getX() - Math.sin(yaw) * distance, player.getY() + 0.01,
                player.getZ() + Math.cos(yaw) * distance);
        if (!canStandAt(pos)) {
            return false;
        }
        jumpTo(pos);
        return true;
    }

    private boolean canStandAt(BlockPos pos) {
        return level().isEmptyBlock(pos) && level().isEmptyBlock(pos.above()) && !level().isEmptyBlock(pos.below());
    }

    private void jumpTo(BlockPos pos) {
        teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 2.0F, 1.0F);
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof Player player && NightmareState.enabled() && NightmareMobs.isEclipsed(this)) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this);
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0), this);
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0), this);
        }
        return hit;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && tickCount % 200 == 199 && getTarget() == null && getY() > 50 && !isNoAi() && NightmareState.enabled()) {
            if (random.nextInt(MoonSpawnRules.shadowSeekOdds(NightmareState.stage().progress())) == 0) {
                seekHighGround();
            } else {
                explore();
            }
        }
    }

    /** A random spot 5 to 29 blocks off on each axis, on the surface there, or null if its chunk is not loaded. */
    private BlockPos surfaceSpot() {
        int x = net.minecraft.util.Mth.floor(getX()) + (random.nextBoolean() ? 1 : -1) * (random.nextInt(25) + 5);
        int z = net.minecraft.util.Mth.floor(getZ()) + (random.nextBoolean() ? 1 : -1) * (random.nextInt(25) + 5);
        if (!level().hasChunk(x >> 4, z >> 4)) {
            return null;
        }
        return new BlockPos(x, level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
    }

    private boolean onWood(BlockPos pos) {
        return level().getBlockState(pos.below()).is(BlockTags.MINEABLE_WITH_AXE);
    }

    /** Wanders: the lower and the more wooden the spot, the likelier the jump. */
    public void explore() {
        BlockPos spot = surfaceSpot();
        if (spot == null || !canStandAt(spot)) {
            return;
        }
        boolean wood = onWood(spot);
        if (Math.abs(spot.getY() - getY()) >= (wood ? 20 : 12)) {
            return;
        }
        if (random.nextInt(MoonSpawnRules.shadowExploreOdds(spot.getY() - getY(), wood)) == 0) {
            getNavigation().stop();
            jumpTo(spot);
        }
    }

    /** Looks at six spots and jumps to the best one above it, taking a wooden roof at once. */
    public boolean seekHighGround() {
        BlockPos best = null;
        double bestScore = getY();
        for (int i = 0; i < 6; i++) {
            BlockPos spot = surfaceSpot();
            if (spot == null || !canStandAt(spot)) {
                continue;
            }
            boolean wood = onWood(spot);
            if (Math.abs(spot.getY() - getY()) >= (wood ? 24 : 20)) {
                continue;
            }
            double score = wood ? spot.getY() + 6 : spot.getY();
            if (score > bestScore) {
                bestScore = score;
                best = spot;
                if (wood) {
                    break;
                }
            }
        }
        if (best == null) {
            return false;
        }
        getNavigation().stop();
        jumpTo(best);
        return true;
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

    /** Nightmare Mode: never spawns with tools or armour. */
    @Override
    protected void populateDefaultEquipmentSlots(net.minecraft.util.RandomSource random, net.minecraft.world.DifficultyInstance difficulty) {
    }
}
