package io.github.neworangecatfish.btcf.difficulty;

import io.github.neworangecatfish.btcf.mob.StoneZombie;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mixin.RangedBowAttackGoalAccessor;
import io.github.neworangecatfish.btcf.mixin.AbstractSkeletonAccessor;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** BTW's difficulty mode rules for mobs, burning things and tall grass (values in {@link ModeRules}). */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class ModeEvents {
    private ModeEvents() {}

    /** BTW gives zombies, creepers and skeletons a follow distance of 16, times the mode's multiplier. */
    public static final double BTW_FOLLOW_DISTANCE = 16.0;
    /** A creeper's patience with a wall between it and its target (BTW patienceCounter). */
    public static final int CREEPER_PATIENCE = 100;
    private static final String PATIENCE = "btcf_creeper_patience";

    // before the Nightmare setters, which have their own distances
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide || !(e.getEntity() instanceof Mob mob)) return;
        setFollowDistance(mob);
        if (mob instanceof Creeper creeper && ModeRules.creepersBreachWalls && mob.getType() == EntityType.CREEPER) {
            // BTW: a second target goal that does not need to see the player
            creeper.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(creeper, Player.class, false));
        }
        if (mob instanceof AbstractSkeleton skeleton && ModeRules.skeletonRangeMultiplier != 1.0 && !NightmareState.enabled()) {
            float range = (float) (15.0 * ModeRules.skeletonRangeMultiplier);
            ((RangedBowAttackGoalAccessor) ((AbstractSkeletonAccessor) skeleton).btcf$getBowGoal()).btcf$setAttackRadiusSqr(range * range);
        }
    }

    /** Sets the BTW follow distance, but only over the game's own default: a mob something else tuned keeps its value. */
    public static void setFollowDistance(Mob mob) {
        EntityType<?> type = mob.getType();
        double vanilla;
        double multiplier;
        // Nightmare Mode's Stone Zombie keeps BTW's zombie distance in its source
        if (type == EntityType.ZOMBIE || type == EntityType.ZOMBIE_VILLAGER || type == EntityType.HUSK || mob instanceof StoneZombie) {
            vanilla = 35.0;
            multiplier = ModeRules.zombieFollowMultiplier;
        } else if (type == EntityType.CREEPER) {
            vanilla = 16.0;
            multiplier = ModeRules.creeperFollowMultiplier;
        } else if (type == EntityType.SKELETON || type == EntityType.STRAY || type == EntityType.WITHER_SKELETON) {
            vanilla = 16.0;
            multiplier = ModeRules.skeletonRangeMultiplier;
        } else {
            return;
        }
        AttributeInstance range = mob.getAttribute(Attributes.FOLLOW_RANGE);
        if (range != null && range.getBaseValue() == vanilla) range.setBaseValue(BTW_FOLLOW_DISTANCE * multiplier);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        LivingEntity victim = e.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) return;
        if (ModeRules.creepersBreachWalls && (victim instanceof Creeper || victim instanceof Zombie)
                && e.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
            e.setAmount(e.getAmount() / 2.0F);
        }
        if (victim instanceof ZombifiedPiglin piglin && !(e.getSource().getEntity() instanceof Player)) {
            boolean ghast = ModeRules.ghastFireballsAngerPigmen
                    && (e.getSource().is(DamageTypeTags.IS_EXPLOSION) || e.getSource().getEntity() instanceof Ghast);
            if (ghast || e.getSource().is(DamageTypes.IN_WALL)) {
                // a tick later, after the game's own "hit back" has run
                level.getServer().tell(new TickTask(level.getServer().getTickCount() + 1, () -> blameNearestPlayer(piglin)));
            }
        }
        // BTW: every second a burning thing takes fire damage it may set its surroundings alight
        if (ModeRules.burningEntitiesSetFires && e.getSource().is(DamageTypes.ON_FIRE) && victim.isOnFire()) {
            setFiresAround(level, victim);
        }
    }

    public static void setFiresAround(ServerLevel level, Entity entity) {
        AABB box = entity.getBoundingBox().inflate(0.1);
        BlockPos.betweenClosedStream(box).forEach(p -> FireContact.tryLight(level, p.immutable(), 100));
    }

    /** BTW: a pigman hurt by a ghast's fire or by suffocating blames the closest player, and so do the pigmen around it. */
    public static void blameNearestPlayer(ZombifiedPiglin piglin) {
        Player player = piglin.level().getNearestPlayer(piglin.getX(), piglin.getY(), piglin.getZ(), 16.0, true);
        if (player == null || !piglin.isAlive()) return;
        UUID who = player.getUUID();
        for (ZombifiedPiglin other : piglin.level().getEntitiesOfClass(ZombifiedPiglin.class, piglin.getBoundingBox().inflate(32.0))) {
            other.setLastHurtByMob(null);
            other.setPersistentAngerTarget(who);
            other.startPersistentAngerTimer();
            other.setTarget(player);
        }
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof Mob mob) || mob.level().isClientSide) return;
        if (ModeRules.creepersBreachWalls && mob instanceof Creeper creeper && mob.getType() == EntityType.CREEPER) {
            creeperPatience(creeper);
        } else if (ModeRules.skeletonsArePyromaniacs && mob instanceof AbstractSkeleton skeleton && mob.tickCount % 60 == 0) {
            shootBlindWhileBurning(skeleton);
        }
    }

    /**
     * BTW: a creeper kept from its target by a wall (within 6 blocks, unseen, nowhere left to walk) loses patience, one point
     * a tick, and at nothing it blows up where it stands. Without a target it gets it back slowly.
     */
    public static void creeperPatience(Creeper creeper) {
        var data = creeper.getPersistentData();
        int patience = data.contains(PATIENCE) ? data.getInt(PATIENCE) : CREEPER_PATIENCE;
        LivingEntity target = creeper.getTarget();
        if (target == null) {
            if (patience < CREEPER_PATIENCE && creeper.getRandom().nextInt(20) == 0) patience++;
        } else if (creeper.distanceToSqr(target) < 36.0 && !creeper.hasLineOfSight(target) && creeper.getNavigation().isDone()) {
            patience = Math.max(patience - 1, 0);
        }
        data.putInt(PATIENCE, patience);
        if (patience == 0 && !creeper.isIgnited()) creeper.ignite();
    }

    /** BTW: a burning skeleton shoots at its target even when it cannot see them, to spread the fire. */
    public static boolean shootBlindWhileBurning(AbstractSkeleton skeleton) {
        LivingEntity target = skeleton.getTarget();
        double range = 15.0 * ModeRules.skeletonRangeMultiplier;
        if (target == null || !skeleton.isOnFire() || skeleton.hasLineOfSight(target)
                || skeleton.distanceToSqr(target) > range * range
                || !(skeleton.getMainHandItem().getItem() instanceof net.minecraft.world.item.BowItem)) {
            return false;
        }
        skeleton.performRangedAttack(target, 1.0F);
        return true;
    }

    /** BTW: the enderman that jumped from a close stare brings the player to it, unless it went more than 8 blocks below. */
    public static void dragAlong(EnderMan enderman) {
        if (!ModeRules.endermenMovePlayers || !(enderman.getTarget() instanceof ServerPlayer player)
                || player.getAbilities().instabuild || enderman.getY() < player.getY() - 8.0) {
            return;
        }
        for (int i = 0; i < 4; i++) {
            // BTW's spread: up to 10 blocks aside, from 3 below to 2 above the enderman
            double r = enderman.getRandom().nextDouble() - 0.5;
            double f = enderman.getRandom().nextInt(2) - 0.5;
            double x = enderman.getX() + (r - f) * 10.0;
            double y = enderman.getY() + enderman.getRandom().nextInt(6) - 3.0;
            double z = enderman.getZ() + (r + f) * 10.0;
            if (player.randomTeleport(x, y, z, true)) return;
        }
    }

    /** BTW: once someone has been to the Nether, one skeleton in eight below height 50 is a wither skeleton. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onSpawn(MobSpawnEvent.FinalizeSpawn e) {
        if (!ModeRules.witherSkeletonsUnderground || e.getSpawnType() != MobSpawnType.NATURAL || e.isSpawnCancelled()
                || e.getEntity().getType() != EntityType.SKELETON || e.getEntity().getY() >= 50.0) {
            return;
        }
        ServerLevel level = e.getLevel().getLevel();
        if (level.dimension() != Level.OVERWORLD || !WorldProgressData.get(level.getServer()).netherReached
                || e.getEntity().getRandom().nextInt(8) != 0) {
            return;
        }
        var wither = EntityType.WITHER_SKELETON.create(level);
        if (wither == null) return;
        wither.moveTo(e.getX(), e.getY(), e.getZ(), e.getEntity().getYRot(), 0.0F);
        wither.finalizeSpawn(level, e.getDifficulty(), MobSpawnType.EVENT, null, null);
        level.addFreshEntityWithPassengers(wither);
        e.setSpawnCancelled(true);
        e.setCanceled(true);
    }

    /** Classic: tall grass broken by a player has a wheat seed in it one time in twenty. */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (!ModeRules.tallGrassDropsSeeds || !(e.getLevel() instanceof ServerLevel level) || e.getPlayer().isCreative()) return;
        var state = e.getState();
        if ((state.is(Blocks.GRASS) || state.is(Blocks.TALL_GRASS)) && level.random.nextInt(20) == 0) {
            Block.popResource(level, e.getPos(), new net.minecraft.world.item.ItemStack(BtcfItems.get("wheat_seeds")));
        }
    }
}
