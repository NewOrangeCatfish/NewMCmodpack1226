package btcfshots;

import java.io.IOException;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import io.github.neworangecatfish.btcf.spawn.HardcoreSpawn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Times respawns in the real client. NOT part of the mod: compiled only with tools/client_shots/shots.gradle, and idle
 * unless -Dbtcf.respawn.out names a file. Run it with tools/client_shots/respawn_timing.py.
 *
 * It makes a normal survival world, lets it settle, then dies again and again, pressing Respawn as soon as the button is
 * active. Every server tick, client tick and drawn frame is written with its time, so the analysis can find the longest
 * stop around each death. A tick or frame that takes over 400 ms also writes where that thread was.
 */
@Mod.EventBusSubscriber(modid = "btcf", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class RespawnTiming {
    private RespawnTiming() {}

    private static final String OUT = System.getProperty("btcf.respawn.out");
    private static final int DEATHS = Integer.getInteger("btcf.respawn.deaths", 12);
    private static final long SEED = Long.getLong("btcf.respawn.seed", 1218);
    private static final long STALL = 400_000_000L;

    private enum Step { TITLE, LOADING, SETTLE, BASELINE, CONTROL, KILL, DEAD, CLICKED, AFTER, REST, DONE }

    private static final ConcurrentLinkedQueue<String> LINES = new ConcurrentLinkedQueue<>();
    private static Step step = Step.TITLE;
    private static long since;
    private static int death;
    private static boolean alive;

    private static volatile long lastFrame;
    private static volatile long lastTickStart;
    private static volatile Thread renderThread;
    private static volatile Thread serverThread;
    private static Thread watchdog;

    private static void log(String line) {
        LINES.add(System.nanoTime() + " " + line);
    }

    private static void next(Step to) {
        step = to;
        since = System.nanoTime();
    }

    private static double secondsIn() {
        return (System.nanoTime() - since) / 1e9;
    }

    private static long gcMillis() {
        long total = 0;
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            total += Math.max(0, gc.getCollectionTime());
        }
        return total;
    }

    @SubscribeEvent
    public static void frame(TickEvent.RenderTickEvent e) {
        if (OUT != null && e.phase == TickEvent.Phase.START) {
            renderThread = Thread.currentThread();
            lastFrame = System.nanoTime();
            log("frame");
        }
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent e) {
        if (OUT != null) {
            if (e.phase == TickEvent.Phase.START) {
                serverThread = Thread.currentThread();
                lastTickStart = System.nanoTime();
                log("start");
            } else {
                log("end");
            }
        }
    }

    private static void watch() {
        long seenFrame = 0;
        long seenTick = 0;
        while (true) {
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                return;
            }
            long now = System.nanoTime();
            long frame = lastFrame;
            long tick = lastTickStart;
            if (frame != 0 && frame != seenFrame && now - frame > STALL) {
                seenFrame = frame;
                stack("render", renderThread);
            }
            if (tick != 0 && tick != seenTick && now - tick > STALL) {
                seenTick = tick;
                stack("server", serverThread);
            }
        }
    }

    private static void stack(String name, Thread thread) {
        if (thread == null) {
            return;
        }
        StringBuilder s = new StringBuilder("stall " + name + " step=" + step + " death=" + death);
        for (StackTraceElement at : thread.getStackTrace()) {
            s.append(" | ").append(at);
        }
        log(s.toString());
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (OUT == null || e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        log("client gc=" + gcMillis());
        if (watchdog == null) {
            watchdog = new Thread(RespawnTiming::watch, "respawn-timing-watchdog");
            watchdog.setDaemon(true);
            watchdog.start();
        }
        flush();
        if (mc.getOverlay() != null) {
            return;
        }
        MinecraftServer server = mc.getSingleplayerServer();
        switch (step) {
            case TITLE -> {
                if (mc.screen instanceof TitleScreen) {
                    LevelSettings settings = new LevelSettings("respawn-timing", GameType.SURVIVAL, false, Difficulty.NORMAL,
                            true, new GameRules(), WorldDataConfiguration.DEFAULT);
                    mc.createWorldOpenFlows().createFreshLevel("respawn-timing", settings, new WorldOptions(SEED, true, false),
                            WorldPresets::createNormalWorldDimensions);
                    next(Step.LOADING);
                }
            }
            case LOADING -> {
                if (mc.player != null && mc.screen == null && server != null) {
                    server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
                            "gamerule doDaylightCycle false"));
                    server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
                            "time set 6000"));
                    next(Step.SETTLE);
                }
            }
            case SETTLE -> {
                if (secondsIn() > 90) {
                    log("mark baseline");
                    next(Step.BASELINE);
                }
            }
            case BASELINE -> {
                if (secondsIn() > 30) {
                    log("mark control");
                    // a made-up stop of 0.7 s on each thread: the numbers must show it, or the timing is not to be trusted
                    server.execute(() -> sleep(700));
                    sleep(700);
                    next(Step.CONTROL);
                }
            }
            case CONTROL -> {
                if (secondsIn() > 5) {
                    log("mark controlend");
                    next(Step.REST);
                }
            }
            case KILL -> {
                death++;
                alive = false;
                ServerPlayer p = server.getPlayerList().getPlayers().get(0);
                log("kill " + death + " at " + p.blockPosition().toShortString().replace(" ", ""));
                server.execute(p::kill);
                next(Step.DEAD);
            }
            case DEAD -> {
                Button respawn = respawnButton(mc);
                if (respawn != null && respawn.active) {
                    server.execute(() -> columns(server, death)); // queued ahead of the click's packet
                    log("click " + death);
                    respawn.onPress();
                    next(Step.CLICKED);
                }
            }
            case CLICKED -> {
                boolean up = mc.player != null && !(mc.screen instanceof DeathScreen) && mc.player.getHealth() > 0;
                if (up && !alive) {
                    alive = true;
                    log("alive " + death);
                }
                if (alive && mc.screen == null) {
                    log("ingame " + death + " at " + mc.player.blockPosition().toShortString().replace(" ", ""));
                    next(Step.AFTER);
                } else if (secondsIn() > 90) {
                    log("failed " + death + " screen=" + mc.screen);
                    mc.stop();
                    next(Step.DONE);
                }
            }
            case AFTER -> {
                if (mc.screen instanceof DeathScreen) {
                    log("unexpected " + death);
                    Button respawn = respawnButton(mc);
                    if (respawn != null && respawn.active) {
                        respawn.onPress();
                        next(Step.REST);
                    }
                } else if (secondsIn() > 15) {
                    int n = death;
                    server.execute(() -> log("where " + n + " at "
                            + server.getPlayerList().getPlayers().get(0).blockPosition().toShortString().replace(" ", "")));
                    log("after " + death);
                    next(Step.REST);
                }
            }
            case REST -> {
                if (secondsIn() > 5) {
                    if (death < DEATHS) {
                        next(Step.KILL);
                    } else {
                        log("mark done");
                        flush();
                        mc.stop();
                        next(Step.DONE);
                    }
                }
            }
            case DONE -> { }
        }
    }

    /** What the server has ready of the places drawn at this death, seen when Respawn is pressed. */
    private static void columns(MinecraftServer server, int death) {
        ServerPlayer p = server.getPlayerList().getPlayers().get(0);
        ServerLevel level = server.overworld();
        StringBuilder s = new StringBuilder("columns " + death);
        for (BlockPos c : HardcoreSpawn.plannedColumns(p.getUUID())) {
            boolean made = level.getChunkSource().getChunkNow(c.getX() >> 4, c.getZ() >> 4) != null;
            s.append(" | ").append(c.getX()).append(',').append(c.getZ()).append(made ? " made" : " not made");
            if (made) {
                BlockPos at = HardcoreSpawn.surface(level, c.getX(), c.getZ(), level.getChunkSource().getGenerator().getSeaLevel());
                s.append(at == null ? " unfit" : " y=" + at.getY() + (HardcoreSpawn.isBlacklisted(level, at) ? " bad biome" : " fit"));
            }
        }
        log(s.toString());
    }

    /** The death screen's first button is Respawn (the second goes to the title screen). */
    private static Button respawnButton(Minecraft mc) {
        if (mc.screen instanceof DeathScreen screen) {
            for (GuiEventListener child : screen.children()) {
                if (child instanceof Button b) {
                    return b;
                }
            }
        }
        return null;
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void flush() {
        if (LINES.isEmpty()) {
            return;
        }
        List<String> out = new ArrayList<>();
        for (String line = LINES.poll(); line != null; line = LINES.poll()) {
            out.add(line);
        }
        try {
            Files.write(Path.of(OUT), out, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.out.println("respawn timing: cannot write " + e);
        }
    }
}
