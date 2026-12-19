package io.github.neworangecatfish.btcf.item;

import io.github.neworangecatfish.btcf.registry.BtcfItems;

/** Hooks BTW item classes into the registry spec through the override hooks. Call once from the mod constructor. */
public final class ItemSetup {
    private ItemSetup() {}

    public static void init() {
        BtcfItems.overrideFactory("bone_carving", p -> new ProgressiveCraftingItem(p, ProgressiveCraftingItem.Kind.BONE, "bone_fish_hook"));
        BtcfItems.overrideFactory("web_untangling", p -> new ProgressiveCraftingItem(p, ProgressiveCraftingItem.Kind.SLIME, "minecraft:string"));
        BtcfItems.overrideFactory("sinew_extracting_beef", p -> new ProgressiveCraftingItem(p, ProgressiveCraftingItem.Kind.SLIME, "sinew"));
        BtcfItems.overrideFactory("sinew_extracting_wolf", p -> new ProgressiveCraftingItem(p, ProgressiveCraftingItem.Kind.SLIME, "sinew"));
        BtcfItems.overrideFactory("wicker_weaving", p -> new ProgressiveCraftingItem(p, ProgressiveCraftingItem.Kind.WICKER, "wicker_pane"));
        BtcfItems.overrideFactory("dung", DungItem::new);
        BtcfItems.overrideFactory("corpse_eye", CorpseEyeItem::new);
        // BTW BoneItem: maxCount 16
        ((io.github.neworangecatfish.btcf.mixin.ItemAccessor) net.minecraft.world.item.Items.BONE).btcf$setMaxStackSize(16);
        BtcfItems.overrideFactory("knitting", ProgressiveCraftingItem.Knitting::new);
    }
}
