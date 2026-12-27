package io.github.neworangecatfish.btcf.spawn;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.hardmode.HardmodeRules;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The hardmode warning period (owner, 2026-12-20). The first lit Nether portal (or the first visit to the Nether) no longer
 * starts the hardmode at once: it stores the day time at which it begins ({@link WorldProgressData#hardmodeAt}, 3 days later
 * by default, server config {@code hardmode-warning-days}) and warns everyone in chat, again when 2 and 1 days are left. When
 * the day time reaches that mark the world flag {@link WorldProgressData#netherReached} is set, and everything that reads it
 * (Nightmare stage 1, Blood Moons and their HUD line, new moon gloom, M.E.A. level, hardcore spawn ring) follows.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class HardmodeCountdown {
    private HardmodeCountdown() {}

    /** Called when a portal is lit or the Nether is first entered; does nothing when a countdown runs or the hardmode is on. */
    public static void start(MinecraftServer server) {
        int days = BtcfConfig.hardmodeWarningDays();
        // Nightmare Mode's Real Time, where a day lasts 12 hours, waits one day instead of three (BlockPortalMixin, MIT)
        start(server, io.github.neworangecatfish.btcf.nightmare.NightmareToggles.realTime() ? Math.min(days, 1) : days);
    }

    /** The same with an explicit number of days. */
    public static void start(MinecraftServer server, int graceDays) {
        start(server, WorldProgressData.get(server), graceDays, server.overworld().getDayTime());
    }

    /** Test seam: works on any progress object (tests pass a private one, so they never touch the world's real flags). */
    public static void start(MinecraftServer server, WorldProgressData w, int graceDays, long dayTime) {
        if (w.netherReached || w.hardmodeAt >= 0) {
            return;
        }
        if (graceDays <= 0) {
            begin(server, w);
            return;
        }
        w.hardmodeAt = HardmodeRules.startAt(dayTime, graceDays);
        w.hardmodeWarned = graceDays;
        w.setDirty();
        announce(server, HardmodeRules.warning(graceDays));
        frighten(server);
    }

    /** Nightmare Mode: the first lit portal fills everyone above ground with fear (BlockPortalMixin, MIT). */
    private static void frighten(MinecraftServer server) {
        if (!io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled()) {
            return;
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.level().dimension() != net.minecraft.world.level.Level.NETHER) {
                io.github.neworangecatfish.btcf.net.BtcfNetwork.sendCue(p, io.github.neworangecatfish.btcf.net.BtcfNetwork.ClientCue.FEAR_FLOOR,
                        io.github.neworangecatfish.btcf.core.nightmare.FearRules.PORTAL, 0);
            }
        }
    }

    /** Days left for the HUD (0 when the hardmode is on or no portal was lit). */
    public static int daysLeft(MinecraftServer server) {
        WorldProgressData w = WorldProgressData.get(server);
        if (w.netherReached) {
            return 0;
        }
        return HardmodeRules.daysLeft(w.hardmodeAt, server.overworld().getDayTime());
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.getServer().getTickCount() % 20 != 7) {
            return;
        }
        WorldProgressData w = WorldProgressData.get(e.getServer());
        if (!w.netherReached && w.hardmodeAt >= 0) {
            check(e.getServer(), w, e.getServer().overworld().getDayTime());
        }
    }

    /** One check at a given day time: begin the hardmode when due, else warn when a day boundary was crossed. */
    public static void check(MinecraftServer server, WorldProgressData w, long dayTime) {
        if (w.netherReached || w.hardmodeAt < 0) {
            return;
        }
        if (HardmodeRules.due(w.hardmodeAt, dayTime)) {
            begin(server, w);
            return;
        }
        int left = HardmodeRules.daysLeft(w.hardmodeAt, dayTime);
        if (left > 0 && left < w.hardmodeWarned) {
            w.hardmodeWarned = left;
            w.setDirty();
            announce(server, HardmodeRules.warning(left));
        }
    }

    private static void begin(MinecraftServer server, WorldProgressData w) {
        w.netherReached = true;
        w.hardmodeWarned = 0;
        w.setDirty();
        announce(server, "The hardmode has begun.");
    }

    private static void announce(MinecraftServer server, String text) {
        if (text == null) {
            return;
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.sendSystemMessage(Component.literal(text).withStyle(ChatFormatting.DARK_RED));
        }
    }
}
