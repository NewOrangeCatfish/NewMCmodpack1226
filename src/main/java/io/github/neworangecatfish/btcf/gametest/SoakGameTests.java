package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import io.github.neworangecatfish.btcf.endfight.EndFightData;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWither;
import io.github.neworangecatfish.btcf.spawn.HardmodeCountdown;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.UUID;
import javax.management.ObjectName;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Long lag and crash run, {@code tools/run_soak.sh}. Without the environment variable {@code BTCF_SOAK} (a number of
 * in-game days) the one test here passes at once and nothing else happens.
 *
 * <p>The stand-ins answer the server as a client does (they confirm teleports and press Respawn), and monsters see and
 * attack them while the damage is thrown away. With {@code BTCF_SOAK_SOLO} set there is one stand-in only, the server is
 * paced to 20 ticks a second, and it goes through fixed phases (day, night, Blood Moon, dragon fight, eclipse, Nether,
 * many respawns) to measure what one player costs.
 *
 * <p>Stand-in players keep the three dimensions loaded and ticking: one stays at a base built from every btcf block, one
 * walks outwards, one lives in the Nether, one dies now and then and respawns, one goes to the End. They hit monsters in
 * reach. A script keyed on days played starts the hardmode, enters the Nether, summons the Bloodwither, runs the End
 * fight and jumps to the 100th day. Every quarter day one {@code [soak]} line reports tick times, chunks and entities;
 * every day also the heap after a full collection. A second run on the same world continues where the first stopped.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class SoakGameTests {
    @GameTest(template = "empty", batch = "soak", timeoutTicks = 100_000_000)
    public static void soakRun(GameTestHelper h) {
        String days = System.getenv("BTCF_SOAK");
        if (days == null || days.isBlank()) {
            h.succeed();
            return;
        }
        Soak soak = new Soak(h, Double.parseDouble(days.trim()));
        soak.begin();
    }

    private static final class Stand {
        final String name;
        final EmbeddedChannel channel = new EmbeddedChannel();
        ServerPlayer player;
        final boolean mortal;
        int deadTicks;
        /** Ticks after death at which the Respawn button is pressed, the tick it was pressed, and what followed. */
        int clickAfter;
        long clickedAt = -1;
        long clickNanos;
        long worstSinceClick;
        /** The same split in two: the tick itself, and the work the server does between two ticks. */
        long worstTickSinceClick;
        long worstBetweenSinceClick;
        BlockPos diedAt;
        /** Where this stand-in stays: no client moves it, so anything that does (falling, knockback, water) is undone. */
        Vec3 anchor;

        Stand(String name, boolean mortal) {
            this.name = name;
            this.mortal = mortal;
        }
    }

    private static final class Soak {
        /** Ticks per day of the script below. Less than a real day brings the events closer together, for a short run. */
        private static final long SCRIPT_DAY = Long.parseLong(System.getenv().getOrDefault("BTCF_SOAK_SCRIPT_DAY", "24000"));
        private final GameTestHelper h;
        private final MinecraftServer server;
        private final long segmentTicks;
        private final List<Stand> players = new ArrayList<>();
        private final long[] sample = new long[6000];
        private final long[] wallSample = new long[6000];
        private int sampled;
        private volatile long tickStart;
        private volatile long lastEnd;
        private long ran;
        /** Ticks played on this world over all runs; the script and the report count days from it. */
        private long total;
        private int step;
        private int deaths;
        private int respawns;
        private int kills;
        private Path stateFile;
        private final java.util.function.Consumer<TickEvent.ServerTickEvent> startListener = this::tickStart;
        private final java.util.function.Consumer<TickEvent.ServerTickEvent> endListener = this::tickEnd;
        private boolean failed;
        private static final boolean SOLO = System.getenv("BTCF_SOAK_SOLO") != null;
        /** Ticks the Respawn button waits after a death, taken in turn: at once, after 1 s, 5 s and 10 s. */
        private static final int[] CLICK_AFTER = {1, 20, 100, 200};
        /** Tick times by what was going on (day, night, Blood Moon, ...), for the table at the end. */
        private final Map<String, Times> buckets = new LinkedHashMap<>();
        private long nextPace;
        private long slept;
        private final java.util.function.Consumer<LivingAttackEvent> shieldListener = this::shield;
        /** Solo run: the phase, the tick it began and its settling time. */
        private int phase = -1;
        private long phaseStart;
        private int soloDeaths;

        /** A growing list of tick times. */
        private static final class Times {
            long[] v = new long[1024];
            int n;
            long worstWall;

            void add(long nanos, long wall) {
                if (n == v.length) {
                    v = Arrays.copyOf(v, n * 2);
                }
                v[n++] = nanos;
                worstWall = Math.max(worstWall, wall);
            }
        }

        Soak(GameTestHelper h, double days) {
            this.h = h;
            this.server = h.getLevel().getServer();
            this.segmentTicks = (long) (days * 24000);
        }

        private static void say(String s) {
            System.out.println("[soak] " + s);
        }

        void begin() {
            stateFile = server.getWorldPath(LevelResource.ROOT).resolve("btcf_soak.properties");
            server.getPlayerList().setViewDistance(Integer.getInteger("btcf.soak.view", 8));
            server.getPlayerList().setSimulationDistance(Integer.getInteger("btcf.soak.sim", 8));
            allowStructures();
            GameRules rules = server.getGameRules();
            rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(true, server);
            rules.getRule(GameRules.RULE_DAYLIGHT).set(true, server);
            ServerLevel overworld = server.overworld();
            say("generator " + overworld.getChunkSource().getGenerator().getClass().getSimpleName()
                    + " nightmare=" + NightmareState.enabled() + " view=" + server.getPlayerList().getViewDistance());
            Properties old = load();
            if (old != null) {
                total = Long.parseLong(old.getProperty("total"));
                step = Integer.parseInt(old.getProperty("step"));
                // The game time is not put back: the GameTest runner counts its own ticks from it.
                say("world came back with gameTime " + overworld.getGameTime() + " (saved " + old.getProperty("gameTime") + "), dayTime "
                        + overworld.getDayTime() + " (saved " + old.getProperty("dayTime") + ")");
                String at = System.getenv("BTCF_SOAK_DAYTIME");
                overworld.setDayTime(Long.parseLong(at != null ? at : old.getProperty("dayTime")));
                rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(true, server);
                io.github.neworangecatfish.btcf.nightmare.NightmareEvents.graceActive = false;
                say("continuing at day " + days(total) + " dayTime " + overworld.getDayTime() + " step " + step
                        + " stage " + NightmareState.stageOf(server) + " endfight " + EndFightData.get(server).machine().phase());
            } else {
                buildBase(overworld);
            }
            // cancelled attacks do no harm; abilities.invulnerable would also have hidden the stand-ins from monsters
            MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, false, LivingAttackEvent.class, shieldListener);
            join("soak-base", false, overworld, 0.5, surface(overworld, 0, 0) + 1, 0.5);
            if (!SOLO) {
                join("soak-walker", false, overworld, 200.5, surface(overworld, 200, 0) + 1, 0.5);
                join("soak-mortal", true, overworld, -120.5, surface(overworld, -120, 0) + 1, 0.5);
            }
            MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, false, TickEvent.ServerTickEvent.class, startListener);
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, TickEvent.ServerTickEvent.class, endListener);
            say("players joined, running " + segmentTicks + " ticks");
        }

        /** The GameTest server makes its world without structures; turn them on for chunks made from now on. */
        private void allowStructures() {
            try {
                var options = server.getWorldData().worldGenOptions();
                var f = net.minecraft.world.level.levelgen.WorldOptions.class.getDeclaredField("generateStructures");
                f.setAccessible(true);
                f.setBoolean(options, true);
            } catch (ReflectiveOperationException e) {
                say("could not turn structures on: " + e);
            }
        }

        private static int surface(ServerLevel level, int x, int z) {
            level.getChunk(x >> 4, z >> 4);
            return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        }

        /** A platform near spawn with one of every btcf block on it, so their ticks and block entities are in the run. */
        private void buildBase(ServerLevel level) {
            var blocks = ForgeRegistries.BLOCKS.getEntries().stream()
                    .filter(e -> e.getKey().location().getNamespace().equals(BtcfInfo.MOD_ID))
                    .sorted((a, b) -> a.getKey().location().compareTo(b.getKey().location()))
                    .map(Map.Entry::getValue).toList();
            int side = (int) Math.ceil(Math.sqrt(blocks.size()));
            int y = surface(level, 24, 24) + 6;
            int placed = 0;
            for (int i = 0; i < blocks.size(); i++) {
                BlockPos at = new BlockPos(8 + (i % side) * 2, y, 8 + (i / side) * 2);
                level.setBlock(at.below(), Blocks.STONE_BRICKS.defaultBlockState(), 2);
                level.setBlock(at.below().east(), Blocks.STONE_BRICKS.defaultBlockState(), 2);
                level.setBlock(at.below().south(), Blocks.STONE_BRICKS.defaultBlockState(), 2);
                if (level.setBlock(at, blocks.get(i).defaultBlockState(), 2)) {
                    placed++;
                }
            }
            say("base: " + placed + " of " + blocks.size() + " btcf blocks placed at y " + y);
        }

        private void join(String name, boolean mortal, ServerLevel level, double x, double y, double z) {
            Stand s = new Stand(name, mortal);
            GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name);
            ServerPlayer p = new ServerPlayer(server, level, profile);
            Connection conn = new Connection(PacketFlow.SERVERBOUND);
            s.channel.pipeline().addLast("packet_handler", conn);
            s.channel.pipeline().fireChannelActive();
            s.channel.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("FML3");
            server.getPlayerList().placeNewPlayer(conn, p);
            s.player = p;
            p.setGameMode(GameType.SURVIVAL);
            guard(s);
            if (p.getMainHandItem().isEmpty()) {
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_SWORD));
            }
            move(s, level, x, y, z);
            players.add(s);
        }

        /** A respawned player is a new one with its own flags, so they are set again. */
        private static void guard(Stand s) {
            s.player.setNoGravity(true);
        }

        private void shield(LivingAttackEvent e) {
            if (e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return;
            }
            for (Stand s : players) {
                if (s.player == e.getEntity() && !s.mortal) {
                    e.setCanceled(true);
                }
            }
        }

        /** What a client does with what the server sends it: confirms every teleport. */
        private static void answer(Stand s) {
            Object message;
            while ((message = s.channel.readOutbound()) != null) {
                if (message instanceof ClientboundPlayerPositionPacket position && s.player.connection != null) {
                    s.player.connection.handleAcceptTeleportPacket(new ServerboundAcceptTeleportationPacket(position.getId()));
                }
                io.netty.util.ReferenceCountUtil.release(message);
            }
        }

        private static void move(Stand s, ServerLevel level, double x, double y, double z) {
            s.anchor = new Vec3(x, y, z);
            s.player.teleportTo(level, x, y, z, s.player.getYRot(), 0f);
            s.player.setOnGround(true);
            level.getChunkSource().move(s.player);
        }

        /** Room and a floor for a stand-in that is put into the Nether or End. */
        private static void platform(ServerLevel level, int x, int y, int z) {
            level.getChunk(x >> 4, z >> 4);
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    level.setBlock(new BlockPos(x + dx, y, z + dz), Blocks.OBSIDIAN.defaultBlockState(), 2);
                    for (int dy = 1; dy <= 3; dy++) {
                        level.setBlock(new BlockPos(x + dx, y + dy, z + dz), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }

        private Stand stand(String name) {
            return players.stream().filter(s -> s.name.equals(name)).findFirst().orElse(null);
        }

        private void tickStart(TickEvent.ServerTickEvent e) {
            if (e.phase == TickEvent.Phase.START) {
                if (SOLO) {
                    pace();
                }
                tickStart = System.nanoTime();
                if (watchdog == null) {
                    watch(Thread.currentThread());
                }
            }
        }

        /** Waits until 50 ms have passed since the last tick began, doing the chunk work a waiting server does. */
        private void pace() {
            long from = System.nanoTime();
            long deadline = nextPace;
            server.managedBlock(() -> {
                for (ServerLevel level : server.getAllLevels()) {
                    level.getChunkSource().pollTask();
                }
                return System.nanoTime() >= deadline;
            });
            slept = System.nanoTime() - from;
            nextPace = Math.max(deadline, from) + 50_000_000L;
        }

        private Thread watchdog;

        /** A stall is over before the tick can report it, so another thread looks at where the server thread is. */
        private void watch(Thread serverThread) {
            watchdog = new Thread(() -> {
                while (serverThread.isAlive()) {
                    long began = tickStart;
                    long ms = (System.nanoTime() - began) / 1_000_000;
                    boolean close = SOLO && phase == 9;
                    if (began != 0 && ms > (close ? 300 : 4000) && lastEnd < began) {
                        StringBuilder stack = new StringBuilder("stall: " + ms + " ms in one tick, " + serverThread.getState());
                        StackTraceElement[] frames = serverThread.getStackTrace();
                        for (int i = 0; i < Math.min(frames.length, 45); i++) {
                            stack.append("\n[soak]     at ").append(frames[i]);
                        }
                        say(stack.toString());
                    }
                    try {
                        Thread.sleep(close ? 100 : 3000);
                    } catch (InterruptedException e) {
                        return;
                    }
                }
            }, "soak-watchdog");
            watchdog.setDaemon(true);
            watchdog.start();
        }

        private void tickEnd(TickEvent.ServerTickEvent e) {
            if (e.phase != TickEvent.Phase.END || tickStart == 0 || failed) {
                return;
            }
            try {
                long now = System.nanoTime();
                sample[sampled] = now - tickStart;
                wallSample[sampled] = lastEnd == 0 ? sample[sampled] : Math.max(sample[sampled], now - lastEnd - slept);
                String what = activity();
                buckets.computeIfAbsent(what, k -> new Times()).add(sample[sampled], wallSample[sampled]);
                for (Stand s : players) {
                    if (s.clickedAt >= 0) {
                        s.worstSinceClick = Math.max(s.worstSinceClick, wallSample[sampled]);
                        s.worstTickSinceClick = Math.max(s.worstTickSinceClick, sample[sampled]);
                        s.worstBetweenSinceClick = Math.max(s.worstBetweenSinceClick, wallSample[sampled] - sample[sampled]);
                    }
                }
                if (now - tickStart > 250_000_000L) {
                    say("slow tick " + (now - tickStart) / 1_000_000 + " ms at day " + days(total));
                }
                lastEnd = now;
                sampled++;
                ran++;
                total++;
                drive();
                if (done) {
                    return;
                }
                if (sampled == sample.length) {
                    report();
                }
                if (total % 24000 == 0) {
                    memory();
                }
                if (!SOLO && ran >= segmentTicks) {
                    finish();
                }
            } catch (Throwable t) {
                failed = true;
                t.printStackTrace();
                say("HARNESS OR MOD EXCEPTION " + t);
                stopListening();
                h.fail("soak failed: " + t);
            }
        }

        private void drive() {
            for (Stand s : players) {
                answer(s);
                ServerPlayer now = server.getPlayerList().getPlayer(s.player.getUUID());
                if (now != null) {
                    s.player = now;
                }
                ServerPlayer p = s.player;
                if (p.isDeadOrDying()) {
                    if (s.deadTicks++ == 0) {
                        deaths++;
                        s.clickAfter = CLICK_AFTER[deaths % CLICK_AFTER.length];
                        s.diedAt = p.blockPosition();
                    }
                    if (s.deadTicks == s.clickAfter) {
                        s.clickedAt = total;
                        s.worstSinceClick = 0;
                        s.worstTickSinceClick = 0;
                        s.worstBetweenSinceClick = 0;
                        long t = System.nanoTime();
                        p.connection.handleClientCommand(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
                        s.clickNanos = System.nanoTime() - t;
                    } else if (s.deadTicks > s.clickAfter + 600) {
                        throw new IllegalStateException(s.name + " is still dead 600 ticks after pressing Respawn");
                    }
                    continue;
                }
                if (s.deadTicks > 0) {
                    respawned(s);
                }
                guard(s);
                p.doTick();
                if (s.clickedAt >= 0 && total - s.clickedAt >= 100) {
                    say("  longest tick in the 100 after that respawn " + s.worstSinceClick / 1_000_000 + " ms (in the tick "
                            + s.worstTickSinceClick / 1_000_000 + ", between ticks " + s.worstBetweenSinceClick / 1_000_000 + ")");
                    s.clickedAt = -1;
                }
                if (s.anchor != null && total % 20 == 10 && p.position().distanceToSqr(s.anchor) > 4.0) {
                    move(s, p.serverLevel(), s.anchor.x, s.anchor.y, s.anchor.z);
                }
                if (total % 20 == 0) {
                    fight(s);
                }
            }
            walk();
            if (!SOLO && total % 8000 == 6000) {
                Stand m = stand("soak-mortal");
                if (m != null && !m.player.isDeadOrDying()) {
                    m.player.kill();
                }
            }
            if (SOLO) {
                soloScript();
            } else {
                script();
            }
        }

        /** The stand-in is alive again: says how it went and stays at the new place, as a player would. */
        private void respawned(Stand s) {
            ServerPlayer p = s.player;
            BtcfPlayerData d = BtcfPlayerData.get(p);
            BlockPos at = p.blockPosition();
            boolean there = d != null && d.hasSpawn && Math.abs(p.getX() - d.spawnX) < 1.5 && Math.abs(p.getZ() - d.spawnZ) < 1.5;
            say("respawn " + (respawns + 1) + ": pressed after " + s.clickAfter + " ticks, held " + (total - s.clickedAt) + " ticks, click took "
                    + s.clickNanos / 1_000_000 + " ms, now at " + at.toShortString() + " in " + p.level().dimension().location().getPath()
                    + ", " + Math.round(Math.sqrt(at.distSqr(s.diedAt))) + " blocks from the death, " + (there ? "at its random spawn" : "NOT at a random spawn"));
            s.deadTicks = 0;
            respawns++;
            s.anchor = p.position();
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_SWORD));
        }

        /** What is going on this tick, for the table of tick times. */
        private String activity() {
            if (SOLO) {
                return phase < 0 || total - phaseStart < SETTLE ? "settling" : SOLO_PHASES[phase];
            }
            boolean after = WorldProgressData.get(server).dragonDefeated;
            boolean fighting = !after && step >= 6;
            String event = NightmareState.hell() ? "Hell" : NightmareState.bloodMoon() ? "Blood Moon" : NightmareState.eclipse() ? "eclipse"
                    : io.github.neworangecatfish.btcf.core.nightmare.NightmareRules.isNight(server.overworld().getDayTime()) ? "night" : "day";
            if (WorldProgressData.get(server).netherReached) {
                return (after ? "after dragon, " : fighting ? "dragon fight, " : "hardmode, ") + event;
            }
            return "before hardmode, " + event;
        }

        private static final int SETTLE = 600;
        /** {@code BTCF_SOAK_SOLO_FROM}: the phase to start with (0 is the first). */
        private static final int SOLO_FROM = Integer.parseInt(System.getenv().getOrDefault("BTCF_SOAK_SOLO_FROM", "0"));
        private static final String[] SOLO_PHASES = {"day", "night", "Blood Moon", "dragon fight", "End after the fight",
            "night after dragon", "Blood Moon after dragon", "eclipse", "Nether", "respawns"};
        /** Ticks measured in each phase, after the settling ticks. The fight ends when the Ender Dragon is dead. */
        private static final int[] SOLO_TICKS = {4800, 4800, 4800, 30000, 4800, 4800, 4800, 4800, 4800,
            400 * Integer.parseInt(System.getenv().getOrDefault("BTCF_SOAK_SOLO_DEATHS", "40"))};

        private void soloScript() {
            ServerLevel overworld = server.overworld();
            Stand me = players.get(0);
            boolean fightOver = phase == 3 && WorldProgressData.get(server).dragonDefeated;
            if (phase < 0 || fightOver || total - phaseStart >= SETTLE + SOLO_TICKS[phase]) {
                if (phase >= 0) {
                    say("phase '" + SOLO_PHASES[phase] + "' done after " + (total - phaseStart) + " ticks");
                    report();
                }
                if (phase == 3 && !WorldProgressData.get(server).dragonDefeated) {
                    throw new IllegalStateException("the dragons are still alive at the end of the dragon fight phase");
                }
                phase++;
                if (phase == 0 && SOLO_FROM > 0) {
                    enterPhase(me, overworld);
                    phase = SOLO_FROM;
                }
                phaseStart = total;
                if (phase == SOLO_PHASES.length) {
                    finish();
                    return;
                }
                say("phase '" + SOLO_PHASES[phase] + "' begins");
                enterPhase(me, overworld);
            }
            if (phase == 3 && total - phaseStart >= 2400 && total % 40 == 0) {
                hurtDragons(server.getLevel(Level.END), me);
            }
            if (phase == 9 && (total - phaseStart) % 400 == 200 && !me.player.isDeadOrDying()) {
                me.player.kill();
            }
        }

        private void enterPhase(Stand me, ServerLevel overworld) {
            double homeY = surface(overworld, 0, 0) + 1;
            switch (phase) {
                case 0 -> {
                    HardmodeCountdown.start(server);
                    WorldProgressData.get(server).netherReached = true;
                    WorldProgressData.get(server).setDirty();
                    // no quiet start: the GameTest server has mob spawning off, and only the end of the grace turns it on
                    server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, server);
                    io.github.neworangecatfish.btcf.nightmare.NightmareEvents.graceActive = false;
                    overworld.setDayTime(1000);
                }
                case 1 -> overworld.setDayTime(24000 + 14000);
                case 2 -> overworld.setDayTime(8 * 24000 + 13500);
                case 3 -> {
                    ServerLevel end = server.getLevel(Level.END);
                    overworld.setDayTime(9 * 24000 + 1000);
                    platform(end, 40, 79, 0);
                    move(me, end, 40.5, 80, 0.5);
                }
                case 4 -> say("endfight phase " + EndFightData.get(server).machine().phase() + " stage " + NightmareState.stageOf(server));
                case 5 -> {
                    move(me, overworld, 0.5, homeY, 0.5);
                    overworld.setDayTime(10 * 24000 + 14000);
                }
                case 6 -> overworld.setDayTime(24 * 24000 + 13500);
                case 7 -> overworld.setDayTime(25 * 24000 + 1000);
                case 8 -> {
                    ServerLevel nether = server.getLevel(Level.NETHER);
                    platform(nether, 0, 69, 0);
                    move(me, nether, 0.5, 70, 0.5);
                }
                case 9 -> {
                    move(me, overworld, 0.5, homeY, 0.5);
                    overworld.setDayTime(26 * 24000 + 1000);
                }
                default -> {
                }
            }
        }

        private void fight(Stand s) {
            ServerPlayer p = s.player;
            p.getFoodData().setSaturation(5f);
            if (p.getMainHandItem().isEmpty()) {
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_SWORD));
            }
            List<LivingEntity> near = p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(4.0),
                    e -> e instanceof Enemy && e.isAlive());
            if (!near.isEmpty()) {
                p.attack(near.get(0));
                if (!near.get(0).isAlive()) {
                    kills++;
                }
            }
        }

        /** The walker goes outwards along a square spiral, half of the time, at walking speed. */
        private void walk() {
            if (total % 10 != 0 || (total / 6000) % 2 != 0) {
                return;
            }
            Stand s = stand("soak-walker");
            if (s == null || s.player.isDeadOrDying()) {
                return;
            }
            ServerLevel level = s.player.serverLevel();
            double x = s.player.getX();
            double z = s.player.getZ();
            double angle = Math.atan2(z, x);
            double radius = Math.max(200, Math.sqrt(x * x + z * z));
            angle += 2.0 / radius;
            radius += 2.0 * 120 / (2 * Math.PI * radius);
            double nx = Math.cos(angle) * radius;
            double nz = Math.sin(angle) * radius;
            int y = level.hasChunk((int) Math.floor(nx) >> 4, (int) Math.floor(nz) >> 4)
                    ? level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(nx), (int) Math.floor(nz)) + 1
                    : (int) s.player.getY();
            move(s, level, nx, y, nz);
        }

        private static String days(long ticks) {
            return String.format("%.2f", ticks / 24000.0);
        }

        private void command(ServerLevel level, double x, double y, double z, String cmd) {
            var source = server.createCommandSourceStack().withLevel(level).withPosition(new Vec3(x, y, z));
            int r = server.getCommands().performPrefixedCommand(source, cmd);
            say("command /" + cmd + " -> " + r);
        }

        private boolean at(double day, int n) {
            if (step == n && total >= (long) (day * SCRIPT_DAY)) {
                step = n + 1;
                say("script step " + n + " at day " + days(total) + " dayTime " + server.overworld().getDayTime());
                return true;
            }
            return false;
        }

        private void script() {
            ServerLevel overworld = server.overworld();
            ServerLevel nether = server.getLevel(Level.NETHER);
            ServerLevel end = server.getLevel(Level.END);
            if (at(1.0, 0)) {
                HardmodeCountdown.start(server);
            }
            if (at(2.0, 1)) {
                nether.getChunk(0, 0);
                platform(nether, 0, 69, 0);
                join("soak-nether", false, nether, 0.5, 70, 0.5);
            }
            if (step >= 2 && stand("soak-nether") == null) {
                join("soak-nether", false, nether, 0.5, 70, 0.5);
            }
            // A Blood Moon before the dragon: day 9, the first full moon night that can be one.
            if (at(3.0, 2)) {
                overworld.setDayTime(8 * 24000 + 13500);
            }
            if (at(5.0, 3)) {
                Stand base = stand("soak-base");
                command(overworld, base.player.getX(), base.player.getY(), base.player.getZ(), "bloodwither summon 140");
            }
            // The Bloodwither is left to itself for a day and a half, then the base player hurts it until it dies.
            if (step == 4 && total >= (long) (6.5 * SCRIPT_DAY) && total % 40 == 0) {
                ServerPlayer p = stand("soak-base").player;
                for (BloodWither w : overworld.getEntities(io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWitherMobs.BLOOD_WITHER.get(), x -> true)) {
                    w.invulnerableTime = 0;
                    w.hurt(overworld.damageSources().playerAttack(p), 100f);
                }
            }
            if (at(7.0, 4)) {
                say("bloodwithers left: " + overworld.getEntities(io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWitherMobs.BLOOD_WITHER.get(), x -> true).size());
            }
            if (at(8.0, 5)) {
                end.getChunk(6, 0);
                platform(end, 40, 79, 0);
                join("soak-end", false, end, 40.5, 80, 0.5);
            }
            if (step >= 6 && step < 9 && stand("soak-end") == null) {
                platform(end, 40, 79, 0);
                join("soak-end", false, end, 40.5, 80, 0.5);
            }
            // After a day in the End the dragons are hurt until dead, first the trial dragons, then the Ender Dragon.
            if (step == 6 && total >= (long) (9.0 * SCRIPT_DAY) && total % 40 == 0) {
                hurtDragons(end, stand("soak-end"));
            }
            if (at(11.0, 6)) {
                command(end, 0, 80, 0, "endfight status");
                say("endfight phase " + EndFightData.get(server).machine().phase() + " stage " + NightmareState.stageOf(server));
                // A Bloodwither that outlived the hits above is removed by death, so its death path runs too.
                for (BloodWither w : List.copyOf(overworld.getEntities(io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWitherMobs.BLOOD_WITHER.get(), x -> true))) {
                    say("killing the Bloodwither in phase " + w.phase() + " health " + w.getHealth());
                    w.kill();
                }
            }
            if (step >= 7 && stand("soak-under") == null) {
                ServerLevel under = server.getLevel(io.github.neworangecatfish.btcf.underworld.UnderworldTravel.UNDERWORLD);
                platform(under, 0, 99, 0);
                join("soak-under", false, under, 0.5, 100, 0.5);
            }
            // A Blood Moon after the dragon, the worst case; the day that follows it is an eclipse day.
            if (at(11.5, 7)) {
                overworld.setDayTime(24 * 24000 + 13500);
            }
            if (at(14.0, 8)) {
                long d = overworld.getDayTime() / 24000;
                overworld.setDayTime((d < 99 ? 99 : d / 100 * 100 + 99) * 24000 + 6000);
                say("calendar jumped to dayTime " + overworld.getDayTime());
            }
        }

        private void hurtDragons(ServerLevel end, Stand s) {
            if (s == null || s.player.isDeadOrDying()) {
                return;
            }
            ServerPlayer p = s.player;
            var source = end.damageSources().playerAttack(p);
            List<Entity> all = new ArrayList<>();
            end.getAllEntities().forEach(all::add);
            for (Entity e : all) {
                ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
                if (e instanceof EnderDragon d) {
                    d.hurt(d.head, source, 40f);
                } else if (e instanceof LivingEntity l && id != null && id.getNamespace().equals("iceandfire") && id.getPath().endsWith("_dragon")) {
                    l.invulnerableTime = 0;
                    l.hurt(source, 60f);
                }
            }
        }

        private static String stats(long[] values, int n) {
            long[] v = Arrays.copyOf(values, n);
            Arrays.sort(v);
            long sum = 0;
            for (long x : v) {
                sum += x;
            }
            return String.format("avg %.1f p50 %.1f p95 %.1f p99 %.1f max %.0f", sum / 1e6 / n, v[n / 2] / 1e6,
                    v[(int) (n * 0.95)] / 1e6, v[(int) (n * 0.99)] / 1e6, v[n - 1] / 1e6);
        }

        private void report() {
            if (sampled == 0) {
                return;
            }
            say("day " + days(total) + " mspt " + stats(sample, sampled) + " | with chunk work " + stats(wallSample, sampled));
            sampled = 0;
            StringBuilder who = new StringBuilder();
            for (Stand s : players) {
                who.append(' ').append(s.name).append('@').append(s.player.level().dimension().location().getPath()).append(' ')
                        .append(s.player.blockPosition().toShortString());
            }
            say("  players:" + who);
            say("  dayTime " + server.overworld().getDayTime() + " stage " + NightmareState.stage() + " bloodMoon " + NightmareState.bloodMoon()
                    + " eclipse " + NightmareState.eclipse() + " hell " + NightmareState.hell() + " event " + NightmareState.randomEvent()
                    + " rain " + server.overworld().isRaining() + " endfight " + EndFightData.get(server).machine().phase()
                    + " deaths " + deaths + " respawns " + respawns + " kills " + kills);
            for (ServerLevel level : server.getAllLevels()) {
                Map<String, Integer> byType = new TreeMap<>();
                Map<String, Integer> byCategory = new LinkedHashMap<>();
                int entities = 0;
                for (Entity e : level.getAllEntities()) {
                    if (e == null) {
                        continue;
                    }
                    entities++;
                    byType.merge(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(e.getType())), 1, Integer::sum);
                    byCategory.merge(e.getType().getCategory().getName(), 1, Integer::sum);
                }
                if (entities == 0 && level.players().isEmpty()) {
                    continue;
                }
                String top = byType.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(10)
                        .map(x -> x.getKey() + "=" + x.getValue()).reduce((a, b) -> a + " " + b).orElse("");
                suspects(level);
                long[] own = server.getTickTime(level.dimension());
                int near = 0;
                for (ServerPlayer p : level.players()) {
                    near += level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(64.0),
                            e -> e.getType().getCategory() == MobCategory.MONSTER).size();
                }
                say("  " + level.dimension().location() + " monsters within 64 blocks of its players " + near);
                say("  " + level.dimension().location() + " ms " + (own == null ? "?" : String.format("%.1f", Arrays.stream(own).average().orElse(0) / 1e6))
                        + " chunks " + level.getChunkSource().getLoadedChunksCount() + " players "
                        + level.players().size() + " entities " + entities + " " + byCategory + " top: " + top);
            }
        }

        /** Short-lived things that have lived far too long: stuck falling blocks, primed charges, projectiles. */
        private void suspects(ServerLevel level) {
            Map<String, Integer> old = new TreeMap<>();
            Map<String, String> where = new TreeMap<>();
            for (Entity e : level.getAllEntities()) {
                if (e == null || e.tickCount < 2400 || e instanceof LivingEntity || e instanceof net.minecraft.world.entity.item.ItemEntity) {
                    continue;
                }
                String key = String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(e.getType()));
                if (e instanceof net.minecraft.world.entity.item.FallingBlockEntity f) {
                    key += "[" + ForgeRegistries.BLOCKS.getKey(f.getBlockState().getBlock()) + "]";
                }
                old.merge(key, 1, Integer::sum);
                where.putIfAbsent(key, e.blockPosition().toShortString() + " age " + e.tickCount + " motion " + e.getDeltaMovement());
            }
            old.forEach((k, v) -> say("    old " + k + " x" + v + " e.g. at " + where.get(k)));
        }

        private void memory() {
            System.gc();
            var heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
            say("day " + days(total) + " heap after gc " + heap.getUsed() / 1048576 + " MB of max " + heap.getMax() / 1048576
                    + " MB, threads " + ManagementFactory.getThreadMXBean().getThreadCount());
            liveObjects();
        }

        /**
         * How many objects of the kinds that should not pile up are alive: worlds, player bodies (one for each player
         * online), chunks and our own classes. The whole table is written to run/soak to compare days.
         */
        private void liveObjects() {
            String table = histogram("histogram-tick" + total + ".txt");
            if (table == null) {
                return;
            }
            var wanted = java.util.Set.of("net.minecraft.server.level.ServerPlayer", "net.minecraft.server.level.ServerLevel",
                    "net.minecraft.world.level.chunk.LevelChunk", "net.minecraft.world.level.chunk.ProtoChunk",
                    "net.minecraft.server.level.ChunkHolder", "net.minecraft.world.entity.item.ItemEntity");
            StringBuilder line = new StringBuilder("  live:");
            List<String> ours = new ArrayList<>();
            for (String row : table.split("\n")) {
                String[] c = row.trim().split("\\s+");
                if (c.length < 4) {
                    continue;
                }
                if (wanted.contains(c[3])) {
                    line.append(' ').append(c[3].substring(c[3].lastIndexOf('.') + 1)).append('=').append(c[1]);
                } else if (c[3].startsWith("io.github.neworangecatfish.") && ours.size() < 8) {
                    ours.add(c[3].substring(c[3].lastIndexOf('.') + 1) + "=" + c[1]);
                }
            }
            say(line + " players online " + server.getPlayerList().getPlayerCount());
            say("  live, our largest: " + String.join(" ", ours));
        }

        /** Live objects by class, to compare between the start and the end of a run. */
        private String histogram(String file) {
            try {
                Object out = ManagementFactory.getPlatformMBeanServer().invoke(new ObjectName("com.sun.management:type=DiagnosticCommand"),
                        "gcClassHistogram", new Object[] {new String[0]}, new String[] {String[].class.getName()});
                Path dir = Path.of("soak");
                Files.createDirectories(dir);
                Files.writeString(dir.resolve(file), String.valueOf(out));
                return String.valueOf(out);
            } catch (Exception e) {
                say("no class histogram: " + e);
                return null;
            }
        }

        private Properties load() {
            if (!Files.exists(stateFile)) {
                return null;
            }
            try (var in = Files.newInputStream(stateFile)) {
                Properties p = new Properties();
                p.load(in);
                return p;
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        }

        private void stopListening() {
            MinecraftForge.EVENT_BUS.unregister(shieldListener);
            MinecraftForge.EVENT_BUS.unregister(startListener);
            MinecraftForge.EVENT_BUS.unregister(endListener);
        }

        private boolean done;

        private void finish() {
            done = true;
            stopListening();
            if (sampled > 0) {
                report();
            }
            memory();
            say("tick times by what was going on (ms; 50 is the limit; 'with chunk work' is the worst gap the players would feel)");
            buckets.forEach((what, t) -> {
                if (t.n > 0) {
                    say("  " + what + ": " + t.n + " ticks, " + stats(t.v, t.n) + ", worst with chunk work " + t.worstWall / 1_000_000);
                }
            });
            Properties p = new Properties();
            p.setProperty("total", Long.toString(total));
            p.setProperty("step", Integer.toString(step));
            p.setProperty("gameTime", Long.toString(server.overworld().getGameTime()));
            p.setProperty("dayTime", Long.toString(server.overworld().getDayTime()));
            try (var out = new PrintWriter(Files.newBufferedWriter(stateFile))) {
                p.store(out, "btcf soak");
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            for (Stand s : players) {
                ServerPlayer now = server.getPlayerList().getPlayer(s.player.getUUID());
                if (now != null) {
                    server.getPlayerList().remove(now);
                }
            }
            say("segment done at day " + days(total) + " deaths " + deaths + " respawns " + respawns + " kills " + kills);
            h.succeed();
        }
    }
}
