package io.github.neworangecatfish.btcf.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Client copy of the animal hunger levels the server sent (entity id to level 0 to 2). */
public final class ClientHunger {
    private ClientHunger() {}

    private static final Map<Integer, Integer> LEVELS = new ConcurrentHashMap<>();

    public static void set(int entityId, int level) {
        if (level <= 0) {
            LEVELS.remove(entityId);
        } else {
            LEVELS.put(entityId, level);
        }
    }

    public static int level(int entityId) {
        return LEVELS.getOrDefault(entityId, 0);
    }

    public static void clear() {
        LEVELS.clear();
    }
}
