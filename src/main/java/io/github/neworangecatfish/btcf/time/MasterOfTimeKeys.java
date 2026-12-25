package io.github.neworangecatfish.btcf.time;

import io.github.neworangecatfish.btcf.core.time.TickRateRules;
import io.github.neworangecatfish.btcf.net.BtcfNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Server side of the Master of Time keys: checks the player may change the world speed, then does what the key asked. */
public final class MasterOfTimeKeys {
    private MasterOfTimeKeys() {}

    public static void handle(ServerPlayer player, BtcfNetwork.TimeKey key) {
        if (!MasterOfTime.mayControl(player)) {
            player.sendSystemMessage(Component.translatable("btcf.tick.denied"));
            return;
        }
        var server = player.getServer();
        switch (key.action()) {
            case BtcfNetwork.TimeKey.RESET -> {
                MasterOfTime.reset(server);
                player.sendSystemMessage(Component.translatable("btcf.tick.reset"));
            }
            case BtcfNetwork.TimeKey.RATE -> {
                float applied = TickRateRules.clamp(key.value());
                MasterOfTime.setRate(server, applied);
                player.sendSystemMessage(Component.translatable("btcf.tick.rate.success", TickRateRules.describe(applied)));
            }
            case BtcfNetwork.TimeKey.FREEZE -> {
                MasterOfTime.freeze(server);
                player.sendSystemMessage(Component.translatable("btcf.tick.freeze"));
            }
            case BtcfNetwork.TimeKey.UNFREEZE -> {
                MasterOfTime.unfreeze(server);
                player.sendSystemMessage(Component.translatable("btcf.tick.unfreeze"));
            }
            case BtcfNetwork.TimeKey.STEP -> {
                if (MasterOfTime.frozen()) {
                    MasterOfTime.step(server, 1);
                    player.sendSystemMessage(Component.translatable("btcf.tick.step", 1));
                }
            }
            default -> { }
        }
    }
}
