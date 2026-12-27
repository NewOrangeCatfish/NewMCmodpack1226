package io.github.neworangecatfish.oat;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import io.github.neworangecatfish.oat.create.TickRangeCache;
import io.github.neworangecatfish.oat.create.TickingBehaviours;
import org.junit.jupiter.api.Test;

class CreateTickingTest {
    public static class Base {
        public void tick() {}

        public void lazyTick() {}
    }

    public static class Idle extends Base {}

    public static class Ticks extends Base {
        @Override
        public void tick() {}
    }

    public static class Lazy extends Base {
        @Override
        public void lazyTick() {}
    }

    public static class Inherits extends Lazy {}

    @Test
    void onlyBehavioursThatOverrideATickHaveWork() {
        String base = Base.class.getName();
        assertFalse(TickingBehaviours.hasWork(Base.class, base));
        assertFalse(TickingBehaviours.hasWork(Idle.class, base));
        assertTrue(TickingBehaviours.hasWork(Ticks.class, base));
        assertTrue(TickingBehaviours.hasWork(Lazy.class, base));
        assertTrue(TickingBehaviours.hasWork(Inherits.class, base));
    }

    @Test
    void aClassThatIsNotCreatesKeepsItsTick() {
        // The base class named is Create's: anything else counts as work, so nothing unknown is ever skipped.
        Object ticks = new Ticks();
        Object idle = new Idle();
        assertArrayEquals(new Object[] {ticks, idle}, TickingBehaviours.of(List.of(ticks, idle)));
    }

    @Test
    void theTickRangeIsAskedOncePerChunkUntilSomethingChanges() {
        TickRangeCache cache = new TickRangeCache();
        AtomicInteger asked = new AtomicInteger();
        TickRangeCache.forget();
        assertTrue(cache.test(5L, c -> asked.incrementAndGet() > 0));
        assertTrue(cache.test(5L, c -> asked.incrementAndGet() > 0));
        assertEquals(1, asked.get());
        // Two chunks that share a slot push each other out, they never answer for each other.
        assertFalse(cache.test(5L + 16, c -> false));
        assertTrue(cache.test(5L, c -> true));
        TickRangeCache.forget();
        assertFalse(cache.test(5L, c -> false));
    }
}
