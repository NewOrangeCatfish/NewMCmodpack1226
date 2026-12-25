package io.github.neworangecatfish.btcf.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client side of the cow kick (owner playtest 2: "there should be an animation, the back leg springs out"). The server sends the
 * entity id when an animal kicks; the hind legs of that cow swing back and return over {@link #TICKS} ticks (QuadrupedModelKickMixin
 * reads {@link #swing}). Never seen in a real client: needs a playtest.
 */
public final class ClientKick {
    private ClientKick() {}

    /** Length of the kick in ticks. */
    public static final int TICKS = 10;
    /** How far the hind legs swing back at the peak, in radians. */
    public static final float PEAK = 1.2F;

    private static final Map<Integer, Integer> START = new ConcurrentHashMap<>();

    public static void start(int entityId) {
        Entity e = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(entityId);
        if (e != null) {
            START.put(entityId, e.tickCount);
        }
    }

    /** Pure: the hind leg angle for a kick that is {@code age} ticks old (0 before and after the kick; a sine arc, peak at the middle). */
    public static float swingAt(float age) {
        if (age < 0 || age >= TICKS) {
            return 0.0F;
        }
        return (float) Math.sin(age / TICKS * Math.PI) * PEAK;
    }

    /** Hind leg angle for this entity now, partial tick included. */
    public static float swing(Entity e, float partial) {
        Integer start = START.get(e.getId());
        if (start == null) {
            return 0.0F;
        }
        float age = e.tickCount + partial - start;
        if (age >= TICKS) {
            START.remove(e.getId());
            return 0.0F;
        }
        return swingAt(age);
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class KickCleanup {
        @SubscribeEvent
        public static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
            START.clear();
        }
    }
}
