package io.github.neworangecatfish.oat.world;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.apache.logging.log4j.LogManager;

/**
 * For measuring runs only, off unless started with {@code -Doat.tally=true}: every 10 seconds, how many monsters are within
 * 64 blocks of the first player and how many are loaded at all. It shows whether a spawn radius keeps the crowding.
 */
@Mod.EventBusSubscriber(modid = "oat")
public final class MonsterTally {
    private static final boolean ON = Boolean.getBoolean("oat.tally");

    private MonsterTally() {}

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (!ON || event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 200 != 0
                || event.getServer().getPlayerList().getPlayers().isEmpty()) {
            return;
        }
        ServerPlayer player = event.getServer().getPlayerList().getPlayers().get(0);
        int near = 0;
        int all = 0;
        for (Entity e : player.serverLevel().getAllEntities()) {
            if (e.getType().getCategory() == MobCategory.MONSTER) {
                all++;
                if (e.distanceToSqr(player) < 64.0 * 64.0) {
                    near++;
                }
            }
        }
        LogManager.getLogger("oat").info("tally tick {} near64 {} monsters {}", event.getServer().getTickCount(), near, all);
    }
}
