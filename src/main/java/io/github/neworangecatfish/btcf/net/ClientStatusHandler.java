package io.github.neworangecatfish.btcf.net;

import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import net.minecraft.client.Minecraft;

/** Client only. Kept in its own class so the server never loads Minecraft client classes. */
final class ClientStatusHandler {
    static void apply(BtcfNetwork.StatusSync msg) {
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

    private ClientStatusHandler() {}
}
