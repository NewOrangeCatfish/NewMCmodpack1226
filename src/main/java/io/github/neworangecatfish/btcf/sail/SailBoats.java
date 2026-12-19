package io.github.neworangecatfish.btcf.sail;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * A boat with a sail (BTW BoatEntity.tick and PlayerEntity.isPlayerHoldingSail, read from the patch): a player
 * riding a boat with a sail (BTW's windMillBlade, here {@code btcf:sail}) in the selected slot pushes the boat along
 * its heading by 0.02 x 0.35 per tick, up to a horizontal speed of 0.35, and fires {@code boat_with_sail}. BTW's
 * rowing slow down (riders without a sail move at 0.35 of the boat speed) is not ported.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SailBoats {
    private SailBoats() {}

    public static final double PUSH = 0.02 * 0.35;
    public static final double MAX_SPEED = 0.35;

    public static boolean holdingSail(Player p) {
        return p.getMainHandItem().is(io.github.neworangecatfish.btcf.power.PowerRegistry.SAIL.get());
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer sp) tick(sp);
    }

    /** One server tick of a rider; public for the tests. */
    public static void tick(ServerPlayer player) {
        if (!(player.getVehicle() instanceof Boat boat) || !holdingSail(player)) return;
        boat.setDeltaMovement(push(boat.getDeltaMovement(), boat.getYRot()));
        boat.hasImpulse = true;
        BtcfAdvancementApi.fire(player, "boat_with_sail", Map.of());
    }

    /** Pure step: add the push along the heading and clamp the horizontal speed. */
    public static Vec3 push(Vec3 v, float yawDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        double x = v.x - Math.sin(yaw) * PUSH;
        double z = v.z + Math.cos(yaw) * PUSH;
        double speed = Math.sqrt(x * x + z * z);
        if (speed > MAX_SPEED) {
            double k = MAX_SPEED / speed;
            x *= k;
            z *= k;
        }
        return new Vec3(x, v.y, z);
    }
}
