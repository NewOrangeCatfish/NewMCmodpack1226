package io.github.neworangecatfish.btcf.recipe.logic;

import java.util.ArrayList;
import java.util.List;

/**
 * Wool colour maths for the knitting and wool crafting recipes. Pure logic, no Minecraft classes.
 *
 * <p>The sixteen colours, their order (dye order: 0 black ... 15 white) and the nearest-colour search are translated
 * from the colour table and {@code WoolItem.getClosestColorIndex} of Better Than Wolves CE 3.1.1 (CC BY 4.0, see
 * CREDITS.md). Averaging uses integer division per channel, like BTW.
 */
public final class WoolColors {
    /** Dye order names. Index i is also the index BTW uses for wool items. */
    public static final String[] NAMES = {"black", "red", "green", "brown", "blue", "purple", "cyan", "light_gray",
            "gray", "pink", "lime", "yellow", "light_blue", "magenta", "orange", "white"};
    /** RGB of each colour, same order as {@link #NAMES}. */
    public static final int[] RGB = {1052688, 11743532, 3887386, 5320730, 2437522, 8073150, 2651799, 8618883, 4408131,
            14188952, 4312372, 14602026, 6719955, 12801229, 15435844, 16777215};

    /** Blended "hard points": {target colour, from colour 1, from colour 2}. */
    private static final int[][] BLENDS = {{8, 0, 15}, {9, 1, 15}, {14, 1, 11}, {9, 2, 10}, {5, 4, 1}, {6, 4, 2},
            {12, 4, 15}, {13, 5, 9}, {7, 8, 15}};
    private static final List<List<Integer>> CANDIDATES = new ArrayList<>(16);

    static {
        for (int i = 0; i < 16; i++) {
            List<Integer> l = new ArrayList<>();
            l.add(RGB[i]);
            CANDIDATES.add(l);
        }
        for (int[] b : BLENDS) {
            int c1 = RGB[b[1]];
            int c2 = RGB[b[2]];
            int r = ((c1 >> 16 & 0xFF) + (c2 >> 16 & 0xFF)) / 2;
            int g = ((c1 >> 8 & 0xFF) + (c2 >> 8 & 0xFF)) / 2;
            int bl = ((c1 & 0xFF) + (c2 & 0xFF)) / 2;
            CANDIDATES.get(b[0]).add(r << 16 | g << 8 | bl);
        }
    }

    private WoolColors() {
    }

    /** Index (0..15) of a colour name, or -1. */
    public static int indexOf(String name) {
        for (int i = 0; i < 16; i++) {
            if (NAMES[i].equals(name)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * The colour index of a wool item path such as {@code red_wool_piece}, {@code light_gray_knit_wool} or the vanilla
     * block item {@code red_wool}, or -1 when the path is none of these. The suffixes are the btcf item names of BTW's
     * wool and knitted wool items, plus the vanilla wool blocks.
     */
    public static int indexOfWoolItemPath(String path) {
        for (String suffix : new String[]{"_wool_piece", "_knit_wool", "_wool"}) {
            if (path.endsWith(suffix)) {
                return indexOf(path.substring(0, path.length() - suffix.length()));
            }
        }
        return -1;
    }

    /** Average colour of the given colour indices (0..15, clamped). 0 when the list is empty. */
    public static int average(int[] indices) {
        if (indices.length == 0) {
            return 0;
        }
        int r = 0;
        int g = 0;
        int b = 0;
        for (int idx : indices) {
            int c = RGB[Math.max(0, Math.min(15, idx))];
            r += c >> 16 & 0xFF;
            g += c >> 8 & 0xFF;
            b += c & 0xFF;
        }
        int n = indices.length;
        return (r / n) << 16 | (g / n) << 8 | (b / n);
    }

    /** Index of the wool colour closest to an RGB value. Greys that are far from every colour fall back to black, grey, light grey or white. */
    public static int closestIndex(int rgb) {
        int closest = -1;
        int best = 0;
        int r = rgb >> 16 & 0xFF;
        int g = rgb >> 8 & 0xFF;
        int b = rgb & 0xFF;
        if (Math.abs(r - g) > 5 || Math.abs(r - b) > 5) {
            for (int i = 0; i < 16; i++) {
                for (int c : CANDIDATES.get(i)) {
                    int dr = (c >> 16 & 0xFF) - r;
                    int dg = (c >> 8 & 0xFF) - g;
                    int db = (c & 0xFF) - b;
                    int d = 2 * dr * dr + 4 * dg * dg + 3 * db * db;
                    if (closest == -1 || d < best) {
                        closest = i;
                        best = d;
                    }
                }
            }
        }
        if (closest == -1 || best > 15000) {
            int total = r + g + b;
            closest = total < 125 ? 0 : total < 297 ? 8 : total < 579 ? 7 : 15;
        }
        return closest;
    }
}
