package io.github.neworangecatfish.btcf.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import io.github.neworangecatfish.btcf.nightmare.client.HellClient;
import io.github.neworangecatfish.btcf.nightmare.client.NightmareSky;
import org.junit.jupiter.api.Test;

class ClientStateResetTest {
    @Test
    void leavingAWorldClearsWhatTheLastServerSaid() {
        StatusHud.setNightmare(true, 3, true);
        StatusHud.setHardmodeDays(2);
        HellClient.setOn(true);
        StatusHud.setModes(io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.DARK_STORMY_NIGHT);
        NightmareSky.setEclipse(true);

        ClientStateReset.resetHud();

        assertFalse(StatusHud.nightmareOn(), "Nightmare HUD");
        assertFalse(StatusHud.bloodMoonOn(), "Blood Moon line");
        assertEquals(0, StatusHud.stage(), "stage");
        assertFalse(HellClient.on(), "Hell sky");
        assertFalse(StatusHud.darkStormy(), "Dark Stormy Night");
        assertFalse(NightmareSky.eclipseSaid(), "eclipse sky and mobs");
    }
}
