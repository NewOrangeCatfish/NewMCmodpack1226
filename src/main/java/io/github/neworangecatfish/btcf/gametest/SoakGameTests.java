package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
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
            join("soak-base", false, overworld, 0.5, surface(overworld, 0, 0) + 1, 0.5);
            join("soak-walker", false, overworld, 200.5, surface(overworld, 200, 0) + 1, 0.5);
            join("soak-mortal", true, overworld, -120.5, surface(overworld, -120, 0) + 1, 0.5);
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
            if (!s.mortal && !s.player.getAbilities().invulnerable) {
                s.player.getAbilities().invulnerable = true;
                s.player.onUpdateAbilities();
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
                tickStart = System.nanoTime();
                if (watchdog == null) {
                    watch(Thread.currentThread());
                }
            }
        }

        private Thread watchdog;

        /** A stall is over before the tick can report it, so another thread looks at where the server thread is. */
        private void watch(Thread serverThread) {
            watchdog = new Thread(() -> {
                while (serverThread.isAlive()) {
                    long began = tickStart;
                    long ms = (System.nanoTime() - began) / 1_000_000;
                    if (began != 0 && ms > 4000 && lastEnd < began) {
                        StringBuilder stack = new StringBuilder("stall: " + ms + " ms in one tick, " + serverThread.getState());
                        StackTraceElement[] frames = serverThread.getStackTrace();
                        for (int i = 0; i < Math.min(frames.length, 45); i++) {
                            stack.append("\n[soak]     at ").append(frames[i]);
                        }
                        say(stack.toString());
                    }
                    try {
                        Thread.sleep(3000);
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
                wallSample[sampled] = lastEnd == 0 ? sample[sampled] : now - lastEnd;
                if (now - tickStart > 250_000_000L) {
                    say("slow tick " + (now - tickStart) / 1_000_000 + " ms at day " + days(total));
                }
                lastEnd = now;
                sampled++;
                ran++;
                total++;
                drive();
                if (sampled == sample.length) {
                    report();
                }
                if (total % 24000 == 0) {
                    memory();
                }
                if (ran >= segmentTicks) {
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
                s.channel.releaseOutbound();
                ServerPlayer now = server.getPlayerList().getPlayer(s.player.getUUID());
                if (now != null) {
                    s.player = now;
                }
                ServerPlayer p = s.player;
                if (p.isDeadOrDying()) {
                    if (s.deadTicks++ == 0) {
                        deaths++;
                    }
                    if (s.deadTicks > 40) {
                        long t = System.nanoTime();
                        s.player = server.getPlayerList().respawn(p, false);
                        s.player.connection.player = s.player;
                        // The position logged below is still the world spawn: the hardcore spawn's teleport waits for a
                        // client to confirm it, and a stand-in has none. The time includes choosing and loading it.
                        say("respawn took " + (System.nanoTime() - t) / 1_000_000 + " ms at " + s.player.blockPosition().toShortString());
                        // Stand-ins do not swim, and a world can have its spawn under the sea: back to a spot above water.
                        move(s, server.overworld(), -119.5, surface(server.overworld(), -120, 0) + 1, 0.5);
                        s.deadTicks = 0;
                        respawns++;
                    }
                    continue;
                }
                guard(s);
                p.doTick();
                if (s.anchor != null && total % 20 == 10 && p.position().distanceToSqr(s.anchor) > 4.0) {
                    move(s, p.serverLevel(), s.anchor.x, s.anchor.y, s.anchor.z);
                }
                if (total % 20 == 0) {
                    fight(s);
                }
            }
            walk();
            if (total % 36000 == 30000) {
                Stand m = stand("soak-mortal");
                if (m != null && !m.player.isDeadOrDying()) {
                    m.player.kill();
                }
            }
            script();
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
            if (at(5.0, 2)) {
                Stand base = stand("soak-base");
                command(overworld, base.player.getX(), base.player.getY(), base.player.getZ(), "bloodwither summon 140");
            }
            // The Bloodwither is left to itself for a day and a half, then the base player hurts it until it dies.
            if (step == 3 && total >= (long) (6.5 * SCRIPT_DAY) && total % 40 == 0) {
                ServerPlayer p = stand("soak-base").player;
                for (BloodWither w : overworld.getEntities(io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWitherMobs.BLOOD_WITHER.get(), x -> true)) {
                    w.invulnerableTime = 0;
                    w.hurt(overworld.damageSources().playerAttack(p), 100f);
                }
            }
            if (at(7.0, 3)) {
                say("bloodwithers left: " + overworld.getEntities(io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWitherMobs.BLOOD_WITHER.get(), x -> true).size());
            }
            if (at(8.0, 4)) {
                end.getChunk(6, 0);
                platform(end, 40, 79, 0);
                join("soak-end", false, end, 40.5, 80, 0.5);
            }
            if (step >= 5 && step < 8 && stand("soak-end") == null) {
                platform(end, 40, 79, 0);
                join("soak-end", false, end, 40.5, 80, 0.5);
            }
            // After a day in the End the dragons are hurt until dead, first the trial dragons, then the Ender Dragon.
            if (step == 5 && total >= (long) (9.0 * SCRIPT_DAY) && total % 40 == 0) {
                hurtDragons(end);
            }
            if (at(11.0, 5)) {
                command(end, 0, 80, 0, "endfight status");
                say("endfight phase " + EndFightData.get(server).machine().phase() + " stage " + NightmareState.stageOf(server));
                // A Bloodwither that outlived the hits above is removed by death, so its death path runs too.
                for (BloodWither w : List.copyOf(overworld.getEntities(io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWitherMobs.BLOOD_WITHER.get(), x -> true))) {
                    say("killing the Bloodwither in phase " + w.phase() + " health " + w.getHealth());
                    w.kill();
                }
            }
            if (step >= 6 && stand("soak-under") == null) {
                ServerLevel under = server.getLevel(io.github.neworangecatfish.btcf.underworld.UnderworldTravel.UNDERWORLD);
                platform(under, 0, 99, 0);
                join("soak-under", false, under, 0.5, 100, 0.5);
            }
            if (at(14.0, 6)) {
                long d = overworld.getDayTime() / 24000;
                overworld.setDayTime((d < 99 ? 99 : d / 100 * 100 + 99) * 24000 + 6000);
                say("calendar jumped to dayTime " + overworld.getDayTime());
            }
        }

        private void hurtDragons(ServerLevel end) {
            Stand s = stand("soak-end");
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
        }

        /** Live objects by class, to compare between the start and the end of a run. */
        private void histogram(String file) {
            try {
                Object out = ManagementFactory.getPlatformMBeanServer().invoke(new ObjectName("com.sun.management:type=DiagnosticCommand"),
                        "gcClassHistogram", new Object[] {new String[0]}, new String[] {String[].class.getName()});
                Path dir = Path.of("soak");
                Files.createDirectories(dir);
                Files.writeString(dir.resolve(file), String.valueOf(out));
            } catch (Exception e) {
                say("no class histogram: " + e);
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
            MinecraftForge.EVENT_BUS.unregister(startListener);
            MinecraftForge.EVENT_BUS.unregister(endListener);
        }

        private void finish() {
            stopListening();
            if (sampled > 0) {
                report();
            }
            memory();
            histogram("histogram-day" + (total / 24000) + ".txt");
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
            say("segment done at day " + days(total));
            h.succeed();
        }
    }
}
