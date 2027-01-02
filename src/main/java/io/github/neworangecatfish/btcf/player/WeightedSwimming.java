package io.github.neworangecatfish.btcf.player;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.hunger.ArmorWeight;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW: a wearer whose armor weight is above 10, or a player with a squid on the head, counts as weighted and cannot swim
 * (read: data/player-systems.json `armor_weight`, `PlayerEntity.canSwim`, `isWeightedByHeadCrab`). Here the player cannot rise in water: upward speed is cut and they sink at a
 * steady rate, so they walk along the bottom. How fast BTW sinks is not known (inferred). Runs on both sides because the
 * client moves the player.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WeightedSwimming {
    private WeightedSwimming() {}

    /** The vertical speed a weighted player in water has at most (blocks per tick, negative is down). */
    public static final double SINK_SPEED = -0.06;

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) {
            apply(e.player, e.player.isInWater());
        }
    }

    /** Sink a weighted player. Returns true when it changed the movement. */
    public static boolean apply(Player p, boolean inWater) {
        if (!inWater || p.getAbilities().flying || p.isSpectator() || p.isPassenger()
                || !ArmorWeight.isWeighted(ArmorWeightRules.totalWeight(p))
                && !io.github.neworangecatfish.btcf.mob.squid.SquidEvents.carriesSquid(p)) {
            return false;
        }
        Vec3 m = p.getDeltaMovement();
        if (m.y > SINK_SPEED) {
            p.setDeltaMovement(m.x, SINK_SPEED, m.z);
        }
        p.setSwimming(false);
        return true;
    }
}
