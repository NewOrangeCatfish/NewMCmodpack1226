package io.github.neworangecatfish.oat.memory;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Which pieces of a multipart model a variant uses. A shared model is asked from several chunk building threads about many
 * variants, which vanilla's plain map does not stand. Block variants compare by identity, as in vanilla. A missing variant
 * (null) is answered and not remembered.
 */
public final class SelectorMap<K, V> extends ConcurrentHashMap<K, V> {
    @Override
    public V get(Object key) {
        return key == null ? null : super.get(key);
    }

    @Override
    public V put(K key, V value) {
        return key == null ? null : super.put(key, value);
    }
}
