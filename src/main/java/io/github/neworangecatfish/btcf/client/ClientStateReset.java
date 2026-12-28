package io.github.neworangecatfish.btcf.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.CancerMode;
import io.github.neworangecatfish.btcf.nightmare.client.HellClient;
import io.github.neworangecatfish.btcf.nightmare.client.NightmareSky;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * What the server last told this client (Nightmare HUD, Hell sky, Cancer Mode, hardmode countdown) lives in static fields. The server
 * repeats it every few seconds, but until then a player who leaves a Hell night or Cancer Mode world and joins another one would see its
 * red sky, rainbow fog or "Hardmode in 2 Days" line. This puts it all back to "off" when the client leaves a world.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientStateReset {
    private ClientStateReset() {}

    /** Back to the state of a client that has not heard from a server yet. */
    public static void resetAll() {
        resetHud();
        ClientFear.reset();
        io.github.neworangecatfish.btcf.core.difficulty.ModeSnapshot.setClient(
                io.github.neworangecatfish.btcf.core.difficulty.ModeSnapshot.STANDARD);
        CancerMode.clientOn = false; // CancerMode needs the game's sound registry, so JUnit cannot load it; the HUD part below is tested
    }

    /** The Nightmare HUD, hardmode countdown, Hell sky and eclipse. */
    public static void resetHud() {
        StatusHud.setNightmare(false, 0, false);
        StatusHud.setHardmodeDays(0);
        StatusHud.setModes(0);
        HellClient.setOn(false);
        NightmareSky.setEclipse(false); // black sky and eclipsed mobs
    }

    @SubscribeEvent
    public static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
        resetAll();
    }
}
