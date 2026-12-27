package io.github.neworangecatfish.oat.memory;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * While the game bakes its block models: one baked model per multipart definition. Vanilla bakes the same definition once
 * for every variant of the block, with the same result each time. Outside that one pass nothing is remembered.
 */
public final class SharedModels {
    private static Thread baking;
    private static final Map<Object, Object> BAKED = new IdentityHashMap<>();

    private SharedModels() {}

    public static synchronized void begin() {
        baking = Thread.currentThread();
        BAKED.clear();
    }

    public static synchronized void end() {
        baking = null;
        BAKED.clear();
    }

    public static synchronized Object get(Object definition) {
        return baking == Thread.currentThread() ? BAKED.get(definition) : null;
    }

    public static synchronized void put(Object definition, Object model) {
        if (baking == Thread.currentThread() && model != null) {
            BAKED.put(definition, model);
        }
    }
}
