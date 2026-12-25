package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.mob.ZombieImposter;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Fires the Nightmare Mode advancement events (see docs/nightmare-advancements.md) when a flag flips: Hardmode on entering
 * the Nether, a survived night, Blood Moon, post-Wither Blood Moon, eclipse. Day of Reckoning (Hell) fires from HellEvents when a player holds a Hell Gem. The events are idempotent; the advancements
 * check their own prerequisites.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NightmareAdvancements {
    private NightmareAdvancements() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer p && event.getState().getBlock() instanceof NightmareBlocks.SteelOreBlock) {
            BtcfAdvancementApi.fire(p, "nm_mine_steel");
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ZombieImposter && event.getSource().getEntity() instanceof ServerPlayer p) {
            BtcfAdvancementApi.fire(p, "nm_kill_wandering_trader");
        }
    }

    public static void fire(MinecraftServer server, java.util.List<String> events) {
        for (String ev : events) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (!p.isAlive()) {
                    continue;
                }
                BtcfAdvancementApi.fire(p, ev);
            }
        }
    }
}
