package io.github.neworangecatfish.btcf.recipe;

import static org.junit.jupiter.api.Assertions.*;

import io.github.neworangecatfish.btcf.recipe.logic.GridMatching;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class GridMatchingTest {
    static Predicate<String> is(String s) {
        return s::equals;
    }

    /** grid text: 4 rows of 4 chars, '.' = empty, letters are item ids */
    static List<String> grid(String... rows) {
        List<String> cells = new ArrayList<>();
        for (String r : rows) {
            for (char c : r.toCharArray()) {
                cells.add(c == '.' ? null : String.valueOf(c));
            }
        }
        return cells;
    }

    @Test
    void fullFourByFourRingMatches() {
        var pattern = List.of("####", "#  #", "#  #", "####");
        assertTrue(GridMatching.shaped(pattern, Map.of('#', is("s")), grid("ssss", "s..s", "s..s", "ssss"), 4, 4));
    }

    @Test
    void patternMatchesAtAnyOffset() {
        var pattern = List.of("XX", "X#");
        var key = Map.<Character, Predicate<String>>of('X', is("i"), '#', is("s"));
        assertTrue(GridMatching.shaped(pattern, key, grid("....", ".ii.", ".is.", "...."), 4, 4));
        assertTrue(GridMatching.shaped(pattern, key, grid("ii..", "is..", "....", "...."), 4, 4));
        assertTrue(GridMatching.shaped(pattern, key, grid("....", "....", "..ii", "..is"), 4, 4));
    }

    @Test
    void mirroredPatternMatches() {
        var pattern = List.of("XX", "X#");
        var key = Map.<Character, Predicate<String>>of('X', is("i"), '#', is("s"));
        assertTrue(GridMatching.shaped(pattern, key, grid("ii..", "si..", "....", "...."), 4, 4));
    }

    @Test
    void extraItemOutsidePatternFails() {
        var pattern = List.of("X");
        assertFalse(GridMatching.shaped(pattern, Map.of('X', is("i")), grid("i...", "...i", "....", "...."), 4, 4));
    }

    @Test
    void wrongItemFails() {
        assertFalse(GridMatching.shaped(List.of("X"), Map.of('X', is("i")), grid("g...", "....", "....", "...."), 4, 4));
    }

    @Test
    void shapelessIgnoresPositionButNotCount() {
        List<Predicate<String>> ings = List.of(is("a"), is("b"));
        assertTrue(GridMatching.shapeless(ings, grid("...b", "....", ".a..", "....")));
        assertFalse(GridMatching.shapeless(ings, grid("a...", "a...", "b...", "....")));
        assertFalse(GridMatching.shapeless(ings, grid("a...", "....", "....", "....")));
    }
}
