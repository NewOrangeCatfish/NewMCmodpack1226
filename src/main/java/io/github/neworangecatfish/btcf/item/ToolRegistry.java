package io.github.neworangecatfish.btcf.item;

import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.world.item.Item;

/** Installs the item classes of the steel tools, the bows, the special arrows and the diamond shears (call before BtcfRegistries). */
public final class ToolRegistry {
    private ToolRegistry() {}

    // BTW damage minus 1 (hand) minus the soulforged steel bonus 4: see BtcfItems.tool().
    public static void register() {
        BtcfItems.overrideFactory("steel_pickaxe", p -> new SteelTools.Pickaxe(p, 0, -2.8F));
        BtcfItems.overrideFactory("mattock", p -> new MattockItem(p, 0, -2.8F));
        BtcfItems.overrideFactory("steel_shovel", p -> new SteelTools.Shovel(p, -1.0F, -3.0F));
        BtcfItems.overrideFactory("steel_hoe", p -> new SteelTools.Hoe(p, -1, -1.0F));
        BtcfItems.overrideFactory("steel_axe", p -> new SteelTools.Axe(p, 1.0F, -3.0F));
        BtcfItems.overrideFactory("battleaxe", p -> new BattleAxeItem(p, 2.0F, -3.0F));
        BtcfItems.overrideFactory("steel_sword", p -> new SteelTools.Sword(p, 3, -2.4F));
        BtcfItems.overrideFactory("diamond_shears", p -> new DiamondShearsItem(new Item.Properties().durability(500)));
        BtcfItems.overrideFactory("composite_bow", p -> new CompositeBowItem(new Item.Properties().durability(CompositeBowItem.DURABILITY)));
        BtcfItems.overrideFactory("rotten_arrow", ArrowItems.Rotten::new);
        BtcfItems.overrideFactory("broadhead_arrow", ArrowItems.Broadhead::new);
        BtcfItems.overrideFactory("iron_chisel", p -> new ChiselItem(p, 2, 1.0F));
    }
}
