package io.github.neworangecatfish.oat.memory;

import java.util.Iterator;
import java.util.Map;

import com.google.common.collect.ImmutableMap;
import it.unimi.dsi.fastutil.Hash;
import it.unimi.dsi.fastutil.objects.ObjectOpenCustomHashSet;

/**
 * Keeps one copy of each property-value list. All stairs, all fences and so on have the same lists. Two lists count as
 * the same only when they hold the very same property and value objects in the same order, so whoever reads one cannot
 * tell which it got.
 */
public final class SharedMaps {
    private static final Hash.Strategy<Map<?, ?>> SAME_OBJECTS = new Hash.Strategy<>() {
        @Override
        public int hashCode(Map<?, ?> map) {
            int h = 1;
            for (Map.Entry<?, ?> e : map.entrySet()) {
                h = (h * 31 + System.identityHashCode(e.getKey())) * 31 + System.identityHashCode(e.getValue());
            }
            return h;
        }

        @Override
        public boolean equals(Map<?, ?> a, Map<?, ?> b) {
            if (a == b || a == null || b == null) {
                return a == b;
            }
            if (a.size() != b.size()) {
                return false;
            }
            Iterator<? extends Map.Entry<?, ?>> other = b.entrySet().iterator();
            for (Map.Entry<?, ?> e : a.entrySet()) {
                Map.Entry<?, ?> o = other.next();
                if (e.getKey() != o.getKey() || e.getValue() != o.getValue()) {
                    return false;
                }
            }
            return true;
        }
    };

    private static final ObjectOpenCustomHashSet<Map<?, ?>> SEEN = new ObjectOpenCustomHashSet<>(SAME_OBJECTS);

    private SharedMaps() {}

    @SuppressWarnings("unchecked")
    public static synchronized <K, V> ImmutableMap<K, V> share(ImmutableMap<K, V> map) {
        return (ImmutableMap<K, V>) SEEN.addOrGet(map);
    }
}
