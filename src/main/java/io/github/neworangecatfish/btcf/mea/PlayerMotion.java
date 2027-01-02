package io.github.neworangecatfish.btcf.mea;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * How far a player really moved in their last tick (M.E.A. EntityPlayerMixin). A server only gets a player's position from the
 * client, and by the time a mob aims, "now minus last tick" reads zero, so the move is noted once per player tick.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class PlayerMotion {
    private record Track(Vec3 at, Vec3 moved) {}

    private static final Map<ServerPlayer, Track> TRACKS = new WeakHashMap<>();
    /** More than this in one tick is a teleport, not a run. */
    private static final double TELEPORT = 5.0;

    private PlayerMotion() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p) {
            note(p);
        }
    }

    public static void note(ServerPlayer p) {
        Track last = TRACKS.get(p);
        Vec3 now = p.position();
        Vec3 moved = last == null ? Vec3.ZERO : now.subtract(last.at());
        TRACKS.put(p, new Track(now, moved.lengthSqr() > TELEPORT * TELEPORT ? Vec3.ZERO : moved));
    }

    /** The target's movement per tick, as an aiming mob should read it. */
    public static Vec3 of(LivingEntity target) {
        if (target instanceof ServerPlayer p) {
            Track t = TRACKS.get(p);
            return t == null ? Vec3.ZERO : t.moved();
        }
        return new Vec3(target.getX() - target.xo, target.getY() - target.yo, target.getZ() - target.zo);
    }
}
