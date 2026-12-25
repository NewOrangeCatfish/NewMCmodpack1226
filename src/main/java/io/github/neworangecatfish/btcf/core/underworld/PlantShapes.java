package io.github.neworangecatfish.btcf.core.underworld;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Block offsets of the Underworld's giant flowers, as Nightmare Mode builds them. */
public final class PlantShapes {
    private PlantShapes() {}

    /** The tulip's cup: rings of radius 1, 2 and 3 on three layers from the tip of the stem. */
    public static final List<int[]> TULIP_HEAD = tulipHead();
    /** The ring of radius 2 one block under the tip. */
    public static final List<int[]> TULIP_LIP = ring(2, -1);
    public static final List<int[]> BULB_SMALL = ball(6);
    public static final List<int[]> BULB_LARGE = ball(12);

    private static List<int[]> ring(int radius, int y) {
        List<int[]> out = new ArrayList<>();
        int outer = radius * radius;
        int inner = (radius - 1) * (radius - 1);
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int d = x * x + z * z;
                if (d <= outer && d > inner) out.add(new int[] {x, y, z});
            }
        }
        return Collections.unmodifiableList(out);
    }

    private static List<int[]> tulipHead() {
        List<int[]> out = new ArrayList<>();
        for (int layer = 0; layer < 3; layer++) out.addAll(ring(Math.max(1, 3 - (2 - layer)), layer));
        return Collections.unmodifiableList(out);
    }

    private static List<int[]> ball(int squared) {
        List<int[]> out = new ArrayList<>();
        for (int y = -4; y <= 4; y++) {
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    if (x * x + y * y + z * z <= squared) out.add(new int[] {x, y, z});
                }
            }
        }
        return Collections.unmodifiableList(out);
    }
}
