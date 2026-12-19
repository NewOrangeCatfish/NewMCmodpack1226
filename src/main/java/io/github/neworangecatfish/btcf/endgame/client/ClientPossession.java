package io.github.neworangecatfish.btcf.endgame.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.animal.Wolf;

/**
 * Client side of the possessed wolf: the head rolls once around (0.008 of a turn per tick, so 125 ticks) while the eyes glow
 * (BTW WolfEntityModel and WolfRenderer). The server sends one packet when the spin starts.
 */
public final class ClientPossession {
    private ClientPossession() {}

    public static final float TURN_PER_TICK = 0.008F;
    public static final int SPIN_TICKS = 125;
    private static final Map<Integer, Long> STARTS = new ConcurrentHashMap<>();

    public static void startHeadSpin(int entityId) {
        var level = Minecraft.getInstance().level;
        if (level != null) STARTS.put(entityId, level.getGameTime());
    }

    /** Progress of the spin in turns, 0 when not spinning. */
    public static float turns(Wolf wolf, float partial) {
        return turns(STARTS.get(wolf.getId()), wolf.level().getGameTime(), partial);
    }

    /** Pure part for tests: start tick (null = none), current tick, partial tick. */
    public static float turns(Long start, long now, float partial) {
        if (start == null) return 0.0F;
        float t = now - start + partial;
        if (t < 0 || t >= SPIN_TICKS) return 0.0F;
        return t * TURN_PER_TICK;
    }

    public static boolean spinning(Wolf wolf) {
        Long s = STARTS.get(wolf.getId());
        if (s == null) return false;
        long t = wolf.level().getGameTime() - s;
        if (t >= SPIN_TICKS) {
            STARTS.remove(wolf.getId());
            return false;
        }
        return t >= 0;
    }

    public static void clear() {
        STARTS.clear();
    }
}
