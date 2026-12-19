package io.github.neworangecatfish.btcf.lava;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import java.util.Map;

/** Hooks the loose cobblestone and stone brick blocks into {@link LavaReceiverBlock}. Call once from the mod constructor. */
public final class LavaSetup {
    /** Loose block to the stone it fuses into (BTW onBlockSolidified: stone of the same layer, white stone for the white ones). */
    public static final Map<String, String> SOLIDIFIES_TO = Map.of(
            "loose_cobblestone", "minecraft:stone",
            "loose_stone_brick", "minecraft:stone",
            "loose_cobbled_deepslate", "minecraft:deepslate",
            "loose_deepslate_brick", "minecraft:deepslate",
            "loose_deep_strata_cobblestone", "btcf:deep_strata_stone",
            "loose_deep_strata_stone_brick", "btcf:deep_strata_stone",
            "loose_white_cobble", "btcf:white_stone_block",
            "loose_white_stone_brick", "btcf:white_stone_block");

    private LavaSetup() {}

    public static void init() {
        SOLIDIFIES_TO.forEach((name, solid) -> BtcfBlocks.overrideFactory(name, p -> new LavaReceiverBlock(p, solid)));
    }
}
