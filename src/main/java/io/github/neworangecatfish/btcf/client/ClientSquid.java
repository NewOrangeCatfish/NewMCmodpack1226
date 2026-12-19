package io.github.neworangecatfish.btcf.client;

import io.github.neworangecatfish.btcf.mob.MobNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Client copy of the tentacle attacks the server announced (squid entity id to the tick and tip it started from). */
public final class ClientSquid {
    private ClientSquid() {}

    public record Attack(long startTime, int startTick, Vec3 tip) {}

    private static final Map<Integer, Attack> ATTACKS = new ConcurrentHashMap<>();

    public static void set(MobNetwork.Tentacle msg) {
        var level = Minecraft.getInstance().level;
        long now = level == null ? 0L : level.getGameTime();
        ATTACKS.put(msg.entityId(), new Attack(now, msg.tick(), new Vec3(msg.x(), msg.y(), msg.z())));
    }

    public static Attack get(int entityId) {
        return ATTACKS.get(entityId);
    }

    public static void end(int entityId) {
        ATTACKS.remove(entityId);
    }

    public static void clear() {
        ATTACKS.clear();
    }
}
