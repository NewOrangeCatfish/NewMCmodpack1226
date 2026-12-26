package io.github.neworangecatfish.btcf.diag;

import com.mojang.logging.LogUtils;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.diag.StallWatch;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

/**
 * When one server tick takes many seconds, writes where the server thread is to the log while it is still stuck there.
 * A long freeze seen in a test run had no known cause, because nothing says afterwards what the server was doing. It
 * only writes to the log and changes nothing in the game.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class StallLogger {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final long LIMIT_SECONDS = 5;
    private static final StallWatch WATCH = new StallWatch(LIMIT_SECONDS * 1_000_000_000L);
    private static volatile Thread watcher;

    private StallLogger() {}

    @SubscribeEvent
    public static void onStarted(ServerStartedEvent e) {
        Thread server = Thread.currentThread();
        Thread t = new Thread(() -> watch(server), "btcf-stall-watch");
        t.setDaemon(true);
        watcher = t;
        t.start();
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent e) {
        Thread t = watcher;
        watcher = null;
        if (t != null) {
            t.interrupt();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTickStart(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.START) {
            WATCH.tickStarted(System.nanoTime());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTickEnd(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) {
            long took = WATCH.tickEnded(System.nanoTime());
            if (took > 0) {
                LOGGER.warn("[btcf] the long tick ended after {} ms", took / 1_000_000);
            }
        }
    }

    private static void watch(Thread server) {
        while (watcher == Thread.currentThread() && server.isAlive()) {
            if (WATCH.shouldReport(System.nanoTime())) {
                StringBuilder stack = new StringBuilder();
                for (StackTraceElement frame : server.getStackTrace()) {
                    stack.append("\n    at ").append(frame);
                }
                LOGGER.warn("[btcf] a server tick is taking over {} s. The server thread ({}) is here:{}", LIMIT_SECONDS, server.getState(), stack);
            }
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                return;
            }
        }
    }
}
