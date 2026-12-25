package io.github.neworangecatfish.btcf.death;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Something set off by a hit (an enderman's TNT, a blasting arrow) can kill the player while the hit is still being worked out.
 * The hit then finds no health left and kills the player again, so the death is announced and counted twice. A player dies once:
 * the second death in the same tick is cancelled.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class OneDeathPerLife {
    private static final Map<ServerPlayer, Long> DIED = new WeakHashMap<>();

    private OneDeathPerLife() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAnotherDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Long at = DIED.get(p);
            if (at != null && at == p.level().getGameTime()) {
                e.setCanceled(true);
            }
        }
    }

    /** Lowest, so a death that something else prevents is not remembered. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            DIED.put(p, p.level().getGameTime());
        }
    }
}
