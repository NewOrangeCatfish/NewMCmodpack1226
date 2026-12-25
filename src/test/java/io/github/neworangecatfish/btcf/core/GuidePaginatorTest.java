package io.github.neworangecatfish.btcf.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.neworangecatfish.btcf.core.guide.GuidePaginator;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class GuidePaginatorTest {
    private static List<String> numbered(int n) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < n; i++) out.add("line " + i);
        return out;
    }

    @Test
    void fullPagesAreCutAtThePageSize() {
        var pages = GuidePaginator.paginate(numbered(10), 4);
        assertEquals(3, pages.size());
        assertEquals(4, pages.get(0).size());
        assertEquals(4, pages.get(1).size());
        assertEquals(2, pages.get(2).size());
    }

    @Test
    void aHeadingIsNeverTheLastLineOfAPage() {
        List<String> lines = new ArrayList<>(List.of("a", "b", "c", "# Head", "d", "e"));
        var pages = GuidePaginator.paginate(lines, 4);
        assertEquals(List.of("a", "b", "c"), pages.get(0));
        assertEquals("# Head", pages.get(1).get(0));
        assertEquals(List.of("# Head", "d", "e"), pages.get(1));
    }

    @Test
    void aBlankLineNeverStartsAPage() {
        List<String> lines = new ArrayList<>(List.of("a", "b", "c", "", "d"));
        var pages = GuidePaginator.paginate(lines, 3);
        for (var p : pages) assertFalse(p.get(0).isEmpty(), "page starts with a blank line: " + p);
        assertEquals(List.of("d"), pages.get(1));
    }

    @Test
    void chapterTitleCountsAsAHeading() {
        assertTrue(GuidePaginator.isHeading("## Title"));
        assertTrue(GuidePaginator.isHeading("# Sub"));
        assertFalse(GuidePaginator.isHeading("plain"));
    }

    @Test
    void noLineIsLostAndNoPageIsTooLong() {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < 60; i++) {
            lines.add(i % 9 == 0 ? "# Heading " + i : i % 7 == 0 ? "" : "text " + i);
        }
        var pages = GuidePaginator.paginate(lines, 14);
        int count = 0;
        for (var p : pages) {
            assertTrue(p.size() <= 14, "page too long: " + p.size());
            count += p.size();
        }
        long blanks = lines.stream().filter(String::isEmpty).count();
        assertTrue(count >= lines.size() - blanks, "lines went missing");
    }

    @Test
    void tinyPagesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> GuidePaginator.paginate(List.of("a"), 2));
    }
}
