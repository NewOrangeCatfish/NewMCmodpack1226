package io.github.neworangecatfish.btcf.tool;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * BTW fuel values (ticks, before the furnace doubling) for vanilla items.
 * (read) {@code api.crafting.FurnaceBurnTime} and the patched vanilla classes: BTW's furnace asks only the item
 * ({@code Item.getFurnaceBurnTime}, default 0), so a vanilla item burns only where the patch sets a value:
 * <ul>
 * <li>planks by wood type: oak 400, spruce 3/4, birch 5/4, jungle 1/2 ({@code PlanksBlock.getFurnaceBurnTimeByWoodType})</li>
 * <li>logs: 4 x the planks value ({@code LogBlock}); stairs 3/4 and slabs 1/2 of it ({@code WoodStairsBlock}, {@code WoodSlabBlock})</li>
 * <li>bookshelf, chest, trapped chest, fence gate, jukebox, note block: 200 ({@code WOOD_BASED_BLOCK})</li>
 * <li>lily pad and flowers 10 (damp vegetation), saplings, feather, sugar cane, paper 25 (kindling), stick 50 (shaft),
 *     bow 150 (3 shafts), boat 500, wooden tools 200, blaze rod 12800, coal 1600, lava bucket 20000</li>
 * </ul>
 * Everything else that vanilla 1.20.1 burns but BTW 1.6.4 had no fuel value for (doors, fences, ladders, signs, pressure
 * plates, buttons, trapdoors, crafting table, wool, carpet) is {@code 0} here (inferred from the default of 0).
 * Items that only exist in 1.20.1 are not touched.
 */
public final class VanillaFuel {
    private VanillaFuel() {}

    private static final int PLANKS_OAK = 400;
    private static final int SHAFT = 50;
    private static final int KINDLING = 25;
    private static final int DAMP = 10;
    private static final int WOOD_BASED = PLANKS_OAK / 2;

    private static final String[] WOODS = {"oak", "spruce", "birch", "jungle"};
    private static final int[] PLANKS = {PLANKS_OAK, PLANKS_OAK * 3 / 4, PLANKS_OAK * 5 / 4, PLANKS_OAK / 2};

    /** Item registry path (namespace minecraft) to burn time; 0 means "does not burn in BTW". */
    public static final Map<String, Integer> TABLE = build();

    private static Map<String, Integer> build() {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (int i = 0; i < WOODS.length; i++) {
            String w = WOODS[i];
            int p = PLANKS[i];
            m.put(w + "_planks", p);
            m.put(w + "_log", p * 4);
            m.put("stripped_" + w + "_log", p * 4);
            m.put(w + "_wood", p * 4);
            m.put("stripped_" + w + "_wood", p * 4);
            m.put(w + "_stairs", p * 3 / 4);
            m.put(w + "_slab", p / 2);
            m.put(w + "_fence_gate", WOOD_BASED);
            m.put(w + "_sapling", KINDLING);
            m.put(w + "_boat", 5 * (PLANKS_OAK / 2) / 2);
            // 1.6.4 wooden blocks without a BTW value
            m.put(w + "_door", 0);
            m.put(w + "_trapdoor", 0);
            m.put(w + "_fence", 0);
            m.put(w + "_sign", 0);
            m.put(w + "_pressure_plate", 0);
            m.put(w + "_button", 0);
        }
        m.put("bookshelf", WOOD_BASED);
        m.put("chest", WOOD_BASED);
        m.put("trapped_chest", WOOD_BASED);
        m.put("jukebox", WOOD_BASED);
        m.put("note_block", WOOD_BASED);
        m.put("lily_pad", DAMP);
        m.put("dandelion", DAMP);
        m.put("poppy", DAMP);
        m.put("feather", KINDLING);
        m.put("sugar_cane", KINDLING);
        m.put("paper", KINDLING);
        m.put("stick", SHAFT);
        m.put("bow", 3 * SHAFT);
        m.put("blaze_rod", 12800);
        m.put("ladder", 0);
        m.put("crafting_table", 0);
        for (String c : new String[] {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray",
                "cyan", "purple", "blue", "brown", "green", "red", "black"}) {
            m.put(c + "_wool", 0);
            m.put(c + "_carpet", 0);
        }
        return Map.copyOf(m);
    }

    /** @return the BTW burn time (0 = not a fuel), or -1 when vanilla's value stands */
    public static int burnTime(String path) {
        Integer t = TABLE.get(path);
        return t == null ? -1 : t;
    }
}
