package io.github.neworangecatfish.btcf.item;

import io.github.neworangecatfish.btcf.registry.BtcfItems;

/** Hooks the primitive (Getting Started) item classes into the registry. Call once from the mod constructor. */
public final class PrimitiveItems {
    private PrimitiveItems() {}

    public static void init() {
        BtcfItems.overrideFactory("wooden_club", p -> new ClubItem(p, 1.0));
        BtcfItems.overrideFactory("bone_club", p -> new ClubItem(p, 3.0));
        // exhaustion per use, base chance, max chance, chance increase per use (BTWItems.java)
        BtcfItems.overrideFactory("fire_plough", p -> new FireStarterItem(p, new FireStarterChance(-0.1F, 0.1F, 0.001F), 0.05F));
        // BTW CocoaBeanItem (read): placed on the side of a jungle log, edible otherwise; the vanilla item name block item does both
        BtcfItems.overrideFactory("cocoa_beans", p -> new net.minecraft.world.item.ItemNameBlockItem(net.minecraft.world.level.block.Blocks.COCOA, p));
        BtcfItems.overrideFactory("bow_drill", p -> new FireStarterItem(p, new FireStarterChance(-0.1F, 0.1F, 0.004F), 0.025F));
    }
}
