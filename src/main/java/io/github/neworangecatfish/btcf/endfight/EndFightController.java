package io.github.neworangecatfish.btcf.endfight;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.endfight.Element;
import io.github.neworangecatfish.btcf.core.endfight.EndFightMachine;
import io.github.neworangecatfish.btcf.core.endfight.EndFightMachine.Command;
import io.github.neworangecatfish.btcf.core.endfight.EndFightPhase;
import io.github.neworangecatfish.btcf.core.endfight.TrialRewards;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The Elemental Trial (docs/END_FIGHT.md): before the Ender Dragon, fire, ice and lightning dragons of Ice and Fire fight
 * the players at once. Ice and Fire is reached by registry id only (no compile dependency); without it the trial is not
 * available and vanilla's dragon spawns as usual. The state machine is {@link EndFightMachine}; this class does the work.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class EndFightController {
    /** Persistent-data key on a trial dragon: the {@link Element} name. */
    public static final String TAG = "btcf_trial_element";
    /** Scoreboard tag on every trial dragon: {@code /kill @e[tag=btcf_trial]}. */
    public static final String KILL_TAG = "btcf_trial";
    private static final double CRYSTAL_RANGE = 32;
    private static final int CRYSTAL_HEAL_PER_STEP = 2; // vanilla: 1 HP per 10 ticks while a crystal is in range; a step is 20 ticks
    private static final java.util.UUID HEALTH_MODIFIER = UUID.fromString("5b3f7f64-0b0e-4a43-9d6e-3a9a0e1c1001");
    /** Ice and Fire stage 5 starts at age day 100; 125 days is the middle of the stage (ran: 500 max health). */
    private static final int STAGE_FIVE_AGE_TICKS = 125 * 24000;
    private static final double RING_RADIUS = 40;
    private static final double RING_MIN_Y = 70;
    private static final double RING_MAX_Y = 120;
    private static final double LEASH_RADIUS = 160;

    private static volatile Boolean forcedEnabled;
    private static volatile Function<Element, ResourceLocation> roster =
            e -> new ResourceLocation("iceandfire", e.entityPath());
    private static io.github.neworangecatfish.btcf.core.endfight.AttackScheduler scheduler =
            new io.github.neworangecatfish.btcf.core.endfight.AttackScheduler(b -> java.util.concurrent.ThreadLocalRandom.current().nextInt(b));
    private static final Map<Element, ServerBossEvent> BARS = new EnumMap<>(Element.class);
    /** Steps in a row for which an element had no tracked dragon (a spawn that did not take is retried). */
    private static final Map<Element, Integer> MISSING = new EnumMap<>(Element.class);
    private static int emperorMissing;
    /** Steps in a row for which an element's dragon was out of the players' reach. */
    private static final Map<Element, Integer> LOST = new EnumMap<>(Element.class);
    /** Ticks between two looks for a falling dragon: one falls up to 2 blocks a tick. */
    private static final int CATCH_EVERY = 5;
    /** Tests switch the extra crystal towers off so that they do not build pillars in the shared End. */
    private static volatile boolean towersEnabled = true;
    /** Who is paid for a kill: the players in the End. Tests put their own player here. */
    private static volatile Function<ServerLevel, List<? extends Player>> audience = ServerLevel::players;

    private EndFightController() {}

    // ---- availability and test hooks ----

    public static boolean enabled() {
        Boolean f = forcedEnabled;
        return f != null ? f : BtcfConfig.endfightElementalTrial();
    }

    /** The trial is on and the mod that provides all three dragons is loaded. */
    public static boolean available() {
        if (!enabled()) {
            return false;
        }
        for (Element e : Element.values()) {
            if (!ForgeRegistries.ENTITY_TYPES.containsKey(roster.apply(e))) {
                return false;
            }
        }
        return true;
    }

    public static void forceEnabled(Boolean v) {
        forcedEnabled = v;
    }

    public static void enableTowers(boolean v) {
        towersEnabled = v;
    }

    public static void useAudience(Function<ServerLevel, List<? extends Player>> a) {
        audience = a;
    }

    public static void resetAudience() {
        audience = ServerLevel::players;
    }

    /** The boss bars belong to one server run: a world left and another joined in the same game must not reuse them. */
    @SubscribeEvent
    public static void onServerStopped(net.minecraftforge.event.server.ServerStoppedEvent e) {
        BARS.values().forEach(ServerBossEvent::removeAllPlayers);
        BARS.clear();
        MISSING.clear();
        emperorMissing = 0;
        resetAttacks(); // an attack still in its telegraph holds the closed world, and would go off in the next one
    }

    /** Tests replace the dragons by cheap stand-in entities. */
    public static void useRoster(Function<Element, ResourceLocation> r) {
        roster = r;
    }

    public static void resetRoster() {
        roster = e -> new ResourceLocation("iceandfire", e.entityPath());
    }

    // ---- events ----

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.getServer() == null) {
            return;
        }
        int tick = e.getServer().getTickCount();
        ServerLevel end = e.getServer().getLevel(Level.END);
        if (end == null) {
            return;
        }
        if (tick % CATCH_EVERY == 0) {
            catchFalling(end);
        }
        if (tick % EndFightMachine.STEP == 0) {
            step(end, end.players());
        }
    }

    /** Stops trial dragons falling into the void ({@link DragonReturn}). Public for the GameTests. */
    public static void catchFalling(ServerLevel end) {
        EndFightData data = EndFightData.get(end.getServer());
        if (!available() || data.machine().phase() != EndFightPhase.ELEMENTAL) {
            return;
        }
        for (Element el : Element.values()) {
            Entity living = livingTrialDragon(end, data, el);
            if (living != null) {
                DragonReturn.catchFall(end, living);
            }
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        Entity dead = e.getEntity();
        if (dead.level().isClientSide || !(dead.level() instanceof ServerLevel level) || level.getServer() == null) {
            return;
        }
        if (dead instanceof EnderDragon) {
            EndFightData data = EndFightData.get(level.getServer());
            if (data.machine().phase() != EndFightPhase.DONE) {
                data.machine().emperorKilled();
                data.setDirty();
            }
            return;
        }
        registerKill(level, dead);
    }

    /**
     * {@code /kill} removes a mob with reason KILLED without a death event (ran: the three real dragons were gone and the
     * trial stayed in ELEMENTAL), so a tracked trial dragon that leaves the level that way counts as killed too.
     */
    @SubscribeEvent
    public static void onLeave(net.minecraftforge.event.entity.EntityLeaveLevelEvent e) {
        if (e.getLevel().isClientSide() || !(e.getLevel() instanceof ServerLevel level) || level.getServer() == null) {
            return;
        }
        if (e.getEntity().getRemovalReason() != Entity.RemovalReason.KILLED) {
            return;
        }
        if (e.getEntity() instanceof EnderDragon) {
            EndFightData data = EndFightData.get(level.getServer());
            if (data.machine().phase() == EndFightPhase.EMPEROR) {
                data.machine().emperorKilled();
                data.setDirty();
            }
            return;
        }
        registerKill(level, e.getEntity());
    }

    /** Counts a trial dragon once: it must still be the tracked one. */
    private static void registerKill(ServerLevel level, Entity dead) {
        Element el = elementOf(dead);
        if (el == null) {
            return;
        }
        EndFightData data = EndFightData.get(level.getServer());
        if (!dead.getUUID().equals(data.dragons().get(el))) {
            return;
        }
        Command c = data.machine().killed(el);
        data.dragons().remove(el);
        removeBar(el);
        data.setDirty();
        reward(level, data, el);
        if (io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled()) {
            // Nightmare Mode: a dragon's death turns the Endermen around it into Shadow Zombies ("Ender zombies"), and none spawn after it.
            io.github.neworangecatfish.btcf.nightmare.EndRules.convertEndermen(level, dead.position());
        }
        if (c != null) {
            run(level, data, c, List.of());
        }
    }

    /**
     * XP for this dragon, shared by the players in the End and dropped on each of them (a dragon often dies over the void),
     * once per element per world. The last of the three also earns the advancement.
     */
    private static void reward(ServerLevel level, EndFightData data, Element el) {
        List<? extends Player> players = audience.apply(level).stream().filter(p -> p.isAlive() && !p.isSpectator()).toList();
        if (players.isEmpty()) {
            return;
        }
        if (!data.xpPaid(el)) {
            data.setXpPaid(el);
            int share = TrialRewards.share(players.size());
            for (Player p : players) {
                p.level().addFreshEntity(new ExperienceOrb(p.level(), p.getX(), p.getY(), p.getZ(), share));
            }
        }
        if (data.machine().killedMask() == Element.ALL) {
            for (Player p : players) {
                if (p instanceof ServerPlayer sp) {
                    BtcfAdvancementApi.fire(sp, "elemental_trio_slain");
                }
            }
        }
    }

    /** Ice and Fire's own experience would come on top of ours. */
    @SubscribeEvent
    public static void noOwnXp(LivingExperienceDropEvent e) {
        if (elementOf(e.getEntity()) != null) {
            e.setCanceled(true);
        }
    }

    /** The three dragons share one side: Ice and Fire lists the Ender Dragon, and each other, as targets (ran: they lost HP to each other). */
    @SubscribeEvent
    public static void noInfighting(net.minecraftforge.event.entity.living.LivingChangeTargetEvent e) {
        if (e.getNewTarget() != null && elementOf(e.getEntity()) != null && elementOf(e.getNewTarget()) != null) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void noFriendlyFire(net.minecraftforge.event.entity.living.LivingAttackEvent e) {
        if (elementOf(e.getEntity()) == null) {
            return;
        }
        Entity by = e.getSource().getEntity();
        Entity direct = e.getSource().getDirectEntity();
        if ((by != null && elementOf(by) != null) || (direct != null && elementOf(direct) != null)) {
            e.setCanceled(true);
        }
    }

    /** A trial dragon that was in an unloaded chunk during a reset (or from an older trial) must not come back. */
    @SubscribeEvent
    public static void onJoin(net.minecraftforge.event.entity.EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide() || !e.loadedFromDisk() || !(e.getLevel() instanceof ServerLevel level) || level.getServer() == null) {
            return;
        }
        Element el = elementOf(e.getEntity());
        if (el == null) {
            return;
        }
        EndFightData data = EndFightData.get(level.getServer());
        if (!e.getEntity().getUUID().equals(data.dragons().get(el))) {
            if (adoptable(data, el) && e.getEntity().isAlive()) {
                data.dragons().put(el, e.getEntity().getUUID());
                data.setDirty();
            } else {
                e.setCanceled(true);
            }
        }
    }

    /** A trial dragon of this element is wanted: the trial runs, the element is alive and nothing is tracked for it. */
    private static boolean adoptable(EndFightData data, Element el) {
        return data.machine().phase() == EndFightPhase.ELEMENTAL && !data.machine().isDead(el) && !data.dragons().containsKey(el);
    }

    /**
     * A dragon added into a chunk that does not tick yet is hidden from {@code getEntity} for a while (ran: the first trial
     * of a player who just arrived through the portal had dragons nobody tracked: no boss bars, no kills counted, no Ender
     * Dragon). So a freshly added trial dragon is tracked by its join event, not by a lookup.
     */
    @SubscribeEvent
    public static void onFreshJoin(net.minecraftforge.event.entity.EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide() || e.loadedFromDisk() || !(e.getLevel() instanceof ServerLevel level) || level.getServer() == null) {
            return;
        }
        Element el = elementOf(e.getEntity());
        if (el == null) {
            return;
        }
        EndFightData data = EndFightData.get(level.getServer());
        if (adoptable(data, el)) {
            data.dragons().put(el, e.getEntity().getUUID());
            data.setDirty();
        }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent e) {
        if (elementOf(e.getEntity()) != null && !BtcfConfig.endfightKeepDragonLoot()) {
            e.setCanceled(true);
        }
    }

    public static Element elementOf(Entity entity) {
        CompoundTag data = entity.getPersistentData();
        return data.contains(TAG) ? Element.byName(data.getString(TAG)) : null;
    }

    // ---- the step ----

    /** One step (every 20 ticks) for the End level. Public for the GameTests. */
    public static void step(ServerLevel end, List<? extends Player> players) {
        MinecraftServer server = end.getServer();
        EndFightData data = EndFightData.get(server);
        if (!data.checkedLegacy()) {
            data.setCheckedLegacy(true);
            boolean killedBefore = WorldProgressData.get(server).dragonDefeated
                    || (end.getDragonFight() != null && end.getDragonFight().hasPreviouslyKilledDragon());
            if (killedBefore) {
                data.machine().markDone();
                data.setDirty();
            }
        }
        boolean available = available();
        List<Command> commands = data.machine().tick(available, players.size());
        if (!commands.isEmpty()) {
            data.setDirty();
        }
        for (Command c : commands) {
            run(end, data, c, players);
        }
        if (!players.isEmpty() && data.machine().phase() != EndFightPhase.DONE) {
            ensureTowers(end, data);
        }
        if (available && data.machine().phase() == EndFightPhase.ELEMENTAL) {
            for (Player p : players) {
                if (fights(p)) {
                    data.join(p.getUUID());
                }
            }
            adoptOrRespawn(end, data, players);
            reapDead(end, data);
            drive(end, data, players);
            attacks(end, data, players);
        } else if (data.machine().phase() == EndFightPhase.EMPEROR && !players.isEmpty()) {
            keepEmperor(end, players);
        } else if (ElementalAttacks.pendingCount() > 0) {
            ElementalAttacks.clear();
        }
    }

    private static void run(ServerLevel end, EndFightData data, Command c, List<? extends Player> players) {
        switch (c) {
            case SPAWN_MISSING -> {
                resetAttacks();
                for (Element el : Element.values()) {
                    if (!data.machine().isDead(el) && livingTrialDragon(end, data, el) == null) {
                        Entity spawned = spawn(end, el, centerOf(players));
                        if (spawned != null) {
                            data.dragons().put(el, spawned.getUUID());
                        }
                    }
                }
                tell(end, "btcf.endfight.awake");
                end.playSound(null, 0, 100, 0, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 8.0F, 0.8F);
            }
            case START_INTERLUDE -> {
                tell(end, "btcf.endfight.interlude");
                end.playSound(null, 0, 100, 0, SoundEvents.ENDER_DRAGON_DEATH, SoundSource.HOSTILE, 8.0F, 1.0F);
                clearBeams(end);
            }
            case RELEASE_EMPEROR -> {
                tell(end, "btcf.endfight.emperor");
                ensureTowers(end, EndFightData.get(end.getServer()));
                EndFightGate.releaseEmperor(end);
            }
            case RESET_TRIAL -> {
                for (Element el : Element.values()) {
                    Entity living = livingTrialDragon(end, data, el);
                    if (living != null) {
                        living.discard();
                    }
                    removeBar(el);
                }
                data.dragons().clear();
                data.clearFighters();
                clearBeams(end);
                resetAttacks();
            }
        }
    }

    private static Entity livingTrialDragon(ServerLevel end, EndFightData data, Element el) {
        UUID id = data.dragons().get(el);
        Entity e = id == null ? null : end.getEntity(id);
        return e != null && e.isAlive() ? e : null;
    }

    /** Keep the dragons on the players, inside the arena and on a boss bar. */
    private static void drive(ServerLevel end, EndFightData data, List<? extends Player> players) {
        for (Element el : Element.values()) {
            Entity living = livingTrialDragon(end, data, el);
            if (living == null) {
                removeBar(el);
                continue;
            }
            if (living instanceof Mob mob) {
                Player nearest = nearest(players, mob);
                if (nearest != null && mob.getTarget() != nearest) {
                    mob.setTarget(nearest);
                }
                if (mob.position().horizontalDistanceSqr() > LEASH_RADIUS * LEASH_RADIUS) {
                    bringBack(end, el, mob, players);
                }
            }
            keepReachable(end, el, living, players);
            if (living instanceof LivingEntity l) {
                healFromCrystals(end, l, data.fighterCount());
                ServerBossEvent bar = BARS.computeIfAbsent(el, EndFightController::newBar);
                bar.setProgress(Math.max(0f, Math.min(1f, l.getHealth() / l.getMaxHealth())));
                for (Player p : players) {
                    if (p instanceof ServerPlayer sp) {
                        bar.addPlayer(sp);
                    }
                }
                for (ServerPlayer sp : List.copyOf(bar.getPlayers())) {
                    if (!players.contains(sp)) {
                        bar.removePlayer(sp);
                    }
                }
            }
        }
    }

    /** A dragon under the island that nobody can see comes back to the players. */
    private static void keepReachable(ServerLevel end, Element el, Entity dragon, List<? extends Player> players) {
        if (players.isEmpty()) {
            return;
        }
        if (!DragonReturn.outOfReach(end, dragon, players)) {
            LOST.remove(el);
            return;
        }
        if (LOST.merge(el, 1, Integer::sum) >= DragonReturn.LOST_STEPS || dragon.getY() < DragonReturn.VOID_Y) {
            bringBack(end, el, dragon, players);
        }
    }

    private static void bringBack(ServerLevel end, Element el, Entity dragon, List<? extends Player> players) {
        LOST.remove(el);
        Vec3 p = freePoint(end, el, centerOf(players));
        dragon.teleportTo(p.x, p.y, p.z);
        dragon.setDeltaMovement(Vec3.ZERO);
        DragonReturn.takeWing(dragon);
    }

    /** Starts new attacks from the scheduler and runs the pending ones. Called once per step while the trial is on. */
    private static void attacks(ServerLevel end, EndFightData data, List<? extends Player> players) {
        ElementalAttacks.tickPending();
        int alive = 0;
        for (Element el : Element.values()) {
            if (livingTrialDragon(end, data, el) != null) {
                alive |= el.bit();
            }
        }
        List<LivingEntity> targets = new ArrayList<>();
        for (Player p : players) {
            if (p.isAlive() && !p.isSpectator() && !(p instanceof ServerPlayer sp && sp.isCreative())) {
                targets.add(p);
            }
        }
        if (targets.isEmpty()) {
            return;
        }
        for (var start : scheduler.step(alive)) {
            List<Entity> sources = new ArrayList<>();
            if (start.source() == null) {
                for (Element el : Element.values()) {
                    Entity d = livingTrialDragon(end, data, el);
                    if (d != null) {
                        sources.add(d);
                    }
                }
            } else {
                Entity d = livingTrialDragon(end, data, start.source());
                if (d != null) {
                    sources.add(d);
                }
            }
            if (sources.isEmpty()) {
                continue;
            }
            Entity from = sources.get(0);
            LivingEntity target = targets.get(0);
            for (LivingEntity t : targets) {
                if (t.distanceToSqr(from) < target.distanceToSqr(from)) {
                    target = t;
                }
            }
            ElementalAttacks.begin(end, start.attack(), sources, target, targets);
        }
    }

    private static Player nearest(List<? extends Player> players, Entity from) {
        Player best = null;
        double bestD = Double.MAX_VALUE;
        for (Player p : players) {
            if (!p.isAlive() || p.isSpectator() || (p instanceof ServerPlayer sp && sp.isCreative())) {
                continue;
            }
            double d = from.distanceToSqr(p);
            if (d < bestD) {
                bestD = d;
                best = p;
            }
        }
        return best;
    }

    private static ServerBossEvent newBar(Element el) {
        BossEvent.BossBarColor color = switch (el) {
            case FIRE -> BossEvent.BossBarColor.RED;
            case ICE -> BossEvent.BossBarColor.BLUE;
            case LIGHTNING -> BossEvent.BossBarColor.YELLOW;
        };
        return new ServerBossEvent(Component.translatable("btcf.endfight.bar." + el.name().toLowerCase()), color,
                BossEvent.BossBarOverlay.PROGRESS);
    }

    private static void removeBar(Element el) {
        ServerBossEvent bar = BARS.remove(el);
        if (bar != null) {
            bar.removeAllPlayers();
        }
    }

    private static void tell(ServerLevel end, String key) {
        for (ServerPlayer p : end.players()) {
            p.sendSystemMessage(Component.translatable(key));
        }
    }

    // ---- spawning ----

    /**
     * A point of the spawn ring around {@code center}. The ring follows the players because the level only accepts
     * entities in chunks that tick, which is the area around a player (ran: ring points 55 blocks from the island
     * centre were lost when no player was near).
     */
    public static Vec3 ringPoint(Element el, Vec3 center) {
        double a = el.ordinal() * (2 * Math.PI / Element.values().length);
        double y = Math.max(RING_MIN_Y, Math.min(RING_MAX_Y, center.y + 30));
        return new Vec3(center.x + RING_RADIUS * Math.cos(a), y, center.z + RING_RADIUS * Math.sin(a));
    }

    /** End crystals heal a dragon like they heal the vanilla one: 1 HP per 10 ticks while one is within 32 blocks. */
    private static void healFromCrystals(ServerLevel end, LivingEntity dragon, int players) {
        net.minecraft.world.entity.boss.enderdragon.EndCrystal best = null;
        double bestD = Double.MAX_VALUE;
        for (var c : end.getEntitiesOfClass(net.minecraft.world.entity.boss.enderdragon.EndCrystal.class,
                dragon.getBoundingBox().inflate(CRYSTAL_RANGE))) {
            double d = c.distanceToSqr(dragon);
            if (c.isAlive() && !io.github.neworangecatfish.btcf.mea.DriedCrystal.isDried(c) && d < bestD) {
                bestD = d;
                best = c;
            }
        }
        if (best == null) {
            return;
        }
        best.setBeamTarget(dragon.blockPosition());
        if (dragon.getHealth() < dragon.getMaxHealth()) {
            dragon.heal((float) (CRYSTAL_HEAL_PER_STEP / toughness(players)));
        }
    }

    /** Crystal towers are wanted: the fight is on or Nightmare rules are (the towers help the dragons and the players). */
    private static boolean wantsTowers() {
        return towersEnabled && BtcfConfig.endfightExtraCrystals() > 0
                && (available() || BtcfConfig.endfightEmperorRules() || io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled());
    }

    /**
     * Nightmare Mode's End has about 20 crystals at random heights, each on its own tower (docs/NIGHTMARE_DATA.md). Once
     * a player is in the End, {@code endfight.extra-crystals} obsidian towers with a crystal on top are added to the 10
     * vanilla ones, two per step so that no tick pays for all of them.
     */
    private static void ensureTowers(ServerLevel end, EndFightData data) {
        int target = BtcfConfig.endfightExtraCrystals();
        if (!wantsTowers() || data.towersPlaced() >= target) {
            return;
        }
        int n = EndTowers.place(end, Math.min(2, target - data.towersPlaced())).size();
        if (n > 0) {
            data.setTowersPlaced(data.towersPlaced() + n);
        }
    }

    /** Public for the operator command: places the towers now, all at once. */
    public static int placeAllTowers(ServerLevel end) {
        EndFightData data = EndFightData.get(end.getServer());
        int target = BtcfConfig.endfightExtraCrystals();
        int placed = 0;
        for (int i = 0; i < 6 && data.towersPlaced() < target; i++) {
            int n = EndTowers.place(end, target - data.towersPlaced()).size();
            data.setTowersPlaced(data.towersPlaced() + n);
            placed += n;
            if (n == 0) {
                break;
            }
        }
        return placed;
    }

    /**
     * While the trial runs: a dragon that exists but is not tracked is taken over; an element with no dragon for three
     * steps in a row is spawned again (the first spawn can fail when its chunk is not ready).
     */
    private static void adoptOrRespawn(ServerLevel end, EndFightData data, List<? extends Player> players) {
        if (players.isEmpty()) {
            return;
        }
        for (Element el : Element.values()) {
            if (data.machine().isDead(el)) {
                MISSING.remove(el);
                continue;
            }
            if (data.dragons().containsKey(el)) {
                MISSING.remove(el);
                continue;
            }
            Entity found = null;
            for (Entity e : end.getAllEntities()) {
                if (elementOf(e) == el && e.isAlive()) {
                    found = e;
                    break;
                }
            }
            if (found != null) {
                data.dragons().put(el, found.getUUID());
                data.setDirty();
                MISSING.remove(el);
                continue;
            }
            int n = MISSING.merge(el, 1, Integer::sum);
            if (n >= 3) {
                MISSING.remove(el);
                Entity spawned = spawn(end, el, centerOf(players));
                if (spawned != null) {
                    data.dragons().put(el, spawned.getUUID());
                    data.setDirty();
                }
            }
        }
    }

    /** A tracked dragon that is still in the level but dead (a corpse, or a death event nobody saw) counts as killed. */
    private static void reapDead(ServerLevel end, EndFightData data) {
        for (Element el : Element.values()) {
            UUID id = data.dragons().get(el);
            Entity e = id == null ? null : end.getEntity(id);
            if (e instanceof LivingEntity l && (!l.isAlive() || l.getHealth() <= 0)) {
                registerKill(end, e);
            }
        }
    }

    /** The Ender Dragon was released but none exists for three steps in a row (never came, or was lost): release it again. */
    private static void keepEmperor(ServerLevel end, List<? extends Player> players) {
        if (!end.getDragons().isEmpty()) {
            emperorMissing = 0;
            return;
        }
        if (++emperorMissing >= 3) {
            emperorMissing = 0;
            EndFightGate.releaseEmperor(end);
        }
    }

    /** Fresh attack timers (a new trial, tests). */
    public static void resetAttacks() {
        scheduler = new io.github.neworangecatfish.btcf.core.endfight.AttackScheduler(b -> java.util.concurrent.ThreadLocalRandom.current().nextInt(b));
        ElementalAttacks.clear();
        LOST.clear();
    }

    /** Boss bars currently shown (tests). */
    public static int barCount() {
        return BARS.size();
    }

    /** Removes the trial boss bars (used by the operator command). */
    public static void clearBars() {
        for (Element el : Element.values()) {
            removeBar(el);
        }
    }

    /** Takes the crystal beams away once the dragons are gone. */
    private static void clearBeams(ServerLevel end) {
        for (var c : end.getEntities(EntityType.END_CRYSTAL, c -> c.getBeamTarget() != null)) {
            c.setBeamTarget(null);
        }
    }

    /**
     * A spawn point near {@link #ringPoint} whose surroundings are free of blocks. Tries other angles, radii and heights;
     * obsidian pillars reach y 103 at radius 42 (ran: a dragon spawned inside one and could not move).
     */
    public static Vec3 freePoint(ServerLevel end, Element el, Vec3 center) {
        double base = el.ordinal() * (2 * Math.PI / Element.values().length);
        double[] radii = {RING_RADIUS, RING_RADIUS + 15, RING_RADIUS - 12};
        double[] lifts = {30, 45, 60};
        // First pass wants a chunk that ticks entities (a dragon added to any other chunk is hidden for a while), second pass takes any free point.
        for (boolean ticking : new boolean[] {true, false}) {
            for (double lift : lifts) {
                for (double r : radii) {
                    for (int i = 0; i < 12; i++) {
                        double off = (i % 2 == 0 ? 1 : -1) * Math.toRadians(25.0 * ((i + 1) / 2));
                        double a = base + off;
                        double y = Math.max(RING_MIN_Y, Math.min(RING_MAX_Y + 30, center.y + lift));
                        Vec3 p = new Vec3(center.x + r * Math.cos(a), y, center.z + r * Math.sin(a));
                        net.minecraft.core.BlockPos bp = net.minecraft.core.BlockPos.containing(p);
                        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(p, p).inflate(5);
                        if (end.hasChunksAt(bp, bp) && (!ticking || end.isPositionEntityTicking(bp)) && end.noCollision(box)) {
                            return p;
                        }
                    }
                }
            }
        }
        Vec3 r = ringPoint(el, center);
        return new Vec3(r.x, RING_MAX_Y + 30, r.z);
    }

    /** Middle of the players, or the island centre when there are none. */
    public static Vec3 centerOf(List<? extends Player> players) {
        if (players.isEmpty()) {
            return new Vec3(0, 64, 0);
        }
        double x = 0, y = 0, z = 0;
        for (Player p : players) {
            x += p.getX();
            y += p.getY();
            z += p.getZ();
        }
        return new Vec3(x / players.size(), y / players.size(), z / players.size());
    }

    /**
     * Creates one trial dragon: stage 5, persistent, health scaled by config. Returns null if the type is missing. The number
     * of players is not in its health: see {@link #toughness}.
     */
    public static Entity spawn(ServerLevel end, Element el, Vec3 center) {
        ResourceLocation id = roster.apply(el);
        if (!ForgeRegistries.ENTITY_TYPES.containsKey(id)) {
            return null;
        }
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(id);
        Entity dragon = type.create(end);
        if (dragon == null) {
            return null;
        }
        CompoundTag tag = dragon.saveWithoutId(new CompoundTag());
        tag.putInt("AgeTicks", STAGE_FIVE_AGE_TICKS);
        tag.putBoolean("AgingDisabled", true);
        tag.putString("Variant", el.variant());
        dragon.load(tag);
        dragon.addTag(KILL_TAG);
        Vec3 p = freePoint(end, el, center);
        dragon.moveTo(p.x, p.y, p.z, (float) (el.ordinal() * 120.0), 0);
        dragon.getPersistentData().putString(TAG, el.name());
        if (!DragonReturn.groundBelow(end, dragon)) {
            DragonReturn.takeWing(dragon); // over the void it would fall under the island before it could take off
        }
        if (dragon instanceof Mob mob) {
            mob.setPersistenceRequired();
        }
        if (dragon instanceof LivingEntity living) {
            double factor = BtcfConfig.endfightHealthMultiplier();
            AttributeInstance hp = living.getAttribute(Attributes.MAX_HEALTH);
            if (hp != null && factor != 1.0) {
                hp.removeModifier(HEALTH_MODIFIER);
                hp.addPermanentModifier(new AttributeModifier(HEALTH_MODIFIER, "btcf_trial_health", factor - 1.0,
                        AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
            living.setHealth(living.getMaxHealth());
        }
        end.getChunkAt(net.minecraft.core.BlockPos.containing(p.x, p.y, p.z));
        // Not end.getEntity(...) here: an entity added to a chunk that does not tick yet is hidden from the lookup (ran).
        if (!end.addFreshEntity(dragon)) {
            com.mojang.logging.LogUtils.getLogger().warn("btcf endfight: could not add {} at {}", id, p);
            return null;
        }
        return dragon;
    }

    /**
     * How many times tougher the dragons are with this many players in the fight: doubled for each one after the first.
     * It is applied to the damage they take, not to their maximum health, which the game caps at 1024 (a third player's
     * 2000 would not fit), and so that someone joining late counts at once.
     */
    public static double toughness(int players) {
        return Math.pow(BtcfConfig.endfightToughnessPerPlayer(), Math.max(0, players - 1));
    }

    /** Spectators and creative players watch; everyone else in the End fights. */
    private static boolean fights(Player p) {
        return !p.isSpectator() && !(p instanceof ServerPlayer sp && sp.isCreative());
    }

    /** A trial dragon's share of a hit. {@code /kill} and the void are not made weaker. */
    @SubscribeEvent
    public static void toughen(LivingDamageEvent e) {
        if (elementOf(e.getEntity()) == null || !(e.getEntity().level() instanceof ServerLevel level) || level.getServer() == null
                || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        EndFightData data = EndFightData.get(level.getServer());
        if (e.getSource().getEntity() instanceof Player p && fights(p)) {
            data.join(p.getUUID()); // the first hit of someone who has only just arrived counts them too
        }
        e.setAmount((float) (e.getAmount() / toughness(data.fighterCount())));
    }
}
