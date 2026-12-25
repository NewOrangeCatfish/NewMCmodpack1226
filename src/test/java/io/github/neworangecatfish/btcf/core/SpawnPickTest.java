package io.github.neworangecatfish.btcf.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.github.neworangecatfish.btcf.core.spawn.SpawnPick;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Columns are strings: "ocean", "river", "land"; a place is the column that was made. */
class SpawnPickTest {
    private final List<String> made = new ArrayList<>();

    private String pick(int lastResort, String... columns) {
        Iterator<String> it = List.of(columns).iterator();
        return SpawnPick.pick(columns.length, it::next, c -> !c.startsWith("land"), c -> !c.startsWith("ocean"), c -> {
            made.add(c);
            return c.endsWith("flooded") ? null : c;
        }, place -> !place.startsWith("land"), lastResort);
    }

    @Test
    void unwantedBiomesAreNotMadeWhenThereIsLand() {
        assertEquals("land1", pick(3, "ocean1", "river1", "ocean2", "land1", "land2"));
        assertEquals(List.of("land1"), made);
    }

    @Test
    void aColumnThatCannotBeStoodOnIsPassedOver() {
        assertEquals("land2", pick(3, "land flooded", "land2"));
    }

    @Test
    void withNoLandARiverIsTakenAndTheSeaIsNeverMade() {
        assertEquals("river1", pick(3, "ocean1", "river1", "river2", "ocean2"));
        assertEquals(List.of("river1"), made);
    }

    @Test
    void theLastResortIsLimited() {
        assertNull(pick(2, "river flooded", "river flooded", "river3"));
        assertEquals(2, made.size());
    }

    @Test
    void openSeaEverywhereMakesNothing() {
        assertNull(pick(3, "ocean1", "ocean2", "ocean3"));
        assertEquals(0, made.size());
    }
}
