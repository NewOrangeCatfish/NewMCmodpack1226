package io.github.neworangecatfish.btcf.mob;

import java.util.Map;
import java.util.function.IntUnaryOperator;

/**
 * BTW head drops, read from the patched mob death code: a grown mob killed by something other than the generic damage source
 * rolls nextInt(200); a kill with a battleaxe, or on a chopping block, divides the roll by 4; looting subtracts its level; under
 * 5 drops the head. Heads: skeleton skull, wither skeleton skull, zombie head (also zombie villagers), creeper head.
 */
public final class HeadDrop {
    private HeadDrop() {}

    public static final int ROLL_BOUND = 200;
    public static final int THRESHOLD = 5;

    /** Entity type id to head item id. */
    public static final Map<String, String> HEADS = Map.of(
            "minecraft:skeleton", "minecraft:skeleton_skull",
            "minecraft:wither_skeleton", "minecraft:wither_skeleton_skull",
            "minecraft:zombie", "minecraft:zombie_head",
            "minecraft:zombie_villager", "minecraft:zombie_head",
            "minecraft:creeper", "minecraft:creeper_head");

    public static boolean roll(IntUnaryOperator rng, int looting, boolean quick) {
        int r = rng.applyAsInt(ROLL_BOUND);
        if (quick) {
            r >>= 2;
        }
        r -= looting;
        return r < THRESHOLD;
    }
}
