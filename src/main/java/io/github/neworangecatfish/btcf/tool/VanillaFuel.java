package io.github.neworangecatfish.btcf.tool;

import java.util.Map;

/**
 * BTW fuel values (ticks, before the furnace doubling) for vanilla items whose value differs from vanilla 1.20.1.
 * (read) {@code api.crafting.FurnaceBurnTime}: oak planks 400, spruce 3/4 of that, birch 5/4, jungle 1/2, blaze rod 12800,
 * small fuel (shafts, bows) 50. Coal 1600 and lava bucket 20000 equal vanilla and are not listed. Logs, wood-based blocks
 * and plants are not listed because their BTW value is set inside patched vanilla code that was not decoded (unknown).
 */
public final class VanillaFuel {
    private VanillaFuel() {}

    private static final int PLANKS_OAK = 400;

    /** Item registry path (namespace minecraft) to burn time. */
    public static final Map<String, Integer> TABLE = Map.of(
            "oak_planks", PLANKS_OAK,
            "spruce_planks", PLANKS_OAK * 3 / 4,
            "birch_planks", PLANKS_OAK * 5 / 4,
            "jungle_planks", PLANKS_OAK / 2,
            "blaze_rod", 12800,
            "bow", 50);

    /** @return the BTW burn time, or -1 when vanilla's value stands */
    public static int burnTime(String path) {
        Integer t = TABLE.get(path);
        return t == null ? -1 : t;
    }
}
