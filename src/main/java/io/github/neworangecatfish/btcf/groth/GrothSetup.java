package io.github.neworangecatfish.btcf.groth;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;

/** Gives the Nether Groth block and its spores their classes. Call once from the mod constructor. */
public final class GrothSetup {
    private GrothSetup() {}

    public static void init() {
        BtcfBlocks.overrideFactory("nether_groth", NetherGrothBlock::new);
        BtcfItems.overrideFactory("nether_groth_spores", GrothSporesItem::new);
    }
}
