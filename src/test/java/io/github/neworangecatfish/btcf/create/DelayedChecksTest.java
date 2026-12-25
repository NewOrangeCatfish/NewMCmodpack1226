package io.github.neworangecatfish.btcf.create;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class DelayedChecksTest {
    @Test
    void takesOnlyDueItemsOfTheAskedOwner() {
        DelayedChecks<String, Integer> q = new DelayedChecks<>();
        String overworld = new String("overworld");
        String nether = new String("nether");
        q.add(overworld, 10, 1);
        q.add(overworld, 12, 2);
        q.add(nether, 10, 3);
        assertEquals(List.of(), q.takeDue(overworld, 9));
        assertEquals(List.of(1), q.takeDue(overworld, 10));
        assertEquals(List.of(2), q.takeDue(overworld, 99));
        assertEquals(1, q.size(), "the nether item is still waiting for its own level");
        assertEquals(List.of(3), q.takeDue(nether, 10));
        assertEquals(0, q.size());
    }

    @Test
    void anUnloadedLevelLeavesNothingBehind() {
        DelayedChecks<Object, String> q = new DelayedChecks<>();
        Object gone = new Object();
        Object kept = new Object();
        q.add(gone, 5, "a");
        q.add(gone, 6, "b");
        q.add(kept, 5, "c");
        assertEquals(2, q.dropOwner(gone));
        assertEquals(List.of(), q.takeDue(gone, 100));
        assertEquals(1, q.size());
        q.clear();
        assertEquals(0, q.size(), "server stop empties the queue");
    }
}
