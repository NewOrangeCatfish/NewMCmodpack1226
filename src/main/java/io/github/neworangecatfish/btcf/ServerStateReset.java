package io.github.neworangecatfish.btcf;

import io.github.neworangecatfish.btcf.cake.PoweredCakes;
import io.github.neworangecatfish.btcf.endfight.ElementalAttacks;
import io.github.neworangecatfish.btcf.locator.PileTracers;
import io.github.neworangecatfish.btcf.mob.squid.SquidEvents;
import io.github.neworangecatfish.btcf.music.JukeboxHook;
import io.github.neworangecatfish.btcf.nightmare.CrimsonBottleItem;
import io.github.neworangecatfish.btcf.nightmare.NightmareEvents;
import io.github.neworangecatfish.btcf.nightmare.NightmareToggles;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The game keeps running when a player leaves a world and opens another, so anything kept in a static field has to be
 * dropped when the server stops. Otherwise it keeps the old world in memory or acts on the next one.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class ServerStateReset {
    private ServerStateReset() {}

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent e) {
        reset();
    }

    public static void reset() {
        SquidEvents.clear();
        JukeboxHook.clear();
        PileTracers.clear();
        PoweredCakes.clear();
        ElementalAttacks.clear();
        NightmareToggles.clearPending();
        NightmareEvents.clearPending();
        io.github.neworangecatfish.btcf.nightmare.ZombieVariants.clearTracked();
        CrimsonBottleItem.clear();
        io.github.neworangecatfish.btcf.spawn.HardcoreSpawn.clearPlanned();
    }
}
