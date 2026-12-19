package io.github.neworangecatfish.btcf.cluster;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.world.item.BlockItem;

/**
 * Placed stone pieces (BTW PlacedStoneBlock, PlacedWhiteStoneBlock, StoneItem, WhiteStoneItem): behaviour for the spec
 * blocks {@code upper_strata_placed_stone}, {@code deep_strata_placed_stone}, {@code white_stone_placed_stone} and
 * their piece items. The items are plain block items; the block says it can be replaced by its own piece, so placing
 * another piece on or next to it fills a corner. Call from the mod constructor before the registry event.
 */
public final class ClusterRegistry {
    private ClusterRegistry() {}

    private static void stone(String block, String item) {
        BtcfBlocks.overrideFactory(block, p -> new PlacedStoneBlock(p, () -> BtcfItems.get(item)));
        BtcfItems.overrideFactory(item, p -> new BlockItem(BtcfBlocks.get(block), p));
    }

    public static void register() {
        stone("upper_strata_placed_stone", "stone_piece");
        stone("deepslate_placed_stone", "deepslate_piece"); // BTW mid strata, Decision 4: deepslate
        stone("deep_strata_placed_stone", "deep_strata_stone_piece");
        stone("white_stone_placed_stone", "white_stone");
    }
}
