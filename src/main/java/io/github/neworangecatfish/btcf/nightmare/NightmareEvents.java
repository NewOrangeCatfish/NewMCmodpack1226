package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import io.github.neworangecatfish.btcf.worldgen.SpawnCaps;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.nightmare.MobScaling;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraftforge.event.TickEvent;
import io.github.neworangecatfish.btcf.core.nightmare.MobScaling;
import io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode wiring (config {@code nightmare.enabled}, default off): night start, stage and Blood Moon refresh,
 * mob cap, stage-scaled stats for new mobs, dragon kill as a world milestone.
 * Ideas and numbers from Nightmare Mode by elmi2305 (MIT), written new for 1.20.1.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NightmareEvents {
    /** Vanilla BTW cap when Nightmare Mode is off or its cap has been taken back. */
    public static final int BASE_MONSTER_CAP = SpawnCaps.MONSTER_CAP;

    private NightmareEvents() {}

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent e) {
        MinecraftServer server = e.getServer();
        if (!NightmareState.enabled()) {
            return;
        }
        ServerLevel overworld = server.overworld();
        if (overworld.getGameTime() < 20 && overworld.getDayTime() < 1000) {
            startAtNight(overworld);
            startGrace(server);
        }
        if (overworld.getGameTime() < 4500 && !server.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)
                && overworld.getDayTime() < graceEnd(server)) {
            graceActive = true;
        }
        NightmareState.refresh(server);
        applyCap();
        setGoldenAppleStack(MobScaling.GOLDEN_APPLE_STACK);
        applyStackSizes(NightmareState.stage() == NightmareStage.POST_DRAGON);
    }

    /** Golden apples stack to 1 while a Nightmare world runs, 64 again when the server stops. */
    @SubscribeEvent
    public static void onServerStopped(net.minecraftforge.event.server.ServerStoppedEvent e) {
        setGoldenAppleStack(64);
        restoreStackSizes();
    }

    /** The stack size every item had before Nightmare Mode changed it, so it can be put back (the game keeps its items between worlds). */
    private static final java.util.Map<net.minecraft.world.item.Item, Integer> ORIGINAL_STACKS = new java.util.HashMap<>();

    /**
     * Nightmare Mode food and potion stacks (NMUtils.setItemStackSizes, MIT): food 16 before the Dragon, 32 after; potions half of that.
     * Only items of this mod and of the game itself are touched, other mods' food keeps its size. Clients on a remote server keep the
     * normal sizes (the game reads them from the item), the server decides what fits.
     */
    public static void applyStackSizes(boolean dragonDefeated) {
        int food = MobScaling.foodStack(dragonDefeated);
        for (net.minecraft.world.item.Item item : net.minecraftforge.registries.ForgeRegistries.ITEMS) {
            net.minecraft.resources.ResourceLocation id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item);
            if (id == null || !(id.getNamespace().equals("minecraft") || id.getNamespace().equals(io.github.neworangecatfish.btcf.BtcfInfo.MOD_ID))) {
                continue;
            }
            if (item == net.minecraft.world.item.Items.GOLDEN_APPLE || item == net.minecraft.world.item.Items.ENCHANTED_GOLDEN_APPLE) {
                continue; // golden apples have their own rule (stack of one), see setGoldenAppleStack
            }
            boolean potion = item == net.minecraft.world.item.Items.POTION;
            Integer original = ORIGINAL_STACKS.get(item);
            int current = original != null ? original : item.getMaxStackSize();
            if (potion || (item.isEdible() && MobScaling.foodStackApplies(current))) {
                ORIGINAL_STACKS.putIfAbsent(item, current);
                ((io.github.neworangecatfish.btcf.mixin.ItemAccessor) item).btcf$setMaxStackSize(potion ? MobScaling.potionStack(dragonDefeated) : food);
            }
        }
    }

    /** Puts every stack size Nightmare Mode changed back. */
    public static void restoreStackSizes() {
        for (var entry : ORIGINAL_STACKS.entrySet()) {
            ((io.github.neworangecatfish.btcf.mixin.ItemAccessor) entry.getKey()).btcf$setMaxStackSize(entry.getValue());
        }
        ORIGINAL_STACKS.clear();
    }

    public static void setGoldenAppleStack(int size) {
        io.github.neworangecatfish.btcf.mixin.ItemAccessor goldA = (io.github.neworangecatfish.btcf.mixin.ItemAccessor) net.minecraft.world.item.Items.GOLDEN_APPLE;
        io.github.neworangecatfish.btcf.mixin.ItemAccessor enchA = (io.github.neworangecatfish.btcf.mixin.ItemAccessor) net.minecraft.world.item.Items.ENCHANTED_GOLDEN_APPLE;
        goldA.btcf$setMaxStackSize(size);
        enchA.btcf$setMaxStackSize(size);
    }

    /** Perfect Start and Dark Stormy Night both begin on the morning of the second day instead of the first night. */
    private static boolean lateStart() {
        return NightmareState.perfectStart() || NightmareState.darkStormyNight();
    }

    /**
     * Nightmare Mode's weather (NM WorldMixin.updateWeather and EntityPlayerMixin.manageDarkStormyNight, MIT, new code). With
     * Dark Stormy Night on it always rains and thunders. Otherwise the sky stays dry until day time 140000 on a world without
     * cheats, so early bricks can dry.
     */
    public static void keepWeather(ServerLevel overworld, boolean commandsAllowed) {
        if (!NightmareState.enabled()) {
            return;
        }
        var data = overworld.getServer().getWorldData().overworldData();
        if (NightmareState.darkStormyNight()) {
            if (!data.isRaining() || !data.isThundering() || data.getRainTime() < 200 || data.getThunderTime() < 200) {
                overworld.setWeatherParameters(0, 2000, true, true);
            }
        } else if (data.isRaining() && !NightmareRules.rainAllowed(false, commandsAllowed, overworld.getDayTime())) {
            overworld.setWeatherParameters(12000, 0, false, false);
        }
    }

    @SubscribeEvent
    public static void onOverworldTick(TickEvent.LevelTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.level instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            keepWeather(level, level.getServer().getWorldData().getAllowCommands());
        }
    }

    /** A new Nightmare world starts at night. */
    public static void startAtNight(ServerLevel overworld) {
        overworld.setDayTime(NightmareRules.startTime(lateStart()));
    }

    /** A new world also has no mob spawning until the grace period is over. */
    public static void startGrace(MinecraftServer server) {
        server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, server);
        graceActive = true;
    }

    /** True while a new Nightmare world is in its spawn-free grace period (set at world start, cleared when mob spawning returns). */
    public static volatile boolean graceActive;

    private static long graceEnd(net.minecraft.server.MinecraftServer server) {
        boolean hostile = io.github.neworangecatfish.btcf.difficulty.DifficultyData.current(server).id().startsWith("btw:hostile");
        return NightmareRules.graceEnd(lateStart(), BtcfConfig.nightmareBloodmare(), hostile);
    }

    /** Turns mob spawning back on once the grace period is over. Returns true if it did. */
    public static boolean endGraceIfDue(MinecraftServer server) {
        if (!graceActive) {
            return false;
        }
        ServerLevel overworld = server.overworld();
        if (overworld.getDayTime() < graceEnd(server)) {
            return false;
        }
        server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(true, server);
        graceActive = false;
        return true;
    }

    /** Perfect Start and Extra Armor: each new player gets the start kit once. */
    @SubscribeEvent
    public static void onFirstLogin(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity().level().isClientSide || !NightmareState.enabled()) {
            return;
        }
        giveStartKit(e.getEntity());
        applyNoHit(e.getEntity());
    }

    /** NoHit challenge: the player has half a heart. */
    public static void applyNoHit(net.minecraft.world.entity.player.Player player) {
        if (NightmareState.enabled() && NightmareState.noHit()) {
            var attr = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
            if (attr != null) {
                attr.setBaseValue(NightmareRules.NO_HIT_MAX_HEALTH);
                player.setHealth((float) NightmareRules.NO_HIT_MAX_HEALTH);
            }
        }
    }

    @SubscribeEvent
    public static void onRespawnNoHit(net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent e) {
        if (!e.getEntity().level().isClientSide) {
            applyNoHit(e.getEntity());
        }
    }

    /** Before the hardmode a huge brown mushroom cap gives nothing (it still breaks): the brown mushroom is a hardmode item. */
    @SubscribeEvent
    public static void brownCapBroken(net.minecraftforge.event.level.BlockEvent.BreakEvent e) {
        if (!NightmareState.enabled() || !(e.getLevel() instanceof ServerLevel level) || e.getPlayer().isCreative()
                || !e.getState().is(net.minecraft.world.level.block.Blocks.BROWN_MUSHROOM_BLOCK)
                || NightmareRules.brownCapDrops(NightmareState.stage())) {
            return;
        }
        e.setCanceled(true);
        level.destroyBlock(e.getPos(), false, e.getPlayer());
    }

    public static boolean giveStartKit(net.minecraft.world.entity.player.Player player) {
        var data = player.getPersistentData();
        if (data.getBoolean("btcf_nm_kit")) {
            return false;
        }
        data.putBoolean("btcf_nm_kit", true);
        if (NightmareState.perfectStart()) {
            give(player, "btcf:oven", 1);
            give(player, "minecraft:stone_axe", 1);
            give(player, "btcf:tangled_web", 1);
            give(player, "btcf:loose_dirt_slab", 16);
            give(player, "btcf:stone", 8);
            // 6 shanks of food: Nightmare Mode FoodStatsMixin starts a Perfect Start player at 36 of 60 food points (vanilla scale 12)
            player.getFoodData().setFoodLevel(NightmareRules.PERFECT_START_FOOD_POINTS / 3);
        }
        if (NightmareToggles.cancer()) {
            give(player, "btcf:nm_creeper_oyster_stew", 1);
            give(player, "btcf:bedroll", 64);
        }
        if (NightmareState.extraArmor()) {
            give(player, "minecraft:leather_boots", 1);
            give(player, "btcf:wool_leggings", 1);
            give(player, "btcf:wool_chest", 1);
            give(player, "btcf:wool_helmet", 1);
        }
        return true;
    }

    private static void give(net.minecraft.world.entity.player.Player player, String id, int count) {
        var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(id));
        if (item != null && item != net.minecraft.world.item.Items.AIR) {
            player.getInventory().add(new net.minecraft.world.item.ItemStack(item, count));
        }
    }

    /** A death explosion waiting for the tick after the player's items were dropped. */
    private record Pending(ServerLevel level, double x, double y, double z, long dueTick) {}

    private static final List<Pending> PENDING = new ArrayList<>();

    /** Forgets the queued death explosions (the server stopped). */
    public static void clearPending() {
        synchronized (PENDING) {
            PENDING.clear();
        }
    }

    public static int pendingCount() {
        synchronized (PENDING) {
            return PENDING.size();
        }
    }

    /** Runs every queued death explosion that is due at {@code nowTick}. */
    public static void runPending(long nowTick) {
        List<Pending> due = new ArrayList<>();
        synchronized (PENDING) {
            PENDING.removeIf(p -> {
                if (p.dueTick() <= nowTick) {
                    due.add(p);
                    return true;
                }
                return false;
            });
        }
        for (Pending p : due) {
            p.level().explode(null, p.x(), p.y(), p.z(), 3.0F, true, Level.ExplosionInteraction.TNT);
        }
    }

    /**
     * Nightmare Mode death rule: lightning at the spot, and one tick later (after the items have dropped) an explosion of
     * power 3 with fire, which destroys the dropped items.
     */
    public static void smite(ServerPlayer player) {
        smite(player.serverLevel(), player.getX(), player.getY(), player.getZ());
    }

    public static void smite(ServerLevel level, double x, double y, double z) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(x, y - 0.5, z);
            level.addFreshEntity(bolt);
        }
        if (BtcfConfig.nightmareDeathExplosion()) {
            synchronized (PENDING) {
                PENDING.add(new Pending(level, x, y, z, level.getServer().getTickCount() + 1));
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && NightmareState.enabled()) {
            smite(p);
        }
    }

    /** A zombie the sun would kill always gets up as a skeleton (owner playtest 2: zombies just died; NM only does it half the time). */
    @SubscribeEvent
    public static void onZombieSunDeath(LivingHurtEvent e) {
        if (NightmareState.enabled() && e.getEntity() instanceof net.minecraft.world.entity.monster.Zombie zombie
                && zombie.level() instanceof ServerLevel level
                && NightmareMobs.sunConvertible(zombie, e.getSource(), e.getAmount())) {
            e.setCanceled(true);
            NightmareMobs.sunConvert(zombie, level, NightmareState.stage().progress());
        }
    }

    /** Creepers take a fifth of explosion damage. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (NightmareState.enabled() && e.getEntity() instanceof Creeper && e.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
            e.setAmount((float) (e.getAmount() * MobScaling.CREEPER_EXPLOSION_DAMAGE_FACTOR));
        }
    }

    /** Creepers cannot drown on a Blood Moon; fire primes a creeper outside the Nether (not on a Blood Moon, not fire resistant). */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent e) {
        if (!NightmareState.enabled() || !(e.getEntity() instanceof Creeper creeper) || creeper.level().isClientSide) {
            return;
        }
        if (NightmareState.bloodMoon() && e.getSource().is(DamageTypes.DROWN)) {
            e.setCanceled(true);
        } else if (e.getSource().is(DamageTypeTags.IS_FIRE) && creeper.level().dimension() != Level.NETHER
                && !NightmareState.bloodMoon() && !creeper.hasEffect(MobEffects.FIRE_RESISTANCE) && !NightmareMobs.isEclipsed(creeper)) {
            creeper.ignite();
        }
    }

    /** Shears set a creeper off at once: power 3, charged 8, times 1.25 on a Blood Moon; the creeper is gone unless eclipsed. */
    @SubscribeEvent
    public static void onShearCreeper(PlayerInteractEvent.EntityInteract e) {
        if (NightmareState.enabled() && e.getTarget() instanceof Creeper creeper && !e.getLevel().isClientSide
                && e.getItemStack().getItem() instanceof ShearsItem) {
            shearExplode(creeper);
            e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
            e.setCanceled(true);
        }
    }

    public static void shearExplode(Creeper creeper) {
        boolean grief = creeper.level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING);
        creeper.level().explode(creeper, creeper.getX(), creeper.getEyeY(), creeper.getZ(),
                (float) MobScaling.shearedCreeperPower(creeper.isPowered(), NightmareState.bloodMoon()),
                grief ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
        if (!NightmareMobs.isEclipsed(creeper)) {
            creeper.discard();
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.getServer() == null) {
            return;
        }
        runPending(e.getServer().getTickCount());
        if (e.getServer().getTickCount() % 32 != 0) {
            return;
        }
        if (NightmareState.enabled()) {
            endGraceIfDue(e.getServer());
        }
        keepWorldRules(e.getServer());
    }

    /**
     * The mob cap (Nightmare switch and events) and the stack sizes (switch and stage) are kept up to date, also when the
     * switch is turned while the server runs. Public for the GameTests.
     */
    public static void keepWorldRules(MinecraftServer server) {
        if (!NightmareState.enabled()) {
            if (MobCategory.MONSTER.getMaxInstancesPerChunk() != BASE_MONSTER_CAP) {
                applyCapValue(BASE_MONSTER_CAP);
            }
            if (!ORIGINAL_STACKS.isEmpty()) {
                restoreStackSizes();
                setGoldenAppleStack(64);
            }
            return;
        }
        // No remembered stacks means Nightmare has only just been switched on: apply even without a new stage.
        boolean newStage = NightmareState.refresh(server);
        applyCap(); // a Blood Moon or an eclipse starts and ends without a new stage
        if (newStage || ORIGINAL_STACKS.isEmpty()) {
            setGoldenAppleStack(MobScaling.GOLDEN_APPLE_STACK);
            applyStackSizes(NightmareState.stage() == NightmareStage.POST_DRAGON);
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide || !(e.getEntity() instanceof LivingEntity mob) || !NightmareState.enabled()) {
            return;
        }
        // the flower zombie has its own tricks instead of the lunge
        if (mob instanceof net.minecraft.world.entity.monster.Zombie z && !(mob instanceof io.github.neworangecatfish.btcf.mob.ShadowZombie)
                && !(mob instanceof io.github.neworangecatfish.btcf.underworld.mob.FlowerZombie)) {
            z.goalSelector.addGoal(3, new LungeGoal(z));
        }
        if (mob instanceof net.minecraft.world.entity.monster.Spider spider) {
            spider.targetSelector.addGoal(4, new SpiderChickenGoal(spider));
        }
        if (e.loadedFromDisk()) {
            return;
        }
        if (SkeletonVariants.isConverted(mob)) {
            // a skeleton a zombie turned into keeps its variant: no wither swap, no new roll
            NightmareMobs.apply(mob, NightmareState.stage().progress(), NightmareState.bloodMoon());
            SkeletonVariants.applyStats((net.minecraft.world.entity.monster.Skeleton) mob, SkeletonVariants.of(mob), NightmareState.stage().progress());
            return;
        }
        boolean fireSkeleton = false;
        // the Underworld ritual counts the mobs it spawned: they keep their kind (a swapped one would leave the count)
        boolean swaps = NightmareState.witherSwapEnabled
                && !io.github.neworangecatfish.btcf.underworld.PortalCoreBlockEntity.isWaveMob(mob);
        if (swaps && mob.getType() == EntityType.SKELETON && e.getLevel() instanceof ServerLevel nether
                && nether.dimension() == net.minecraft.world.level.Level.NETHER && NightmareState.bloodMoon()) {
            // the Blood Moon Skeleton of the Nether: 3 in 4 wither skeleton, 1 in 4 Fire Skeleton
            if (io.github.neworangecatfish.btcf.core.nightmare.MobScaling.bloodMoonNetherSkeletonIsFire(mob.getRandom().nextInt(4))) {
                fireSkeleton = true;
            } else {
                e.setCanceled(true);
                NightmareMobs.replaceWithWitherSkeleton((net.minecraft.world.entity.monster.Skeleton) mob, nether);
                return;
            }
        }
        if (swaps && mob.getType() == EntityType.SKELETON && e.getLevel() instanceof ServerLevel sl
                && (NightmareMobs.shouldBeWitherSkeleton(mob.getRandom(), NightmareState.stage().progress(), NightmareState.bloodMoon())
                    || NightmareState.undergroundWitherEnabled && NightmareMobs.shouldBeUndergroundWither(mob.getRandom(), NightmareState.stage().progress(), mob.getY(),
                        sl.dimension() == net.minecraft.world.level.Level.OVERWORLD))) {
            e.setCanceled(true);
            NightmareMobs.replaceWithWitherSkeleton((net.minecraft.world.entity.monster.Skeleton) mob, sl);
            return;
        }
        if (swaps && mob.getType() == EntityType.SPIDER && e.getLevel() instanceof ServerLevel sl
                && SpiderRules.shouldBeJungleSpider(mob.getRandom(), NightmareState.stage().progress())
                // a repellent beacon also stops a spider from turning into one
                && !io.github.neworangecatfish.btcf.endgame.beacon.BeaconEffects.jungleSpiderRepelled(sl, mob.blockPosition())) {
            e.setCanceled(true);
            SpiderRules.replaceWithJungleSpider((net.minecraft.world.entity.monster.Spider) mob, sl);
            return;
        }
        SkeletonVariant variant = SkeletonVariant.NONE;
        if (mob.getType() == EntityType.SKELETON && NightmareState.skeletonVariantsEnabled) {
            net.minecraft.world.entity.monster.Skeleton skeleton = (net.minecraft.world.entity.monster.Skeleton) mob;
            if (NightmareState.eclipse() && e.getLevel() instanceof ServerLevel day
                    && day.dimension() == net.minecraft.world.level.Level.OVERWORLD) {
                // in an eclipse each of six kinds is equally likely, whatever the stage
                int roll = mob.getRandom().nextInt(6);
                if (roll == 1 && swaps) {
                    e.setCanceled(true);
                    NightmareMobs.replaceWithWitherSkeleton(skeleton, day);
                    return;
                }
                variant = SkeletonVariants.eclipseVariant(roll);
                SkeletonVariants.set(mob, variant);
            } else {
                variant = SkeletonVariants.assign(skeleton, NightmareState.stage().progress(), NightmareState.bloodMoon());
            }
        }
        if (fireSkeleton) {
            variant = SkeletonVariant.FIRE;
            SkeletonVariants.set(mob, variant);
        }
        NightmareMobs.apply(mob, NightmareState.stage().progress(), NightmareState.bloodMoon());
        if (mob.getType() == EntityType.ZOMBIE && mob instanceof net.minecraft.world.entity.monster.Zombie baby
                && io.github.neworangecatfish.btcf.core.nightmare.ToggleRules.babyZombie(NightmareState.moreVariants(), mob.getRandom().nextInt(32))) {
            baby.setBaby(true);
        }
        if (mob.getType() == EntityType.ZOMBIE && mob instanceof net.minecraft.world.entity.monster.Zombie zv
                && e.getLevel() instanceof ServerLevel zl && NightmareState.zombieVariants() && ZombieVariants.onSpawn(zv, zl)) {
            e.setCanceled(true); // swapped for a Shadow Zombie
            return;
        }
        if (variant != SkeletonVariant.NONE) {
            SkeletonVariants.applyStats((net.minecraft.world.entity.monster.Skeleton) mob, variant, NightmareState.stage().progress());
        }
        if (mob instanceof Mob m) {
            NightmareMobs.applyXp(m, NightmareState.stage().progress(), NightmareState.bloodMoon());
        }
    }

    @SubscribeEvent
    public static void onLivingTick(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof net.minecraft.world.entity.monster.ZombifiedPiglin piglin) || piglin.level().isClientSide
                || (piglin.tickCount + piglin.getId()) % 20 != 0 || !NightmareState.enabled()) {
            return;
        }
        boolean bm = NightmareState.bloodMoon();
        net.minecraft.world.entity.player.Player nearest = piglin.level().getNearestPlayer(piglin,
                NightmareState.hell() ? 50.0 : bm ? 30.0 : 11.0);
        if (nearest != null) {
            NightmareMobs.pigmanConsider(piglin, nearest, bm);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof EnderDragon && !e.getEntity().level().isClientSide && e.getEntity().getServer() != null) {
            markDragonDefeated(e.getEntity().getServer());
        }
    }

    /** The dragon kill is stored whether or not Nightmare Mode is on, so switching it on later sees it. */
    public static void markDragonDefeated(MinecraftServer server) {
        WorldProgressData w = WorldProgressData.get(server);
        if (!w.dragonDefeated) {
            w.dragonDefeated = true;
            w.setDirty();
        }
        io.github.neworangecatfish.btcf.worldgen_gate.DragonGate.markDefeated();
    }

    public static boolean applyCap() {
        return applyCapValue(NightmareRules.mobCap(NightmareState.bloodMoon(), NightmareState.eclipse()));
    }

    private static boolean applyCapValue(int wanted) {
        return SpawnCaps.setMax(MobCategory.MONSTER, MobCategory.MONSTER.getMaxInstancesPerChunk(), wanted);
    }
}
