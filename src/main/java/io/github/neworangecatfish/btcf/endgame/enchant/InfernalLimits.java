package io.github.neworangecatfish.btcf.endgame.enchant;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfTiers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Per item infernal limits: the highest base cost (player levels) and the number of enchantments the infernal
 * enchanter can put on it. 0 cost means it cannot be enchanted there. Values read from BTW's item constructors and
 * tool/armor material tables (data/items.json).
 */
public final class InfernalLimits {
    private InfernalLimits() {}

    public record Limits(int maxCost, int maxNum) {
        public static final Limits NONE = new Limits(0, 0);
    }

    /** Soulforged steel tools: BTW's yardstick for the top enchant. */
    public static final Limits STEEL_TOOL = new Limits(30, 4);

    public static Limits of(ItemStack stack) {
        Item item = stack.getItem();
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
        String path = key == null ? "" : key.getPath();
        // Nightmare Mode's blood gear (ItemBlood*: armour 50 cost and 3 enchantments, tools diamond-class cost and 4)
        if (item instanceof ArmorItem a && a.getMaterial() == io.github.neworangecatfish.btcf.nightmare.NightmareItems.BLOOD_ARMOR) return new Limits(50, 3);
        if (item instanceof TieredItem t && t.getTier() == io.github.neworangecatfish.btcf.nightmare.NightmareItems.BLOOD_TIER) return new Limits(30, 4);
        if (item instanceof ArmorItem a) return armor(a.getMaterial().getName());
        if (item instanceof BowItem) return new Limits(30, 3);
        if (item instanceof ShearsItem) return path.contains("diamond") ? new Limits(30, 4) : new Limits(25, 2);
        if (item instanceof TieredItem t) {
            if (path.contains("chisel")) return path.contains("diamond") ? new Limits(30, 4) : new Limits(25, 2);
            return tool(t.getTier());
        }
        return Limits.NONE;
    }

    private static Limits tool(Tier tier) {
        if (tier == BtcfTiers.SOULFORGED_STEEL) return STEEL_TOOL;
        if (tier == Tiers.WOOD) return new Limits(20, 2);
        if (tier == Tiers.STONE) return new Limits(10, 1);
        if (tier == Tiers.IRON) return new Limits(25, 2);
        if (tier == Tiers.GOLD) return new Limits(30, 3);
        if (tier == Tiers.DIAMOND) return new Limits(30, 2);
        return Limits.NONE;
    }

    /** Nightmare Mode's blood gear, which pays less for each further enchantment. */
    public static boolean isBlood(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof ArmorItem a && a.getMaterial() == io.github.neworangecatfish.btcf.nightmare.NightmareItems.BLOOD_ARMOR
                || item instanceof TieredItem t && t.getTier() == io.github.neworangecatfish.btcf.nightmare.NightmareItems.BLOOD_TIER;
    }

    /** Armor material names: vanilla ones are plain ("iron"), ours are "btcf:<family>". */
    static Limits armor(String material) {
        String m = material.startsWith(BtcfInfo.MOD_ID + ":") ? material.substring(BtcfInfo.MOD_ID.length() + 1) : material;
        return switch (m) {
            case "plate" -> new Limits(30, 4);
            case "special" -> new Limits(30, 3);
            case "gold" -> new Limits(30, 3);
            case "chainmail", "chain", "diamond" -> new Limits(30, 2);
            case "iron" -> new Limits(25, 2);
            case "leather", "gimp", "tanned_leather" -> new Limits(10, 2);
            default -> Limits.NONE;
        };
    }
}
