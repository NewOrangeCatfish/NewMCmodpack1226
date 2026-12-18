package io.github.neworangecatfish.btcf.recipe.logic;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure logic (no Minecraft classes) for BTW "bulk" recipes: cauldron, crucible, mill stone, loom.
 * Rules (read from the BTW recipe class, see data/recipes/bulk-crafting.json):
 * <ul>
 * <li>all requirements must be met at the same time, extra items in the container do not matter;</li>
 * <li>a requirement with count n is met by n items of ONE kind that it accepts (a tag requirement does not mix members);</li>
 * <li>nothing is counted twice.</li>
 * </ul>
 * K is the item kind key (in the game: item plus tag).
 */
public final class BulkMatching {
    private BulkMatching() {
    }

    /** One requirement of a recipe. */
    public interface Req<K> {
        int count();

        boolean accepts(K kind);
    }

    /** One pick: this kind, this many items. */
    public record Pick<K>(K kind, int count) {
    }

    /**
     * Finds for every requirement one kind that satisfies it, without using an item twice.
     *
     * @return one pick per requirement (same order), or null when the recipe cannot be met
     */
    public static <K> List<Pick<K>> assign(List<? extends Req<K>> reqs, Map<K, Integer> available) {
        Map<K, Integer> left = new LinkedHashMap<>(available);
        List<Pick<K>> out = new ArrayList<>();
        return search(reqs, 0, left, out) ? out : null;
    }

    private static <K> boolean search(List<? extends Req<K>> reqs, int i, Map<K, Integer> left, List<Pick<K>> out) {
        if (i == reqs.size()) {
            return true;
        }
        Req<K> r = reqs.get(i);
        for (Map.Entry<K, Integer> e : new ArrayList<>(left.entrySet())) {
            int have = e.getValue();
            if (have < r.count() || !r.accepts(e.getKey())) {
                continue;
            }
            left.put(e.getKey(), have - r.count());
            out.add(new Pick<>(e.getKey(), r.count()));
            if (search(reqs, i + 1, left, out)) {
                return true;
            }
            out.remove(out.size() - 1);
            left.put(e.getKey(), have);
        }
        return false;
    }
}
