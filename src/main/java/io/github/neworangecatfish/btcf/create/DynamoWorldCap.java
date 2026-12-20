package io.github.neworangecatfish.btcf.create;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Anti water wheel spam, per WORLD: every running kinetic dynamo of the server, in every dimension and on every Create
 * network, registers here, and all of them share one falling curve ({@link CreateNumbers#dynamoNetworkShare}). Splitting
 * a wheel farm into many separate networks therefore gains nothing. A dynamo counts only while it turns (speed not 0), so
 * idle ones do not dilute the running ones. No Minecraft or Create types, so JUnit can pin it.
 */
public final class DynamoWorldCap {
    private DynamoWorldCap() {}

    private static final Set<Object> RUNNING = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    /** Marks a dynamo as running (or not) and returns how many dynamos run in the world now. */
    public static int update(Object dynamo, boolean running) {
        if (running) {
            RUNNING.add(dynamo);
        } else {
            RUNNING.remove(dynamo);
        }
        return count();
    }

    public static void remove(Object dynamo) {
        RUNNING.remove(dynamo);
    }

    public static int count() {
        return RUNNING.size();
    }

    /** Share of its own output each running dynamo keeps in this world. */
    public static double share() {
        return CreateNumbers.dynamoNetworkShare(count());
    }

    public static void clear() {
        RUNNING.clear();
    }
}
