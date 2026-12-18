package io.github.neworangecatfish.btcf.recipe;

import static org.junit.jupiter.api.Assertions.*;

import io.github.neworangecatfish.btcf.recipe.logic.BulkMatching;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class BulkMatchingTest {
    record R(int count, Predicate<String> p) implements BulkMatching.Req<String> {
        @Override
        public boolean accepts(String kind) {
            return p.test(kind);
        }
    }

    static R item(String id, int n) {
        return new R(n, id::equals);
    }

    static R tag(int n, String... members) {
        return new R(n, k -> List.of(members).contains(k));
    }

    static Map<String, Integer> have(Object... kv) {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], (Integer) kv[i + 1]);
        }
        return m;
    }

    @Test
    void matchesWhenAllInputsPresentAndIgnoresExtras() {
        var picks = BulkMatching.assign(List.of(item("brimstone", 1), item("nitre", 1), item("coal_dust", 1)),
                have("nitre", 3, "brimstone", 1, "coal_dust", 5, "stick", 64));
        assertNotNull(picks);
        assertEquals(3, picks.size());
    }

    @Test
    void failsWhenOneInputMissing() {
        assertNull(BulkMatching.assign(List.of(item("a", 1), item("b", 1)), have("a", 9)));
    }

    @Test
    void failsWhenCountTooSmall() {
        assertNull(BulkMatching.assign(List.of(item("a", 4)), have("a", 3)));
    }

    @Test
    void tagInputNeedsCountOfOneMemberNotAMix() {
        // two different seeds do not add up to 2 (BTW rule: any ONE member item)
        assertNull(BulkMatching.assign(List.of(tag(2, "wheat_seeds", "melon_seeds")), have("wheat_seeds", 1, "melon_seeds", 1)));
        assertNotNull(BulkMatching.assign(List.of(tag(2, "wheat_seeds", "melon_seeds")), have("wheat_seeds", 1, "melon_seeds", 2)));
    }

    @Test
    void sameItemCannotSatisfyTwoRequirementsTwice() {
        assertNull(BulkMatching.assign(List.of(item("a", 1), tag(1, "a")), have("a", 1)));
        assertNotNull(BulkMatching.assign(List.of(item("a", 1), tag(1, "a")), have("a", 2)));
    }

    @Test
    void backtracksWhenFirstChoiceBlocksSecondRequirement() {
        // tag requirement could take "a" but the plain requirement needs "a" too: it must take "b"
        var picks = BulkMatching.assign(List.of(tag(1, "a", "b"), item("a", 1)), have("a", 1, "b", 1));
        assertNotNull(picks);
        assertEquals("b", picks.get(0).kind());
        assertEquals("a", picks.get(1).kind());
    }
}
