package io.github.neworangecatfish.btcf.time;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.time.TickRateRules;
import io.github.neworangecatfish.btcf.net.BtcfNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Master of Time: the world speed. The idea comes from the BTW add-on Master Of Time by Dravigen (CC BY 4.0); this is new code.
 * Speeding up and slowing down change how many milliseconds the server loop gives a tick ({@code MinecraftServerPaceMixin}); a frozen
 * world skips its blocks, entities, weather and clock but keeps the players, chunks and network alive (the {@code *FreezeMixin}s read
 * {@link #worldFrozen()}). The speed is not saved: a world always starts at normal speed. Never run in a real game window (no client
 * here); the server side is covered by GameTests.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class MasterOfTime {
    private MasterOfTime() {}

    private static volatile float rate = 1.0F;
    private static volatile boolean frozen;
    private static volatile int stepTicks;
    /** True for the tick being run when the world must stand still. */
    private static volatile boolean skipWorld;
    private static final TickRateRules.Pacer PACER = new TickRateRules.Pacer();

    // speed test
    private static volatile boolean testing;
    private static boolean testMax;
    private static float testRestoreRate;
    private static long testStartNanos;
    private static long countStartNanos;
    private static long countedTicks;
    private static boolean counting;
    private static int testDurationSeconds;

    public static float rate() {
        return rate;
    }

    public static boolean frozen() {
        return frozen;
    }

    /** True while the world should not tick (frozen and no step pending). */
    public static boolean worldFrozen() {
        return skipWorld;
    }

    /** Test hook: makes the world frozen or not for the code that runs right now, without waiting for the next tick. */
    public static void forceFrozenForTest(boolean on) {
        skipWorld = on;
    }

    public static boolean isTesting() {
        return testing;
    }

    /** Sets the speed (clamped to 0.01 to 250) and thaws a frozen world. */
    public static void setRate(MinecraftServer server, float wanted) {
        rate = TickRateRules.clamp(wanted);
        frozen = false;
        stepTicks = 0;
        PACER.reset();
        publish(server);
    }

    public static void reset(MinecraftServer server) {
        setRate(server, 1.0F);
    }

    public static void freeze(MinecraftServer server) {
        frozen = true;
        publish(server);
    }

    public static void unfreeze(MinecraftServer server) {
        frozen = false;
        stepTicks = 0;
        publish(server);
    }

    /** Lets a frozen world run this many more ticks, then freezes it again. A world that is not frozen is frozen first. */
    public static void step(MinecraftServer server, int ticks) {
        if (!frozen) {
            frozen = true;
            publish(server);
        }
        stepTicks = Math.max(0, stepTicks) + Math.max(1, ticks);
    }

    /** Extra milliseconds to add to the 50 the loop already adds to the tick clock (negative when the tick must be shorter). */
    public static long extraMillisForNextTick() {
        if (frozen) {
            return 0L;
        }
        float r = rate;
        if (r == 1.0F) {
            return 0L;
        }
        return PACER.nextMillis(r) - TickRateRules.NORMAL_TICK_MILLIS;
    }

    /** True if the caller is allowed to change the world speed: an operator, or the owner of a single player world. */
    public static boolean mayControl(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        return player.hasPermissions(2) || server != null && !server.isDedicatedServer() && server.isSingleplayerOwner(player.getGameProfile());
    }

    /** Tells every client the speed (clients scale their own game when the player is affected). */
    public static void publish(MinecraftServer server) {
        if (server == null) {
            return;
        }
        BtcfNetwork.sendTimeToAll(rate, frozen);
    }

    // ---- speed test ----

    public static void startSpeedTest(MinecraftServer server, boolean max) {
        testing = true;
        testMax = max;
        testRestoreRate = rate;
        testStartNanos = System.nanoTime();
        counting = false;
        countedTicks = 0;
        testDurationSeconds = max ? TickRateRules.MAX_SPEED_TEST_SECONDS : TickRateRules.SPEED_TEST_SECONDS;
        if (max) {
            rate = TickRateRules.MAX_TEST_RATE;
            frozen = false;
            PACER.reset();
        }
    }

    private static void sampleTest(MinecraftServer server) {
        long now = System.nanoTime();
        double seconds = (now - testStartNanos) / 1e9;
        if (!counting) {
            if (seconds >= TickRateRules.TEST_WARMUP_SECONDS) {
                counting = true;
                countStartNanos = now;
                countedTicks = 0;
            }
            return;
        }
        countedTicks++;
        if (seconds >= testDurationSeconds) {
            float result = TickRateRules.rateOf(countedTicks, now - countStartNanos);
            boolean max = testMax;
            testing = false;
            counting = false;
            if (max) {
                setRate(server, testRestoreRate);
            }
            server.getPlayerList().broadcastSystemMessage(Component.translatable(max ? "btcf.tick.maxspeedtest.result" : "btcf.tick.speedtest.result",
                    TickRateRules.describe(result)), false);
        }
    }

    // ---- events ----

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.START) {
            if (frozen && stepTicks > 0) {
                stepTicks--;
                skipWorld = false;
            } else {
                skipWorld = frozen;
            }
        } else if (testing) {
            sampleTest(e.getServer());
        }
    }

    @SubscribeEvent
    public static void onStarting(ServerStartingEvent e) {
        clear();
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        clear();
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            BtcfNetwork.sendTime(p, rate, frozen);
        }
    }

    /** Back to normal speed (a new or stopped server). */
    public static void clear() {
        rate = 1.0F;
        frozen = false;
        stepTicks = 0;
        skipWorld = false;
        testing = false;
        counting = false;
        PACER.reset();
    }
}
