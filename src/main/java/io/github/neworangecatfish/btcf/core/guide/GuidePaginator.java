package io.github.neworangecatfish.btcf.core.guide;

import java.util.ArrayList;
import java.util.List;

/**
 * Cuts lines (already wrapped to the page width) into pages of at most {@code perPage} lines. A sub heading line (starting
 * with "# ") is never the last line of a page (it moves to the next page) and a blank line is never the first line of a page.
 * Pure Java.
 */
public final class GuidePaginator {
    private GuidePaginator() {}

    public static boolean isHeading(String line) {
        return line.startsWith("#");
    }

    public static List<List<String>> paginate(List<String> lines, int perPage) {
        if (perPage < 3) {
            throw new IllegalArgumentException("a page needs at least 3 lines");
        }
        List<List<String>> pages = new ArrayList<>();
        List<String> cur = new ArrayList<>();
        for (String line : lines) {
            if (cur.isEmpty() && line.isEmpty()) {
                continue;
            }
            if (cur.size() >= perPage) {
                List<String> carry = new ArrayList<>();
                while (cur.size() > 1 && (isHeading(cur.get(cur.size() - 1)) || cur.get(cur.size() - 1).isEmpty())) {
                    String l = cur.remove(cur.size() - 1);
                    if (!l.isEmpty()) {
                        carry.add(0, l);
                    }
                }
                pages.add(cur);
                cur = carry;
                if (cur.isEmpty() && line.isEmpty()) {
                    continue;
                }
            }
            cur.add(line);
        }
        if (!cur.isEmpty()) {
            pages.add(cur);
        }
        return pages;
    }
}
