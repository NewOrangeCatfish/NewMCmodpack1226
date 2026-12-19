package io.github.neworangecatfish.btcf.locator;

import io.github.neworangecatfish.btcf.registry.BtcfItems;

/** Installs the item overrides of the three piles. Call once from the mod constructor. */
public final class LocatorItems {
    private LocatorItems() {}

    public static void init() {
        BtcfItems.overrideFactory("emerald_pile", p -> new LocatorPileItem(p, 65408, (level, pos) -> PileTargets.get().villages(level, pos)));
        BtcfItems.overrideFactory("diamond_pile", p -> new LocatorPileItem(p, 6750207, (level, pos) -> PileTargets.get().temples(level, pos)));
        BtcfItems.overrideFactory("soul_sand_pile", SoulSandPileItem::new);
    }
}
