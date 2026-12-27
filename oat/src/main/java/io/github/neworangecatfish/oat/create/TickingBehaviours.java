package io.github.neworangecatfish.oat.create;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Which of a Create machine's behaviours have anything to do each tick. A behaviour that overrides neither {@code tick} nor
 * {@code lazyTick} runs Create's base {@code tick}, which only counts down to an empty {@code lazyTick}: skipping it changes
 * nothing. Most behaviours (filters, scroll values, inventory watchers) are of that kind.
 */
public final class TickingBehaviours {
    private static final String BASE = "com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour";

    private static final ClassValue<Boolean> TICKS = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return hasWork(type, BASE);
        }
    };

    private TickingBehaviours() {}

    /** True when this class, or one between it and {@code base}, overrides {@code tick} or {@code lazyTick}. */
    public static boolean hasWork(Class<?> type, String base) {
        try {
            return !type.getMethod("tick").getDeclaringClass().getName().equals(base)
                    || !type.getMethod("lazyTick").getDeclaringClass().getName().equals(base);
        } catch (Exception | LinkageError e) {
            return true; // cannot tell: keep ticking it
        }
    }

    /** The behaviours that need their tick, in the order they were given. */
    public static Object[] of(Collection<?> behaviours) {
        List<Object> ticking = new ArrayList<>(behaviours.size());
        for (Object b : behaviours) {
            if (TICKS.get(b.getClass())) {
                ticking.add(b);
            }
        }
        return ticking.toArray();
    }
}
