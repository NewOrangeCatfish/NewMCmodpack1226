package io.github.neworangecatfish.btcf.infested;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import java.util.List;

/** Hooks the infested blocks of the registry spec into {@link BtcfInfestedBlock}. Call once from the mod constructor. */
public final class InfestedSetup {
    /** Every infested block of the spec (BTW stone, white stone, strata and the deepslate versions of the mid strata). */
    public static final List<String> NAMES = List.of(
            "infested_white_stone", "infested_white_cobble", "infested_white_stone_brick", "infested_cracked_white_stone_brick",
            "infested_mossy_white_stone_brick", "infested_chiseled_white_stone_brick", "infested_stone", "infested_deep_strata_stone",
            "infested_cobblestone", "infested_stone_brick", "infested_mossy_stone_brick", "infested_cracked_stone_brick",
            "infested_chiseled_stone_brick", "infested_deepstrata_cobblestone", "infested_deep_strata_stone_brick",
            "infested_deep_strata_mossy_stone_brick", "infested_deep_strata_cracked_stone_brick",
            "infested_deep_strata_chiseled_stone_brick", "infested_cobbled_deepslate", "infested_deepslate_bricks",
            "infested_cracked_deepslate_bricks", "infested_chiseled_deepslate", "infested_mossy_deepslate_bricks");

    private InfestedSetup() {}

    public static void init() {
        for (String n : NAMES) BtcfBlocks.overrideFactory(n, BtcfInfestedBlock::new);
    }
}
