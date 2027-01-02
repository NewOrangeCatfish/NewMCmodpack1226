package io.github.neworangecatfish.btcf.spawn;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.core.spawn.HardcoreSpawnMath;
import io.github.neworangecatfish.btcf.core.spawn.RespawnKind;
import io.github.neworangecatfish.btcf.core.spawn.SpawnPick;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW's hardcore spawn: after death a player is cast to a random place in a ring around the world spawn
 * instead of the spawn point. Rules from E7 data "hardcore_spawn" (BTW CE 3.1.1, CC BY 4.0), written new.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class HardcoreSpawn {

    public enum Outcome { NOT_APPLICABLE, SOFT, TOGETHER, NEW, FALLBACK }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.isEndConquered()) {
            return;   // a player who killed the dragon respawns at the world spawn
        }
        if (p.getRespawnPosition() != null) {
            return;   // an explicit respawn point (bed) wins
        }
        if (io.github.neworangecatfish.btcf.endgame.beacon.BeaconEvents.hasWorkingBeacon(p)) {
            return;   // a bound spawn anchor decides (its own handler moves the player)
        }
        BtcfPlayerData d = BtcfPlayerData.get(p);
        long lastCast = d == null ? 0 : d.lastAssignTime;
        if (assign(p, lowestSpawn(p.serverLevel()), new Random()) == Outcome.NEW) {
            skipToMorning(p, lastCast);
        }
    }

    /**
     * BTW: someone playing alone who is cast somewhere new wakes there on the next morning, and any thunder is over. Not when
     * the last cast was only a moment ago, so dying again and again does not run through the days.
     */
    private static void skipToMorning(ServerPlayer p, long lastCast) {
        MinecraftServer server = p.getServer();
        if (server == null || server.getPlayerList().getPlayers().stream().anyMatch(other -> other != p)
                || HardcoreSpawnMath.isSoftRespawn(server.overworld().getGameTime(), lastCast)) {
            return;
        }
        ServerLevel overworld = server.overworld();
        overworld.setDayTime((overworld.getDayTime() / Level.TICKS_PER_DAY + 1) * Level.TICKS_PER_DAY);
        if (overworld.getLevelData() instanceof ServerLevelData data) {
            data.setThundering(false);
        }
    }

    /**
     * A hardcore spawn lands at sea level or higher: the sea level of this world's generator. {@code Level.getSeaLevel()}
     * says 63 in every world, and no ground in a superflat world is that high, so every respawn there went to the world spawn.
     */
    private static int lowestSpawn(ServerLevel level) {
        return level.getChunkSource().getGenerator().getSeaLevel();
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) {
            return;
        }
        BtcfPlayerData d = BtcfPlayerData.get(p);
        if (p.isDeadOrDying()) {
            resumeDeathScreen(p);   // left on the death screen and came back
        }
        if (d == null || d.spawnInitDone) {
            return;
        }
        d.spawnInitDone = true;
        if (p.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) != 0) {
            return;
        }
        if (BtcfConfig.initialSpawnIsHardcore()) {
            assign(p, lowestSpawn(p.serverLevel()), new Random());
        }
        BlockPos dry = outOfPowderSnow(p.serverLevel(), p.blockPosition());
        if (dry != null) {
            move(p, p.serverLevel(), dry.getX() + 0.5, dry.getY(), dry.getZ() + 0.5);
        }
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        MinecraftServer s = e.getEntity().getServer();
        if (s == null) {
            return;
        }
        WorldProgressData w = WorldProgressData.get(s);
        if (e.getTo() == Level.NETHER && !w.netherReached) {
            HardmodeCountdown.start(s); // a Nether visit with no lit portal on record (e.g. a portal from /setblock) also starts the countdown
        } else if (e.getTo() == Level.END && !w.endReached) {
            w.endReached = true;
            w.setDirty();
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        // the Underworld's Awakened Wither does not move the world on: the source's ritual for it records nothing
        if (e.getEntity() instanceof WitherBoss && !(e.getEntity() instanceof io.github.neworangecatfish.btcf.underworld.mob.AwakenedWither)
                && !e.loadedFromDisk() && !e.getLevel().isClientSide && e.getLevel().getServer() != null) {
            WorldProgressData w = WorldProgressData.get(e.getLevel().getServer());
            if (!w.witherSummoned && io.github.neworangecatfish.btcf.core.nightmare.CancerRules.witherCountsAsSummoned(
                    io.github.neworangecatfish.btcf.nightmare.NightmareToggles.cancer(), w.netherReached)) {
                w.witherSummoned = true;
                w.setDirty();
            }
        }
    }

    /**
     * BTW sends a player who dies within 10800 ticks of the last assignment back to the same place (the "soft respawn"). The
     * owner's playtest 1 (2026-12-19) showed this as "respawned twice at the exact same spot" and asked for a new place every
     * time, so it is off by default. Tests of the old rule switch it on.
     */
    public static volatile boolean softRespawnEnabled = false;
    /** A new random spawn keeps at least this far from the player's previous one (blocks), so two deaths never share a place. */
    public static final double MIN_DISTANCE_FROM_PREVIOUS = 128.0;

    /**
     * Gives the player a hardcore spawn and moves them there.
     *
     * @param minSurfaceY lowest surface height accepted for a new assignment (the sea level in a real world)
     */
    public static Outcome assign(ServerPlayer p, int minSurfaceY, Random rng) {
        MinecraftServer server = p.getServer();
        BtcfPlayerData d = BtcfPlayerData.get(p);
        DifficultyMode mode = DifficultyData.current(server);
        if (server == null || d == null || !mode.getBool(DifficultyMode.SHOULD_PLAYERS_HARDCORE_SPAWN)) {
            return Outcome.NOT_APPLICABLE;
        }
        ServerLevel level = p.serverLevel();
        long now = server.overworld().getGameTime();
        WorldProgressData prog = WorldProgressData.get(server);

        // 1. soft respawn: shortly after the last assignment, go back to the same place with a small penalty
        if (softRespawnEnabled && d.hasSpawn && d.spawnDimension.equals(level.dimension().location().toString())
                && HardcoreSpawnMath.isSoftRespawn(now, d.lastAssignTime)) {
            move(p, level, d.spawnX, d.spawnY, d.spawnZ);
            p.setHealth(HardcoreSpawnMath.SOFT_RESPAWN_HEALTH);
            int food = d.foodAtDeath >= 0 ? d.foodAtDeath : d.hunger.food();
            d.hunger.setFood(HardcoreSpawnMath.softRespawnFood(food));
            p.sendSystemMessage(Component.translatable("message.death.oldSpawn"));
            return Outcome.SOFT;
        }

        // 2. near other players who were cast out recently
        Plan plan = level.dimension() == Level.OVERWORLD ? PLANNED.get(p.getUUID()) : null;
        BtcfPlayerData anchor = togetherAnchor(server, p, level, now, prog, mode);
        if (anchor != null) {
            // the places made while the death screen was up first; after a death, only made chunks are looked at
            Deque<BlockPos> ahead = new ArrayDeque<>();
            if (plan != null) {
                plan.near().stream().filter(column -> isNear(anchor, column)).forEach(ahead::add);
            }
            for (int i = 0; i < HardcoreSpawnMath.ATTEMPTS; i++) {
                BlockPos column = ahead.isEmpty() ? nearColumn(level, anchor, rng) : ahead.poll();
                if (plan != null && !made(level, column)) {
                    continue;
                }
                BlockPos pos = surface(level, column.getX(), column.getZ(), minSurfaceY);
                if (pos != null) {
                    PLANNED.remove(p.getUUID());
                    // BTW keeps the first player's cast time, so the window for joining a place does not slide along
                    record(d, level, anchor.lastAssignTime, pos);
                    move(p, level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                    p.sendSystemMessage(Component.translatable("message.death.newSpawnNearPlayers"));
                    return Outcome.TOGETHER;
                }
            }
        }

        // 3. a new random place in the ring around the world spawn, the columns drawn ahead at death first
        BlockPos center = level.getSharedSpawnPos();
        if (plan != null) {
            PLANNED.remove(p.getUUID());
        }
        Deque<BlockPos> planned = plan == null ? null : plan.columns();
        Supplier<BlockPos> ring = ringColumns(level, prog, mode, rng);
        BlockPos found = SpawnPick.pick(HardcoreSpawnMath.ATTEMPTS,
                () -> planned == null || planned.isEmpty() ? ring.get() : planned.poll(),
                column -> isBlacklisted(roughBiome(level, column)),
                column -> !roughBiome(level, column).is(BiomeTags.IS_OCEAN),
                column -> {
                    BlockPos pos = surface(level, column.getX(), column.getZ(), minSurfaceY);
                    return pos == null || tooCloseToPrevious(d, level, pos) ? null : pos;
                },
                pos -> isBlacklisted(level, pos),
                LAST_RESORT_COLUMNS);
        if (found != null) {
            return finish(p, level, d, now, found);
        }

        // 4. fallback: the world spawn with a little jitter, and the assignment time reset
        int jx = center.getX() + rng.nextInt(21) - 10;
        int jz = center.getZ() + rng.nextInt(21) - 10;
        BlockPos pos = surface(level, jx, jz, Integer.MIN_VALUE);
        if (pos == null) {
            pos = center;
        }
        move(p, level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        d.lastAssignTime = 0;
        d.hasSpawn = false;
        p.sendSystemMessage(Component.translatable("message.death.newSpawn"));
        return Outcome.FALLBACK;
    }

    /** Random columns in the ring around the world spawn where a hardcore spawn may land. */
    private static Supplier<BlockPos> ringColumns(ServerLevel level, WorldProgressData prog, DifficultyMode mode, Random rng) {
        BlockPos center = level.getSharedSpawnPos();
        double progress = HardcoreSpawnMath.progressMultiplier(prog.netherReached, prog.witherSummoned, prog.endReached,
                mode.getBool(DifficultyMode.SHOULD_HC_RADIUS_INCREASE));
        boolean large = isLargeBiomes(level);
        boolean largeCfg = BtcfConfig.increaseLargeBiomeHcs();
        double rMin = HardcoreSpawnMath.innerRadius(large, largeCfg);
        double rMax = HardcoreSpawnMath.outerRadius(progress, large, largeCfg);
        return () -> {
            double[] o = HardcoreSpawnMath.pointInRing(rMin, rMax, rng.nextDouble(), rng.nextDouble());
            return new BlockPos(center.getX() + (int) o[0], level.getSeaLevel(), center.getZ() + (int) o[1]);
        };
    }

    /** How many likely columns have their chunks made while the death screen is up. */
    private static final int PREFETCH_COLUMNS = 3;
    /** How many columns are drawn at most for one death, when the ones before turn out unfit to stand on. */
    private static final int MAX_DRAWN_COLUMNS = 4 * PREFETCH_COLUMNS;
    /** Keeps the prepared chunks for a minute. After that they are unloaded, but made and saved, so loading them is quick. */
    private static final TicketType<ChunkPos> NEXT_SPAWN =
            TicketType.create("btcf_next_spawn", Comparator.comparingLong(ChunkPos::toLong), 20 * 60);
    /** Columns drawn at death, by player, waiting for the respawn. */
    private static final Map<UUID, Plan> PLANNED = new HashMap<>();

    /**
     * {@code columns} are in the ring around the world spawn. {@code near} are next to a player who was just cast out, when
     * there is one to be put beside. {@code data} is the dead player's, kept here because it cannot be asked for later: a
     * second after the death the game removes the body and its capabilities with it.
     */
    private record Plan(Deque<BlockPos> columns, Deque<BlockPos> near, BtcfPlayerData data) {}

    /**
     * Draws the columns of the coming hardcore spawn now and has their chunks made in the background. Making chunks far
     * away takes up to a few seconds, which froze the server when it was only done at the respawn.
     */
    private static void planAhead(ServerPlayer p, Random rng) {
        MinecraftServer server = p.getServer();
        BtcfPlayerData d = BtcfPlayerData.get(p);
        PLANNED.remove(p.getUUID());
        if (server == null || d == null || p.getRespawnPosition() != null) {
            return;
        }
        DifficultyMode mode = DifficultyData.current(server);
        if (!mode.getBool(DifficultyMode.SHOULD_PLAYERS_HARDCORE_SPAWN)
                || softRespawnEnabled && HardcoreSpawnMath.isSoftRespawn(server.overworld().getGameTime(), d.lastAssignTime)
                || io.github.neworangecatfish.btcf.endgame.beacon.BeaconEvents.hasWorkingBeacon(p)) {
            return;
        }
        ServerLevel level = server.overworld();
        Plan plan = new Plan(new ArrayDeque<>(), new ArrayDeque<>(), d);
        draw(level, mode, d, plan.columns(), rng);
        BtcfPlayerData anchor = togetherAnchor(server, p, level, level.getGameTime(), WorldProgressData.get(server), mode);
        if (anchor != null) {
            drawNear(level, anchor, plan.near(), rng);
        }
        PLANNED.put(p.getUUID(), plan);
    }

    /** A random column next to a player who was just cast out. */
    private static BlockPos nearColumn(ServerLevel level, BtcfPlayerData anchor, Random rng) {
        double[] o = HardcoreSpawnMath.pointInRing(0, HardcoreSpawnMath.RAPID_RESPAWN_RADIUS, rng.nextDouble(), rng.nextDouble());
        return new BlockPos((int) Math.floor(anchor.spawnX + o[0]), level.getSeaLevel(), (int) Math.floor(anchor.spawnZ + o[1]));
    }

    private static boolean isNear(BtcfPlayerData anchor, BlockPos column) {
        // one block of slack for rounding the column down to whole numbers
        return Math.hypot(column.getX() - anchor.spawnX, column.getZ() - anchor.spawnZ) <= HardcoreSpawnMath.RAPID_RESPAWN_RADIUS + 1.5;
    }

    /** Draws {@link #PREFETCH_COLUMNS} more columns next to the player to be put beside and has their chunks made. */
    private static void drawNear(ServerLevel level, BtcfPlayerData anchor, Deque<BlockPos> near, Random rng) {
        for (int i = 0; i < PREFETCH_COLUMNS; i++) {
            BlockPos column = nearColumn(level, anchor, rng);
            near.add(column);
            prepare(level, column);
        }
    }

    /**
     * Draws up to {@link #PREFETCH_COLUMNS} more columns in a good biome. Only the first column of an empty list has its
     * chunks made right away; the others are spares, made one after another if the ones before are unfit to stand on
     * ({@link #madeColumnToFront}). Made all at once they shared the processor, and the wait for the first was longer.
     */
    private static void draw(ServerLevel level, DifficultyMode mode, BtcfPlayerData d, Deque<BlockPos> columns, Random rng) {
        Supplier<BlockPos> ring = ringColumns(level, WorldProgressData.get(level.getServer()), mode, rng);
        for (int i = 0, drawn = 0; i < HardcoreSpawnMath.ATTEMPTS && drawn < PREFETCH_COLUMNS; i++) {
            BlockPos column = ring.get();
            if (!isBlacklisted(roughBiome(level, column)) && !tooCloseToPrevious(d, level, column)) {
                if (columns.isEmpty()) {
                    prepare(level, column);
                }
                columns.add(column);
                drawn++;
            }
        }
    }

    /**
     * For a player who joins already dead: the button label is sent again, and the columns are drawn if the server was
     * restarted since the death (quitting to the title in singleplayer does that), so the click does not freeze the game.
     */
    private static void resumeDeathScreen(ServerPlayer p) {
        io.github.neworangecatfish.btcf.net.BtcfNetwork.sendRespawnKind(p, respawnKind(p));
        if (!PLANNED.containsKey(p.getUUID())) {
            planAhead(p, new Random());
        }
    }

    private static void prepare(ServerLevel level, BlockPos column) {
        ChunkPos chunk = new ChunkPos(column);
        // radius 1: the chunk and its neighbours, which the player touches right away
        level.getChunkSource().addRegionTicket(NEXT_SPAWN, chunk, 1, chunk);
    }

    /** How long a respawn waits for the chunks of its new place before it goes ahead anyway: 20 seconds. */
    public static final int MAX_RESPAWN_WAIT_TICKS = 20 * 20;
    /** Players who pressed Respawn while the chunks were still being made, and the tick they pressed it. */
    private static final Map<UUID, Waiting> WAITING = new HashMap<>();

    private record Waiting(ServerGamePacketListenerImpl connection, int since) {}

    /**
     * Called when a dead player asks to respawn (RespawnWaitMixin). True holds the respawn back: the player stays on the
     * death screen and the server keeps ticking until one of the drawn places is made, and {@link #onServerTick} respawns
     * them then. Without this a quick click froze the game while the chunks were made.
     */
    public static boolean holdRespawn(ServerGamePacketListenerImpl connection) {
        ServerPlayer p = connection.player;
        MinecraftServer server = p.getServer();
        if (server == null) {
            return false;
        }
        Waiting w = WAITING.get(p.getUUID());
        if (w != null && server.getTickCount() - w.since() >= MAX_RESPAWN_WAIT_TICKS || nextPlaceReady(server, p)) {
            WAITING.remove(p.getUUID());
            return false;
        }
        WAITING.putIfAbsent(p.getUUID(), new Waiting(connection, server.getTickCount()));
        return true;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || WAITING.isEmpty()) {
            return;
        }
        for (Waiting w : List.copyOf(WAITING.values())) {
            ServerPlayer p = w.connection().player;
            if (e.getServer().getPlayerList().getPlayer(p.getUUID()) != p || p.getHealth() > 0) {
                WAITING.remove(p.getUUID());   // left the game, or is alive again by other means
            } else {
                // the same request again; holdRespawn lets it through once a place is ready or the wait is over
                w.connection().handleClientCommand(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
            }
        }
    }

    /**
     * True when the respawn can choose its place without making a chunk: one of the columns drawn at death is made and
     * fit to stand on (it is moved to the front, so the respawn takes it), or nothing is left to wait for.
     * <p>
     * {@code p} is the dead body, without its player data from a second after the death on (see {@link Plan}). The wait
     * used to ask for it, so every click after that first second froze the game while the chunks were made.
     */
    private static boolean nextPlaceReady(MinecraftServer server, ServerPlayer p) {
        Plan plan = PLANNED.get(p.getUUID());
        ServerLevel level = server.overworld();
        DifficultyMode mode = DifficultyData.current(server);
        if (plan == null || p.getRespawnPosition() != null) {
            return true;
        }
        BtcfPlayerData anchor = togetherAnchor(server, p, level, level.getGameTime(), WorldProgressData.get(server), mode);
        if (anchor != null) {
            Boolean ready = nearPlaceReady(level, anchor, plan.near());
            if (ready != null) {
                return ready;
            }
        }
        Deque<BlockPos> columns = plan.columns();
        if (columns.isEmpty()) {
            return true;
        }
        Boolean ready = madeColumnToFront(level, columns, pos -> !isBlacklisted(level, pos), 1);
        if (ready != null) {
            return ready;
        }
        // none of them is fit to stand on: the respawn would have to make chunks to find one, so draw more and go on waiting
        if (columns.size() < MAX_DRAWN_COLUMNS) {
            int before = columns.size();
            draw(level, mode, plan.data(), columns, new Random());
            return columns.size() == before;
        }
        return true;
    }

    /**
     * The same for the places next to the player this one is to be put beside, who may have arrived moments ago with almost
     * nothing made around them. Without this wait the second of two players to respawn froze the game for seconds.
     * <p>
     * Any made place near that player will do, so more are looked at every tick: the ground under that player is made, and
     * the rest follows within seconds. Waiting for a few chosen places instead held the second of two players, who died
     * together, on the death screen for the full 20 seconds (measured with two real clients).
     *
     * @return null when nothing near that player is fit to stand on
     */
    private static Boolean nearPlaceReady(ServerLevel level, BtcfPlayerData anchor, Deque<BlockPos> near) {
        near.removeIf(column -> !isNear(anchor, column));   // drawn next to another player, or before this one moved on
        Random rng = new Random();
        if (near.isEmpty()) {
            drawNear(level, anchor, near, rng);
        }
        Boolean ready = madeColumnToFront(level, near, pos -> true, PREFETCH_COLUMNS);
        if (Boolean.TRUE.equals(ready)) {
            return true;
        }
        for (int i = 0; i < HardcoreSpawnMath.ATTEMPTS; i++) {
            BlockPos column = nearColumn(level, anchor, rng);
            if (made(level, column) && surface(level, column.getX(), column.getZ(), lowestSpawn(level)) != null) {
                near.addFirst(column);
                return true;
            }
        }
        if (ready != null) {
            return false;
        }
        if (near.size() < MAX_DRAWN_COLUMNS) {
            drawNear(level, anchor, near, rng);
            return false;
        }
        return null;
    }

    /**
     * True when one of these columns is made and fit to stand on (it is moved to the front, so the respawn takes it), false
     * while chunks are still being made, null when all are made and none is fit.
     *
     * @param atOnce how many of the columns still to be made get their chunks made at the same time
     */
    private static Boolean madeColumnToFront(ServerLevel level, Deque<BlockPos> columns, Predicate<BlockPos> allowed,
            int atOnce) {
        int making = 0;
        for (BlockPos column : columns) {
            if (!made(level, column)) {
                if (making++ < atOnce) {
                    prepare(level, column);   // the ticket lasts a minute; a player who sat longer needs it again
                }
                continue;
            }
            BlockPos pos = surface(level, column.getX(), column.getZ(), lowestSpawn(level));
            if (pos != null && allowed.test(pos)) {
                columns.remove(column);
                columns.addFirst(column);
                return true;
            }
        }
        return making > 0 ? Boolean.FALSE : null;
    }

    /**
     * True when the column's chunk and the eight around it are made: what the player's first ticks at the new place look at.
     */
    private static boolean made(ServerLevel level, BlockPos column) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (level.getChunkSource().getChunkNow((column.getX() >> 4) + x, (column.getZ() >> 4) + z) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The columns drawn at this player's death that no respawn has used yet. */
    public static List<BlockPos> plannedColumns(UUID player) {
        Plan plan = PLANNED.get(player);
        return plan == null ? List.of() : List.copyOf(plan.columns());
    }

    /**
     * For tests: puts these in the place of the columns drawn at this player's death, so that a test knows their chunks
     * are not there yet. A drawn column can be anywhere in the ring, also where another test's player keeps chunks loaded.
     */
    public static void replacePlannedColumns(UUID player, List<BlockPos> columns) {
        PLANNED.computeIfPresent(player, (id, plan) -> new Plan(new ArrayDeque<>(columns), plan.near(), plan.data()));
    }

    /** Forgets the columns drawn ahead (the server stopped). */
    public static void clearPlanned() {
        PLANNED.clear();
        WAITING.clear();
    }

    /** True when the player has an earlier spawn in this dimension and {@code pos} is within {@link #MIN_DISTANCE_FROM_PREVIOUS} of it. */
    static boolean tooCloseToPrevious(BtcfPlayerData d, ServerLevel level, BlockPos pos) {
        return d.hasSpawn && d.spawnDimension.equals(level.dimension().location().toString())
                && Math.hypot(d.spawnX - (pos.getX() + 0.5), d.spawnZ - (pos.getZ() + 0.5)) < MIN_DISTANCE_FROM_PREVIOUS;
    }

    /**
     * The spawn data of the player a respawning player would be put next to, or null: the mode lets players spawn
     * together, the Nether is not reached (or the config says always), and a recent spawn location has room.
     */
    private static BtcfPlayerData togetherAnchor(MinecraftServer server, ServerPlayer p, ServerLevel level, long now,
            WorldProgressData prog, DifficultyMode mode) {
        if (!(mode.getBool(DifficultyMode.CAN_PLAYERS_SPAWN_TOGETHER) && (!prog.netherReached || BtcfConfig.alwaysSpawnTogether()))) {
            return null;
        }
        BtcfPlayerData best = null;
        List<BtcfPlayerData> recent = new ArrayList<>();
        for (ServerPlayer o : server.getPlayerList().getPlayers()) {
            BtcfPlayerData od = BtcfPlayerData.get(o);
            if (o != p && od != null && od.hasSpawn && od.spawnDimension.equals(level.dimension().location().toString())
                    && HardcoreSpawnMath.isSoftRespawn(now, od.lastAssignTime)) {
                recent.add(od);
                if (best == null || od.lastAssignTime > best.lastAssignTime) {
                    best = od;
                }
            }
        }
        if (best == null) {
            return null;
        }
        final BtcfPlayerData anchor = best;
        long sharing = recent.stream().filter(od -> Math.hypot(od.spawnX - anchor.spawnX, od.spawnZ - anchor.spawnZ)
                <= HardcoreSpawnMath.RAPID_RESPAWN_RADIUS).count();
        return sharing < BtcfConfig.maxPlayersPerHardcoreSpawnLocation() ? anchor : null;
    }

    /** What the death screen's respawn button should say for this player (BTW DeathScreen.init: Respawn, Respawn Randomly, Respawn Nearby). */
    public static RespawnKind respawnKind(ServerPlayer p) {
        MinecraftServer server = p.getServer();
        BtcfPlayerData d = BtcfPlayerData.get(p);
        if (server == null || d == null) {
            return RespawnKind.NORMAL;
        }
        DifficultyMode mode = DifficultyData.current(server);
        long now = server.overworld().getGameTime();
        return RespawnKind.decide(mode.getBool(DifficultyMode.SHOULD_PLAYERS_HARDCORE_SPAWN),
                softRespawnEnabled && HardcoreSpawnMath.isSoftRespawn(now, d.lastAssignTime));
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST, receiveCanceled = false)
    public static void onDeath(net.minecraftforge.event.entity.living.LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            io.github.neworangecatfish.btcf.net.BtcfNetwork.sendRespawnKind(p, respawnKind(p));
            planAhead(p, new Random());
        }
    }

    private static Outcome finish(ServerPlayer p, ServerLevel level, BtcfPlayerData d, long now, BlockPos pos) {
        record(d, level, now, pos);
        move(p, level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        p.sendSystemMessage(Component.translatable("message.death.newSpawn"));
        return Outcome.NEW;
    }

    private static void record(BtcfPlayerData d, ServerLevel level, long now, BlockPos pos) {
        d.lastAssignTime = now;
        d.hasSpawn = true;
        d.spawnDimension = level.dimension().location().toString();
        d.spawnX = pos.getX() + 0.5;
        d.spawnY = pos.getY();
        d.spawnZ = pos.getZ() + 0.5;
        if (level.getServer() != null) {
            io.github.neworangecatfish.btcf.endgame.pile.SpawnLocations.get(level.getServer()).addIfNew(pos); // soul sand piles point here
        }
    }

    private static void move(ServerPlayer p, ServerLevel level, double x, double y, double z) {
        p.teleportTo(level, x, y, z, p.getYRot(), p.getXRot());
        // during a respawn the connection still holds the old body, and a teleport in the same world moves only that one:
        // the new one would stand at the world spawn until the client confirms
        p.moveTo(x, y, z, p.getYRot(), p.getXRot());
    }

    /** First free block above a non-fluid surface at x, z (loads the chunk), or null if unusable. */
    public static BlockPos surface(ServerLevel level, int x, int z, int minY) {
        if (!level.getWorldBorder().isWithinBounds(x, z)) {
            return null;
        }
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y <= level.getMinBuildHeight() || y < minY) {
            return null;
        }
        BlockPos below = new BlockPos(x, y - 1, z);
        if (!level.getFluidState(below).isEmpty() || !level.getFluidState(below.above()).isEmpty()) {
            return null;
        }
        // the height map looks straight through powder snow (a 1.20 block): a spawn there freezes the player
        if (level.getBlockState(below.above()).is(Blocks.POWDER_SNOW) || level.getBlockState(below.above(2)).is(Blocks.POWDER_SNOW)) {
            return null;
        }
        return below.above();
    }

    /** Vanilla can put a new player inside powder snow at the world spawn: the nearest dry spot then, or null if none. */
    public static BlockPos outOfPowderSnow(ServerLevel level, BlockPos at) {
        if (!level.getBlockState(at).is(Blocks.POWDER_SNOW) && !level.getBlockState(at.above()).is(Blocks.POWDER_SNOW)) {
            return null;
        }
        for (int r = 2; r <= 64; r += 2) {
            for (int step = 0; step < 16; step++) {
                double a = step * Math.PI / 8;
                BlockPos pos = surface(level, at.getX() + (int) Math.round(r * Math.cos(a)), at.getZ() + (int) Math.round(r * Math.sin(a)),
                        Integer.MIN_VALUE);
                if (pos != null) {
                    return pos;
                }
            }
        }
        return null;
    }

    /** How many set-aside river, beach, jungle or mushroom columns are looked at when no better place was found. */
    private static final int LAST_RESORT_COLUMNS = 3;

    /** The biome of a column as the world generator sees it, without making any chunk. */
    private static Holder<Biome> roughBiome(ServerLevel level, BlockPos column) {
        return level.getUncachedNoiseBiome(QuartPos.fromBlock(column.getX()), QuartPos.fromBlock(column.getY()),
                QuartPos.fromBlock(column.getZ()));
    }

    public static boolean isBlacklisted(ServerLevel level, BlockPos pos) {
        return isBlacklisted(level.getBiome(pos));
    }

    private static boolean isBlacklisted(Holder<Biome> biome) {
        return biome.is(BiomeTags.IS_JUNGLE) || biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_RIVER)
                || biome.is(BiomeTags.IS_BEACH) || biome.is(Biomes.MUSHROOM_FIELDS);
    }

    public static boolean isLargeBiomes(ServerLevel level) {
        ChunkGenerator g = level.getChunkSource().getGenerator();
        return g instanceof NoiseBasedChunkGenerator n && n.generatorSettings().is(NoiseGeneratorSettings.LARGE_BIOMES);
    }

    private HardcoreSpawn() {}
}
