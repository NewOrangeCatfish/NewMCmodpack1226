package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.core.nightmare.FauxRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Nightmare Mode Faux Villager (idea and numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): looks like a villager,
 * never attacks, but grows angry while a player is near, stares at it or hits it. Past 500 anger it follows the nearest player,
 * past 1500 (or when a survival player right-clicks it) it turns, with every Faux Villager within 8 blocks, into a Zombie
 * Imposter holding an iron axe. Spawns in daylight under open sky, only while Nightmare Mode is on. See {@link FauxRules}.
 */
public class FauxVillager extends Monster {
    private int anger;
    private Player followTarget;

    public FauxVillager(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 50;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 20.0D).add(Attributes.MOVEMENT_SPEED, 0.45D)
                .add(Attributes.FOLLOW_RANGE, 30.0D);
    }

    public static boolean checkSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (!NightmareState.enabled() && (reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION)) {
            return false;
        }
        if (reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION) {
            return level.getLevel().isDay() && level.canSeeSky(pos) && random.nextInt(8) == 0;
        }
        return true;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FollowWatcherGoal(this));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    public int anger() {
        return anger;
    }

    public Player followTarget() {
        return followTarget;
    }

    /** Test hook. */
    public void setAnger(int value) {
        anger = value;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        anger = FauxRules.angerFromHit(anger, amount);
        return super.hurt(source, FauxRules.damageTaken(amount, random.nextFloat() * 1.2F));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        Player nearest = level().getNearestPlayer(this, 30.0);
        if (nearest != null && !nearest.isCreative() && !nearest.isSpectator()) {
            double dist = distanceTo(nearest);
            anger = FauxRules.angerStep(anger, true, dist, isStaredAt(nearest));
            followTarget = anger >= FauxRules.FOLLOW_ANGER && dist > 1.0 ? nearest : null;
            if (anger >= FauxRules.MAX_ANGER) {
                turn(nearest);
            }
        } else {
            anger = FauxRules.angerStep(anger, false, 0.0, false);
            followTarget = null;
        }
    }

    /** True while {@code player} looks straight at this villager (the angle test tightens with distance). */
    private boolean isStaredAt(Player player) {
        Vec3 look = player.getViewVector(1.0F).normalize();
        Vec3 delta = new Vec3(getX() - player.getX(), getEyeY() - player.getEyeY(), getZ() - player.getZ());
        double dist = delta.length();
        return dist > 0.0 && look.dot(delta.normalize()) > 1.0 - 0.1 / dist && player.hasLineOfSight(this);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide && !player.isCreative()) {
            turn(player);
        }
        return InteractionResult.PASS;
    }

    /** Turns into an Imposter after {@code target} and drags every Faux Villager within 8 blocks along. */
    public void turn(Player target) {
        if (!(level() instanceof ServerLevel server) || isRemoved()) {
            return;
        }
        for (FauxVillager other : server.getEntitiesOfClass(FauxVillager.class, new AABB(blockPosition()).inflate(8.0), v -> v != this && !v.isRemoved())) {
            other.becomeImposter(target);
        }
        becomeImposter(target);
    }

    private void becomeImposter(Player target) {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        ZombieImposter imposter = BtcfMobs.ZOMBIE_IMPOSTER.get().create(server);
        if (imposter != null) {
            imposter.moveTo(getX(), getY(), getZ(), getYRot(), getXRot());
            imposter.applyStage(ZombieImposter.stage());
            imposter.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
            imposter.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0.0F);
            imposter.setTarget(target);
            server.addFreshEntity(imposter);
        }
        discard();
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (recentlyHit) {
            spawnAtLocation(new ItemStack(BtcfItems.get("tanned_leather")));
            if (random.nextBoolean() && random.nextInt(2) == 1) {
                spawnAtLocation(new ItemStack(BtcfItems.get("raw_mystery_meat")));
            }
        }
    }

    /** Walks toward the player it follows, faster the angrier it is. */
    static final class FollowWatcherGoal extends Goal {
        private final FauxVillager villager;

        FollowWatcherGoal(FauxVillager villager) {
            this.villager = villager;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return villager.followTarget != null;
        }

        @Override
        public boolean canContinueToUse() {
            return villager.followTarget != null;
        }

        @Override
        public void tick() {
            Player target = villager.followTarget;
            if (target != null) {
                villager.getNavigation().moveTo(target, FauxRules.followSpeed(villager.anger));
            }
        }

        @Override
        public void stop() {
            villager.followTarget = null;
            villager.getNavigation().stop();
        }
    }
}
