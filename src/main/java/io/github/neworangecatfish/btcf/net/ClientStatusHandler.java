package io.github.neworangecatfish.btcf.net;

import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import net.minecraft.client.Minecraft;

/** Client only. Kept in its own class so the server never loads Minecraft client classes. */
final class ClientStatusHandler {
    static void apply(BtcfNetwork.StatusSync msg) {
        io.github.neworangecatfish.btcf.client.ClientFat.setOwnSteps(msg.fatSteps());
        io.github.neworangecatfish.btcf.client.ClientFat.setOwnFood(msg.food());
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        BtcfPlayerData d = BtcfPlayerData.get(player);
        if (d != null) {
            d.levels[0] = msg.gloom();
            d.levels[1] = msg.hunger();
            d.levels[2] = msg.health();
            d.levels[3] = msg.fat();
        }
    }

    static void applyHud(BtcfNetwork.HudSync msg) {
        io.github.neworangecatfish.btcf.client.StatusHud.setNightmare(msg.nightmare(), msg.stage(), msg.bloodMoon());
        io.github.neworangecatfish.btcf.client.StatusHud.setHardmodeDays(msg.hardmodeDays());
        io.github.neworangecatfish.btcf.client.StatusHud.setPlayTicks(msg.playTicks());
        io.github.neworangecatfish.btcf.client.StatusHud.setModes(msg.modes());
        io.github.neworangecatfish.btcf.config.BtcfConfig.rememberCancerMenu(
                (msg.modes() & io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.CANCER_MODE) != 0);
        io.github.neworangecatfish.btcf.nightmare.client.HellClient.setOn(msg.nightmare() && msg.hell());
        io.github.neworangecatfish.btcf.nightmare.client.NightmareSky.setEclipse(msg.nightmare() && msg.eclipse());
    }

    static void applyCue(BtcfNetwork.ClientCue msg) {
        switch (msg.kind()) {
            case BtcfNetwork.ClientCue.FEAR_FLOOR -> io.github.neworangecatfish.btcf.client.ClientFear.floor(msg.a());
            case BtcfNetwork.ClientCue.FEAR_ADD -> io.github.neworangecatfish.btcf.client.ClientFear.add(msg.a(), msg.b());
            case BtcfNetwork.ClientCue.BLINK -> io.github.neworangecatfish.btcf.client.ClientFear.blink();
            case BtcfNetwork.ClientCue.EFFORT -> io.github.neworangecatfish.btcf.client.HungerBarHud.effort();
            default -> {
            }
        }
    }

    static void applyTime(BtcfNetwork.TimeSync msg) {
        io.github.neworangecatfish.btcf.time.client.MasterOfTimeClient.apply(msg.rate(), msg.frozen());
    }

    static void applyCancer(BtcfNetwork.CancerSync msg) {
        io.github.neworangecatfish.btcf.nightmare.client.CancerClient.setOn(msg.on());
    }

    /** The fat level of a player in range (drawn by HumanoidModelFatMixin). */
    static void applyFat(BtcfNetwork.FatSync msg) {
        io.github.neworangecatfish.btcf.client.ClientFat.set(msg.entityId(), msg.level());
    }

    /** The respawn button label kind the server sent when this player died. */
    static void applyRespawn(BtcfNetwork.RespawnSync msg) {
        io.github.neworangecatfish.btcf.client.DeathScreenLabels.setKind(
                io.github.neworangecatfish.btcf.core.spawn.RespawnKind.fromOrdinal(msg.kind()));
    }

    private ClientStatusHandler() {}
}
