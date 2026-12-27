package io.github.neworangecatfish.oat.memory;

import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Function;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;

/**
 * All variants of one block in one array. A variant's place is its property values read as the digits of a number, so
 * "the same variant with one property changed" is one addition. No Minecraft classes, for plain unit tests.
 */
public final class StateLayout {
    private final Object[] keys;
    private final Object2IntMap<?>[] valueIndex;
    private final Object[][] values;
    private final int[] stride;
    private final Object[] states;

    /** Value numbers per property instance; every block with the same property uses the same map. */
    private static final Map<Object, Object2IntMap<Object>> INDEXES = new IdentityHashMap<>();

    private StateLayout(Object[] keys, Object2IntMap<?>[] valueIndex, Object[][] values, int[] stride, Object[] states) {
        this.keys = keys;
        this.valueIndex = valueIndex;
        this.values = values;
        this.stride = stride;
        this.states = states;
    }

    /**
     * @param all        property values to variant, for every variant of the block
     * @param keys       the properties of the block
     * @param valuesOf   the values a property can take
     * @return the layout, or null when the variants are not exactly all combinations (then vanilla's tables are used)
     */
    public static <K, S> StateLayout of(Map<? extends Map<K, ?>, S> all, Collection<? extends K> keys,
            Function<? super K, ? extends Collection<?>> valuesOf) {
        int n = keys.size();
        Object[] keyArray = keys.toArray();
        Object2IntMap<?>[] index = new Object2IntMap<?>[n];
        Object[][] values = new Object[n][];
        int[] stride = new int[n];
        long size = 1;
        for (int i = n - 1; i >= 0; i--) {
            @SuppressWarnings("unchecked")
            K key = (K) keyArray[i];
            values[i] = valuesOf.apply(key).toArray();
            index[i] = indexOfValues(key, values[i]);
            stride[i] = (int) size;
            size *= values[i].length;
            if (size > all.size()) {
                return null;
            }
        }
        if (size != all.size()) {
            return null;
        }
        StateLayout layout = new StateLayout(keyArray, index, values, stride, new Object[(int) size]);
        for (Map.Entry<? extends Map<K, ?>, S> e : all.entrySet()) {
            int at = layout.indexOf(e.getKey());
            if (at < 0 || e.getValue() == null || layout.states[at] != null) {
                return null;
            }
            layout.states[at] = e.getValue();
        }
        return layout;
    }

    private static synchronized Object2IntMap<Object> indexOfValues(Object key, Object[] values) {
        return INDEXES.computeIfAbsent(key, k -> {
            Object2IntOpenHashMap<Object> map = new Object2IntOpenHashMap<>(values.length);
            map.defaultReturnValue(-1);
            for (int i = 0; i < values.length; i++) {
                map.put(values[i], i);
            }
            map.trim();
            return map;
        });
    }

    /** The place of a variant with these property values, or -1. */
    public int indexOf(Map<?, ?> state) {
        if (state.size() != keys.length) {
            return -1;
        }
        int at = 0;
        for (int i = 0; i < keys.length; i++) {
            int v = valueIndex[i].getInt(state.get(keys[i]));
            if (v < 0) {
                return -1;
            }
            at += v * stride[i];
        }
        return at;
    }

    private int slot(Object key) {
        for (int i = 0; i < keys.length; i++) {
            if (keys[i] == key) {
                return i;
            }
        }
        // an equal property that is another object, as vanilla's table would also accept
        for (int i = 0; i < keys.length; i++) {
            if (keys[i].equals(key)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * What vanilla's per-variant table answers: the variant that differs from the one at {@code at} only in {@code key},
     * or null for an unknown property or value and for the value the variant already has.
     */
    public Object neighbour(int at, Object key, Object value) {
        int i = slot(key);
        if (i < 0 || value == null) {
            return null;
        }
        int v = valueIndex[i].getInt(value);
        if (v < 0) {
            return null;
        }
        int now = at / stride[i] % values[i].length;
        return v == now ? null : states[at + (v - now) * stride[i]];
    }

    int properties() {
        return keys.length;
    }

    Object key(int i) {
        return keys[i];
    }

    Object[] values(int i) {
        return values[i];
    }
}
