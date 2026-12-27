package io.github.neworangecatfish.oat.bench;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.neworangecatfish.oat.base.OatSwitches;
import io.github.neworangecatfish.oat.base.Samples;
import io.github.neworangecatfish.oat.meter.BlockEntityTime;
import io.github.neworangecatfish.oat.meter.ServerMeter;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** The server side of a measuring run: set up, warm up, measure, report. */
final class ServerRun {
    private static final Logger LOG = LogManager.getLogger("oat");

    final Scenario scenario;
    private final int warmup = Integer.getInteger("oat.bench.warmup", 2400);
    private final int measure = Integer.getInteger("oat.bench.ticks", 2400);
    private final Samples ticks;
    private volatile boolean done;
    volatile double titleSeconds;
    volatile long titleHeapMb;
    private int tick = -100;
    private long start;
    private long startBytes;
    private long bytes;
    private long blockEntityNanos;
    private long measureStartMs;
    private long[] garbage;

    ServerRun(Scenario scenario) {
        this.scenario = scenario;
        this.ticks = new Samples(measure);
    }

    boolean done() {
        return done;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onStart(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            start = System.nanoTime();
            startBytes = ServerMeter.threadBytes();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onEnd(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || done) {
            return;
        }
        long took = System.nanoTime() - start;
        long made = ServerMeter.threadBytes() - startBytes;
        MinecraftServer server = event.getServer();
        if (server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        try {
            // A few seconds after the player joined, so that the chunks around the spawn point are there.
            if (++tick == 0) {
                scenario.setUp(server, player);
                LOG.info("bench: scene set, warming up for {} ticks", warmup);
            } else if (tick > 0) {
                scenario.tick(server, player, tick);
                if (tick == warmup) {
                    System.gc();
                    garbage = ServerMeter.garbage();
                    BlockEntityTime.take();
                    measureStartMs = System.currentTimeMillis();
                    LOG.info("bench: measuring {} ticks", measure);
                } else if (tick > warmup) {
                    ticks.add(took);
                    bytes += made;
                    blockEntityNanos += BlockEntityTime.take();
                    if (tick == warmup + measure) {
                        report(server);
                        done = true;
                    }
                }
            }
        } catch (Exception e) {
            LOG.error("bench: FAILED", e);
            done = true;
        }
    }

    private void report(MinecraftServer server) throws IOException {
        long[] now = ServerMeter.garbage();
        ServerMeter.Counts n = ServerMeter.count(server);
        System.gc();
        Samples.Summary s = ticks.summary();
        List<String> out = new ArrayList<>();
        out.add("scenario=" + scenario.name());
        out.add("ticks=" + s.count());
        // When the measured ticks ran, so that Hotspots can leave the set-up and warm-up samples out.
        out.add("measure_start_ms=" + measureStartMs);
        out.add("measure_end_ms=" + System.currentTimeMillis());
        out.add(number("mspt_avg", s.avg() / 1e6));
        out.add(number("mspt_p50", s.p50() / 1e6));
        out.add(number("mspt_p95", s.p95() / 1e6));
        out.add(number("mspt_p99", s.p99() / 1e6));
        out.add(number("mspt_max", s.max() / 1e6));
        out.add(number("block_entity_ms", blockEntityNanos / 1e6 / Math.max(1, s.count())));
        out.add(number("alloc_kb_per_tick", bytes / 1024.0 / Math.max(1, s.count())));
        out.add("gc_count=" + (now[0] - garbage[0]));
        out.add("gc_ms=" + (now[1] - garbage[1]));
        out.add("heap_mb=" + ServerMeter.heapUsedMb());
        out.add("chunks=" + n.chunks());
        int mobs = 0;
        for (Entity e : server.overworld().getAllEntities()) {
            if (e instanceof Mob) {
                mobs++;
            }
        }
        out.add("mobs=" + mobs);
        boolean spawning = server.overworld().getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
        out.add("mob_spawning=" + spawning);
        // Strangers in a scene that brings its own load would make the numbers about something else.
        if (!scenario.spawning() && (spawning || mobs > scenario.ownMobs())) {
            throw new IllegalStateException("mobs spawned into the " + scenario.name() + " scene: " + mobs + " mobs, spawning " + spawning);
        }
        out.add("entities=" + n.entities());
        out.add("block_entities=" + n.blockEntities());
        out.add(number("title_seconds", titleSeconds));
        out.add("title_heap_mb=" + titleHeapMb);
        out.add("mods=" + ModList.get().size());
        out.add("oat_off=" + OatSwitches.get().keys().stream().filter(k -> !OatSwitches.on(k)).toList());
        out.addAll(scenario.check(server));
        Path file = Path.of(System.getProperty("oat.bench.out", "oat-bench.txt"));
        Files.write(file, out, StandardCharsets.UTF_8);
        LOG.info("bench: done, {}", String.join(", ", out));
    }

    private static String number(String key, double value) {
        return String.format(Locale.ROOT, "%s=%.2f", key, value);
    }
}
