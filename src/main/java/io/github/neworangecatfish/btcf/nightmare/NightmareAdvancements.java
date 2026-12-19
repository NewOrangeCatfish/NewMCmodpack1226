package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Fires the Nightmare Mode advancement events (see docs/nightmare-advancements.md) when a flag flips: Hardmode on entering
 * the Nether, a survived night, Blood Moon, post-Wither Blood Moon, eclipse and Hell. The events are idempotent; the advancements
 * check their own prerequisites.
 */
public final class NightmareAdvancements {
    private NightmareAdvancements() {}

    public static void fire(MinecraftServer server, java.util.List<String> events) {
        for (String ev : events) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (!p.isAlive()) {
                    continue;
                }
                BtcfAdvancementApi.fire(p, ev);
                if (ev.equals("nm_survive_hell")) {
                    ItemStack gem = new ItemStack(NightmareItems.HELL_GEM.get());
                    if (!p.getInventory().add(gem)) {
                        p.drop(gem, false);
                    }
                }
            }
        }
    }
}
