package io.github.neworangecatfish.btcf.recipe.logic;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Pure logic for grid recipes with a size the vanilla classes cannot do (the soulforge is 4x4).
 * A cell is a K, or null when empty. Cells are given row by row.
 */
public final class GridMatching {
    private GridMatching() {
    }

    /** Shaped match: the pattern may sit at any offset and may be mirrored left to right. Space in the pattern means empty. */
    public static <K> boolean shaped(List<String> pattern, Map<Character, Predicate<K>> key, List<K> cells, int gridW, int gridH) {
        int ph = pattern.size();
        int pw = 0;
        for (String row : pattern) {
            pw = Math.max(pw, row.length());
        }
        if (pw == 0 || ph == 0 || pw > gridW || ph > gridH || cells.size() != gridW * gridH) {
            return false;
        }
        for (int oy = 0; oy <= gridH - ph; oy++) {
            for (int ox = 0; ox <= gridW - pw; ox++) {
                if (matchAt(pattern, key, cells, gridW, gridH, pw, ph, ox, oy, false)
                        || matchAt(pattern, key, cells, gridW, gridH, pw, ph, ox, oy, true)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static <K> boolean matchAt(List<String> pattern, Map<Character, Predicate<K>> key, List<K> cells, int gw, int gh,
                                       int pw, int ph, int ox, int oy, boolean mirror) {
        for (int y = 0; y < gh; y++) {
            for (int x = 0; x < gw; x++) {
                K cell = cells.get(y * gw + x);
                int px = x - ox;
                int py = y - oy;
                boolean inside = px >= 0 && py >= 0 && px < pw && py < ph;
                char c = ' ';
                if (inside) {
                    String row = pattern.get(py);
                    int ix = mirror ? pw - 1 - px : px;
                    c = ix < row.length() ? row.charAt(ix) : ' ';
                }
                if (c == ' ') {
                    if (cell != null) {
                        return false;
                    }
                } else {
                    Predicate<K> want = key.get(c);
                    if (want == null || cell == null || !want.test(cell)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /** Shapeless match: every non-empty cell is used by exactly one ingredient and every ingredient finds a cell. */
    public static <K> boolean shapeless(List<Predicate<K>> ingredients, List<K> cells) {
        List<K> filled = new ArrayList<>();
        for (K c : cells) {
            if (c != null) {
                filled.add(c);
            }
        }
        if (filled.size() != ingredients.size()) {
            return false;
        }
        return assign(ingredients, filled, 0, new boolean[filled.size()]);
    }

    private static <K> boolean assign(List<Predicate<K>> ings, List<K> filled, int i, boolean[] used) {
        if (i == ings.size()) {
            return true;
        }
        for (int j = 0; j < filled.size(); j++) {
            if (!used[j] && ings.get(i).test(filled.get(j))) {
                used[j] = true;
                if (assign(ings, filled, i + 1, used)) {
                    return true;
                }
                used[j] = false;
            }
        }
        return false;
    }
}
