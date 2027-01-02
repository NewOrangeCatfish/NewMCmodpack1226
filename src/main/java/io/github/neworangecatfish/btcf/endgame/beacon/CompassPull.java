package io.github.neworangecatfish.btcf.endgame.beacon;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endgame.net.EndgameNetwork;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW updateMagneticInfluences: every working beacon but the decorative one draws compasses (the iron and soulforged
 * steel ones twice as hard). The server works out each player's beacon every 40 ticks and tells the client when it changes.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class CompassPull {
    private CompassPull() {}

    public static final int UPDATE_TICKS = 40;

    /** What each player's client was last told; no entry means it was told nothing since it joined. */
    private static final Map<UUID, GlobalPos> SENT = new ConcurrentHashMap<>();

    /** The beacon this player's compass points to, or null. */
    public static BlockPos pullOf(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        return BeaconLocations.get(level).compassPull(p.getX(), p.getZ(), level.dimensionType().natural(), level.getSharedSpawnPos());
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        if ((p.level().getGameTime() + p.getId()) % UPDATE_TICKS != 0) return;
        BlockPos pull = pullOf(p);
        GlobalPos now = pull == null ? null : GlobalPos.of(p.level().dimension(), pull);
        GlobalPos before = SENT.get(p.getUUID());
        if (Objects.equals(now, before)) return;
        if (now == null) SENT.remove(p.getUUID()); else SENT.put(p.getUUID(), now);
        EndgameNetwork.compassPull(p, p.level().dimension().location(), pull);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        SENT.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        SENT.remove(e.getEntity().getUUID());
    }
}
