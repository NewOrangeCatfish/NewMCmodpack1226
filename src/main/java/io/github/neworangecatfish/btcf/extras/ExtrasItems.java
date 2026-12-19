package io.github.neworangecatfish.btcf.extras;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.world.item.BlockItem;

/** Hooks the Extras item classes into the registry. Call once from the mod constructor. */
public final class ExtrasItems {
    private ExtrasItems() {}

    public static void init() {
        BtcfItems.overrideFactory("stump_remover", StumpRemoverItem::new);
        BtcfItems.overrideFactory("mould", MouldItem::new);
        BtcfItems.overrideFactory("tuning_fork", TuningForkItem::new);
        for (String c : new String[] {"legacy_candle_block", "plain_candle", "black_candle", "red_candle", "green_candle", "brown_candle",
                "blue_candle", "purple_candle", "cyan_candle", "light_gray_candle", "gray_candle", "pink_candle", "lime_candle",
                "yellow_candle", "light_blue_candle", "magenta_candle", "orange_candle", "white_candle"}) {
            BtcfBlocks.overrideFactory(c, CandleBlock::new);
        }
        // BTW's candle item places a plain candle (the coloured candles are their own block items)
        BtcfItems.overrideFactory("candle", p -> new BlockItem(BtcfBlocks.get("plain_candle"), p));
    }
}
