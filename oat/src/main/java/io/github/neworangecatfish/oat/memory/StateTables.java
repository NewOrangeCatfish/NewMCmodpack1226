package io.github.neworangecatfish.oat.memory;

import java.util.Map;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Table;
import net.minecraft.world.level.block.state.properties.Property;

/** Builds one {@link StateLayout} per block while vanilla walks over its variants. */
public final class StateTables {
    private record Last(Map<?, ?> all, StateLayout layout) {}

    /** Vanilla calls once per variant with the same map, one block after the other, so one remembered layout is enough. */
    private static final ThreadLocal<Last> LAST = new ThreadLocal<>();

    private StateTables() {}

    /** The stand-in table for the variant with these values, or null to let vanilla build its own. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <S> Table<Property<?>, Comparable<?>, S> tableFor(Map<Map<Property<?>, Comparable<?>>, S> all,
            ImmutableMap<Property<?>, Comparable<?>> own) {
        Last last = LAST.get();
        if (last == null || last.all != all) {
            last = new Last(all, StateLayout.of(all, own.keySet(), Property::getPossibleValues));
            LAST.set(last);
        }
        if (last.layout == null) {
            return null;
        }
        int at = last.layout.indexOf(own);
        return at < 0 ? null : (Table) new NeighbourTable(last.layout, at);
    }
}
