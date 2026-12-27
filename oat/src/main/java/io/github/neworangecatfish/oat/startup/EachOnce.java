package io.github.neworangecatfish.oat.startup;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.Consumer;

/** Runs something once for each different object, however often the object appears. */
public final class EachOnce {
    private EachOnce() {}

    /**
     * Calls {@code action} in the order of {@code items}, skipping an object that was already seen. "Seen" means the very same
     * object, not an equal one, so only work that would be repeated on itself is left out.
     */
    public static <T> void run(Iterable<T> items, Consumer<? super T> action) {
        Set<T> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (T item : items) {
            if (seen.add(item)) {
                action.accept(item);
            }
        }
    }
}
