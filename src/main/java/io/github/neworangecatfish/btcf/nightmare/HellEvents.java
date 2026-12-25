package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.core.nightmare.HellRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Hell event of Nightmare Mode and its achievement Day of Reckoning (rules read from Nightmare Mode 1.1.6 by elmi2305, MIT; new code,
 * numbers in {@link HellRules}). The night itself, its announcement and the cleared rain are in {@link NightmareState}; zombified piglins
 * come from the biome modifier {@code zombified_piglin_hell}. Here: most hostile spawns become zombified piglins (a few magma cubes and
 * ghasts), overworld piglins hunt from 50 blocks (a transient follow range modifier, the Nether is untouched), a kill by a player drops a Hell Gem one time in 50, and holding the gem on day 100 or later
 * gives the advancement. Not ported: the Hell mob wander and despawn tweaks, magma cubes splitting on jumps, the piglin Hell skin,
 * spawning in lit places.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class HellEvents {
    private HellEvents() {}

    /** A test switch: GameTests turn the swap off so random replacements never disturb their mobs. */
    public static volatile boolean swapEnabled = true;

    public static boolean active() {
        return NightmareState.enabled() && NightmareState.hell();
    }

    /** True for the mobs Hell swaps: zombies (not piglins), skeletons, spiders and creepers. */
    public static boolean isSwapTarget(net.minecraft.world.entity.Entity e) {
        return e instanceof Zombie && !(e instanceof ZombifiedPiglin) && e.getType() == EntityType.ZOMBIE
                || e.getType() == EntityType.SKELETON || e.getType() == EntityType.SPIDER || e.getType() == EntityType.CREEPER;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onJoin(EntityJoinLevelEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level) || e.loadedFromDisk() || !swapEnabled || !active()
                || level.dimension() != Level.OVERWORLD || !(e.getEntity() instanceof Mob mob)) {
            return;
        }
        if (mob instanceof ZombifiedPiglin piglin) {
            prepare(piglin);
            return;
        }
        if (!isSwapTarget(mob) || mob.isPassenger() || mob.isVehicle() || mob.isPersistenceRequired() || mob.hasCustomName()) {
            return;
        }
        RandomSource r = mob.getRandom();
        HellRules.Replacement what = HellRules.replacement(r.nextInt(4), r.nextInt(64), r.nextInt(256));
        if (what != HellRules.Replacement.NONE && swap(level, mob, what)) {
            e.setCanceled(true);
            return;
        }
        if (mob instanceof Skeleton skeleton && HellRules.skeletonIsWither(r.nextInt(HellRules.WITHER_SKELETON_ODDS))) {
            e.setCanceled(true);
            NightmareMobs.replaceWithWitherSkeleton(skeleton, level);
        }
    }

    /**
     * Replaces a spawn with a zombified piglin, magma cube or ghast at the same place. Returns false (nothing spawned) when the Hell ghast
     * would sit in liquid, inside blocks or close to a player; the natural mob then stays.
     */
    public static boolean swap(ServerLevel level, Mob original, HellRules.Replacement what) {
        double x = original.getX();
        double y = original.getY();
        double z = original.getZ();
        EntityType<? extends Mob> type;
        switch (what) {
            case PIGLIN -> type = EntityType.ZOMBIFIED_PIGLIN;
            case MAGMA_CUBE -> type = EntityType.MAGMA_CUBE;
            case GHAST -> {
                type = EntityType.GHAST;
                y += HellRules.GHAST_LIFT;
            }
            default -> {
                return false;
            }
        }
        Mob mob = type.create(level);
        if (mob == null) {
            return false;
        }
        mob.moveTo(x, y, z, original.getYRot(), 0.0F);
        if (what == HellRules.Replacement.GHAST) {
            boolean liquid = level.containsAnyLiquid(mob.getBoundingBox().inflate(8.0));
            if (liquid || level.getNearestPlayer(mob, 16.0) != null || !level.getWorldBorder().isWithinBounds(mob.blockPosition())) {
                return false;
            }
            if (!level.noCollision(mob)) {
                return false; // 60 blocks above a cave the spot is often solid rock: a ghast born there only suffocates
            }
        }
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(x, y, z)), MobSpawnType.NATURAL, null, null);
        level.addFreshEntityWithPassengers(mob);
        return true;
    }

    private static final java.util.UUID FOLLOW_RANGE_ID = java.util.UUID.fromString("5c1f3a7e-0b0d-4d8e-9a53-6b1e2f9d4c10");

    /**
     * Overworld Hell piglins see far: follow range 50 (the path they may walk to a target). It is a transient modifier, so nothing is
     * saved to disk and a piglin that walks through a portal or outlives the event goes back to its normal range; the Nether is never touched.
     */
    static void prepare(ZombifiedPiglin piglin) {
        var range = piglin.getAttribute(Attributes.FOLLOW_RANGE);
        if (range == null || piglin.level().dimension() != Level.OVERWORLD || range.getModifier(FOLLOW_RANGE_ID) != null) {
            return;
        }
        double missing = HellRules.HUNT_RANGE - range.getBaseValue();
        if (missing > 0) {
            range.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(FOLLOW_RANGE_ID, "btcf hell hunt range", missing,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION));
        }
    }

    /** Once a second a Hell piglin without a target picks the nearest player within 50 blocks and stays angry for a minute. */
    @SubscribeEvent
    public static void hunt(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof ZombifiedPiglin piglin) || piglin.level().isClientSide
                || (piglin.tickCount + piglin.getId()) % HellRules.HUNT_PERIOD != 0 || !active()
                || piglin.level().dimension() != Level.OVERWORLD) {
            return;
        }
        prepare(piglin);
        if (piglin.getTarget() != null) {
            return;
        }
        Player p = piglin.level().getNearestPlayer(piglin, HellRules.HUNT_RANGE); // skips creative and spectator players
        if (p != null) {
            huntFrom(piglin, p);
        }
    }

    /** The piglin turns on this player: angry for a minute and fixed on them. */
    public static void huntFrom(ZombifiedPiglin piglin, Player p) {
        prepare(piglin);
        piglin.setRemainingPersistentAngerTime(HellRules.ANGER_TICKS);
        piglin.setPersistentAngerTarget(p.getUUID());
        piglin.setTarget(p);
    }

    /** Hell piglins drop nothing unless a player killed them; one kill in 50 drops a Hell Gem in place of the loot (equipment stays). */
    @SubscribeEvent
    public static void drops(LivingDropsEvent e) {
        if (!(e.getEntity() instanceof ZombifiedPiglin piglin) || piglin.level().isClientSide || !active()) {
            return;
        }
        if (!(e.getSource().getEntity() instanceof Player)) {
            e.getDrops().clear();
            return;
        }
        if (HellRules.gemDrops(piglin.getRandom().nextInt(HellRules.GEM_ODDS))) {
            e.getDrops().removeIf(d -> d.getItem().is(Items.ROTTEN_FLESH) || d.getItem().is(Items.GOLD_NUGGET) || d.getItem().is(Items.GOLD_INGOT));
            e.getDrops().add(new ItemEntity(piglin.level(), piglin.getX(), piglin.getY(), piglin.getZ(), new ItemStack(NightmareItems.HELL_GEM.get())));
        }
    }

    /** Day of Reckoning: a player who holds a Hell Gem on day 100 or later. Checked every five seconds. */
    @SubscribeEvent
    public static void reckoning(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer sp) || sp.tickCount % 100 != 7 || !NightmareState.enabled()) {
            return;
        }
        boolean hasGem = sp.getInventory().contains(new ItemStack(NightmareItems.HELL_GEM.get()));
        if (HellRules.reckoningDue(hasGem, sp.serverLevel().getDayTime())) {
            BtcfAdvancementApi.fire(sp, "nm_survive_hell");
        }
    }
}
