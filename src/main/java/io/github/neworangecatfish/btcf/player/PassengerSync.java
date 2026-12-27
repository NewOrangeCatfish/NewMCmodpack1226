package io.github.neworangecatfish.btcf.player;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Vanilla tells everyone watching an entity who rides it, but not the entity itself when that is a player. A squid on a player's head (or
 * anything another mod seats there) then stays where it was on that player's own screen. This tells the player too.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class PassengerSync {
    private PassengerSync() {}

    private static final Map<ServerPlayer, int[]> SENT = new WeakHashMap<>();
    private static final int[] NONE = new int[0];

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer player && player.connection != null && changed(player)) {
            player.connection.send(new ClientboundSetPassengersPacket(player));
        }
    }

    /** True once after the player's passengers changed (test seam). */
    public static boolean changed(ServerPlayer player) {
        int[] now = player.getPassengers().isEmpty() ? NONE : player.getPassengers().stream().mapToInt(Entity::getId).toArray();
        int[] before = SENT.getOrDefault(player, NONE);
        if (Arrays.equals(now, before)) {
            return false;
        }
        SENT.put(player, now);
        return true;
    }
}
