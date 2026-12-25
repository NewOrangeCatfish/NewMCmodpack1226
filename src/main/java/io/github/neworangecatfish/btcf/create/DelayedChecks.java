package io.github.neworangecatfish.btcf.create;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * A small queue of checks that wait a few ticks, each tied to the level ("owner") it belongs to. Nothing is ever kept for a level that
 * is gone: {@link #dropOwner} and {@link #clear} empty it when a level unloads or the server stops. Without that a static queue holds the
 * last placed blocks, their level and player for the rest of the session (a single player session that opens several worlds keeps the
 * old worlds alive). No Minecraft types, so JUnit can pin it.
 */
public final class DelayedChecks<O, T> {
    private record Entry<O, T>(O owner, long due, T item) {}

    private final List<Entry<O, T>> pending = new ArrayList<>();

    public synchronized void add(O owner, long due, T item) {
        pending.add(new Entry<>(owner, due, item));
    }

    /** Removes and returns the items of this owner that are due at {@code now}, oldest first. */
    public synchronized List<T> takeDue(O owner, long now) {
        List<T> out = new ArrayList<>();
        for (Iterator<Entry<O, T>> it = pending.iterator(); it.hasNext(); ) {
            Entry<O, T> e = it.next();
            if (e.owner == owner && e.due <= now) {
                it.remove();
                out.add(e.item);
            }
        }
        return out;
    }

    /** Forgets everything that waits for this owner (its level unloaded). Returns how many were dropped. */
    public synchronized int dropOwner(O owner) {
        int before = pending.size();
        pending.removeIf(e -> e.owner == owner);
        return before - pending.size();
    }

    public synchronized int size() {
        return pending.size();
    }

    public synchronized void clear() {
        pending.clear();
    }
}
