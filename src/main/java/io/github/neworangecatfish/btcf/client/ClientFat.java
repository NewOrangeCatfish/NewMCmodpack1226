package io.github.neworangecatfish.btcf.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Client copy of the fat level (0 to 4) of every player in range, by entity id. The server sends it to the player and to everyone tracking them. */
public final class ClientFat {
    private ClientFat() {}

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

    /** This player's own fat in hunger bar steps (see {@code FatBar}). Kept here because the vanilla packets do not follow it. */
    private static volatile int ownSteps;

    public static void setOwnSteps(int steps) {
        ownSteps = steps;
    }

    public static int ownSteps() {
        return ownSteps;
    }

    public static void clear() {
        ownSteps = 0;
        LEVELS.clear();
    }
}
