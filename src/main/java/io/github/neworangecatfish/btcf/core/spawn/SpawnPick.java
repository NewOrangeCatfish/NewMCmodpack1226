package io.github.neworangecatfish.btcf.core.spawn;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The order in which random spawn columns are tried. Looking at a column means making its chunks, which freezes the
 * server for a moment, so a column whose biome is already known to be unwanted is set aside and only looked at when no
 * good place turned up.
 */
public final class SpawnPick {
    private SpawnPick() {}

    /**
     * The first place in a good biome among {@code attempts} random columns; else a place in an unwanted biome; else null.
     *
     * @param next       draws the next random column
     * @param unwanted   cheap test on a column's biome, without making any chunk
     * @param usable     worth making chunks for as a last resort (false for open sea)
     * @param stand      makes the chunk and returns the place to stand, or null
     * @param poorPlace  exact test on the finished place
     * @param lastResort how many set-aside columns may be looked at when nothing else was found
     */
    public static <C, P> P pick(int attempts, Supplier<C> next, Predicate<C> unwanted, Predicate<C> usable,
            Function<C, P> stand, Predicate<P> poorPlace, int lastResort) {
        List<C> aside = new ArrayList<>();
        P poor = null;
        for (int i = 0; i < attempts; i++) {
            C column = next.get();
            if (unwanted.test(column)) {
                if (usable.test(column)) {
                    aside.add(column);
                }
                continue;
            }
            P place = stand.apply(column);
            if (place == null) {
                continue;
            }
            if (!poorPlace.test(place)) {
                return place;
            }
            if (poor == null) {
                poor = place;
            }
        }
        for (int i = 0; poor == null && i < aside.size() && i < lastResort; i++) {
            poor = stand.apply(aside.get(i));
        }
        return poor;
    }
}
