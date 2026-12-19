package io.github.neworangecatfish.btcf.worldgen_gate;

import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Whether the Ender Dragon has been killed in the running world, readable from any thread. World generation runs on worker
 * threads and must not touch the saved-data storage, so the flag is mirrored into a volatile field: loaded when the server
 * starts, set by {@link #markDefeated}, cleared when the server stops.
 */
@Mod.EventBusSubscriber(modid = io.github.neworangecatfish.btcf.BtcfInfo.MOD_ID)
public final class DragonGate {
    private DragonGate() {}

    private static volatile boolean defeated;
    /** Test seam: lets a unit test or GameTest decide without a server. Null means use the mirrored flag. */
    public static volatile Boolean forced;

    public static boolean defeated() {
        Boolean f = forced;
        return f != null ? f : defeated;
    }

    /** Called on the server thread when the dragon dies (after {@code WorldProgressData.dragonDefeated} is set). */
    public static void markDefeated() {
        defeated = true;
    }

    public static void refresh(MinecraftServer server) {
        defeated = WorldProgressData.get(server).dragonDefeated;
    }

    @SubscribeEvent
    public static void onStarting(ServerStartingEvent e) {
        refresh(e.getServer());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        defeated = false;
    }
}
