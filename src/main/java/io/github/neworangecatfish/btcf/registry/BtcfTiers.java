package io.github.neworangecatfish.btcf.registry;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.ladder.LadderTiers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.common.TierSortingRegistry;

import java.util.List;

/**
 * BTW tool tiers. Wood, stone, iron, diamond and gold tools are vanilla items that BTW patches (not registered here);
 * the one new tier is soulforged steel (harvest level 4, 2250 uses, speed 12, damage bonus 4: data/items.json tool_materials).
 */
public final class BtcfTiers {
    public static final ForgeTier SOULFORGED_STEEL = new ForgeTier(4, 2250, 12.0F, 4.0F, 0,
            BtcfTags.NEEDS_SOULFORGED_STEEL_TOOL, () -> Ingredient.EMPTY); // TODO(recipes): repair with soulforged_steel_ingot

    private BtcfTiers() {}

    /** The ladder tiers, then soulforged steel on top of them all. Called from common setup. */
    public static void registerSorting() {
        LadderTiers.registerSorting();
        if (!TierSortingRegistry.isTierSorted(SOULFORGED_STEEL)) {
            TierSortingRegistry.registerTier(SOULFORGED_STEEL, new ResourceLocation(BtcfInfo.MOD_ID, "soulforged_steel"),
                    List.of(LadderTiers.ADAMANTIUM), List.of());
        }
    }
}
