package io.github.neworangecatfish.btcf.player;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Vanilla tells everyone watching an entity who rides it, but not the entity itself when that is a player. A squid on a player's head (or
 * anything another mod seats there) then stays where it was on that player's own screen. This tells the player too.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class PassengerSync {
    private PassengerSync() {}

    /**
     * What each player was last told. Keyed by account, not by the player object: a respawned body takes over the old one's entity id,
     * and entities with the same id are equal, so an object key mixed the two bodies up and could later forget the new one.
     */
    private static final Map<UUID, int[]> SENT = new HashMap<>();
    private static final int[] NONE = new int[0];

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer player && player.connection != null && changed(player)) {
            player.connection.send(new ClientboundSetPassengersPacket(player));
        }
    }

    /** A new body (respawn, or back from the End) starts with no riders, on the server and on the client. */
    @SubscribeEvent
    public static void newBody(PlayerEvent.Clone e) {
        SENT.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void left(PlayerEvent.PlayerLoggedOutEvent e) {
        SENT.remove(e.getEntity().getUUID());
    }

    /** True once after the player's passengers changed (test seam). */
    public static boolean changed(ServerPlayer player) {
        int[] now = player.getPassengers().isEmpty() ? NONE : player.getPassengers().stream().mapToInt(Entity::getId).toArray();
        int[] before = SENT.getOrDefault(player.getUUID(), NONE);
        if (Arrays.equals(now, before)) {
            return false;
        }
        SENT.put(player.getUUID(), now);
        return true;
    }
}
