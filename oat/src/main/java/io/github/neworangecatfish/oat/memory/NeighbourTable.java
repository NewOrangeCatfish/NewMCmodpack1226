package io.github.neworangecatfish.oat.memory;

import java.util.Collection;
import java.util.Map;
import java.util.Set;

import com.google.common.collect.ImmutableTable;
import com.google.common.collect.Table;

/**
 * Stands where vanilla keeps a variant's own table of neighbours. {@link #get} is computed from the shared
 * {@link StateLayout}; anything else another mod might ask builds the full table for that one call, so it still gets the
 * right answer.
 */
public final class NeighbourTable implements Table<Object, Object, Object> {
    private final StateLayout layout;
    private final int at;

    public NeighbourTable(StateLayout layout, int at) {
        this.layout = layout;
        this.at = at;
    }

    @Override
    public Object get(Object key, Object value) {
        return layout.neighbour(at, key, value);
    }

    private ImmutableTable<Object, Object, Object> full() {
        ImmutableTable.Builder<Object, Object, Object> b = ImmutableTable.builder();
        for (int i = 0; i < layout.properties(); i++) {
            for (Object value : layout.values(i)) {
                Object other = layout.neighbour(at, layout.key(i), value);
                if (other != null) {
                    b.put(layout.key(i), value, other);
                }
            }
        }
        return b.build();
    }

    @Override public boolean contains(Object r, Object c) { return get(r, c) != null; }
    @Override public boolean containsRow(Object r) { return full().containsRow(r); }
    @Override public boolean containsColumn(Object c) { return full().containsColumn(c); }
    @Override public boolean containsValue(Object v) { return full().containsValue(v); }
    @Override public boolean isEmpty() { return layout.properties() == 0; }
    @Override public int size() { return full().size(); }
    @Override public Map<Object, Object> row(Object r) { return full().row(r); }
    @Override public Map<Object, Object> column(Object c) { return full().column(c); }
    @Override public Set<Cell<Object, Object, Object>> cellSet() { return full().cellSet(); }
    @Override public Set<Object> rowKeySet() { return full().rowKeySet(); }
    @Override public Set<Object> columnKeySet() { return full().columnKeySet(); }
    @Override public Collection<Object> values() { return full().values(); }
    @Override public Map<Object, Map<Object, Object>> rowMap() { return full().rowMap(); }
    @Override public Map<Object, Map<Object, Object>> columnMap() { return full().columnMap(); }
    @Override public void clear() { throw new UnsupportedOperationException("block variant tables are read only"); }
    @Override public Object put(Object r, Object c, Object v) { throw new UnsupportedOperationException("block variant tables are read only"); }
    @Override public void putAll(Table<?, ?, ?> t) { throw new UnsupportedOperationException("block variant tables are read only"); }
    @Override public Object remove(Object r, Object c) { throw new UnsupportedOperationException("block variant tables are read only"); }
    @Override public boolean equals(Object o) { return o == this || o instanceof Table<?, ?, ?> t && cellSet().equals(t.cellSet()); }
    @Override public int hashCode() { return cellSet().hashCode(); }
    @Override public String toString() { return full().toString(); }
}
