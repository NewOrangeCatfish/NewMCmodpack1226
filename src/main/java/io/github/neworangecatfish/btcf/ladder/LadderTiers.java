package io.github.neworangecatfish.btcf.ladder;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.common.TierSortingRegistry;

/**
 * The tool tiers of the pickaxe ladder (owner, 2027-01-02). In order: stone, copper, bronze, iron, deep iron, diamond
 * (= steel), cobalt, mithril, manyullyn, netherite, adamantium, soulforged steel. A block asks for a rung by being in
 * that tier's block tag; the tags ship in the {@code btcf_ladder} data pack, so without Tinkers' Construct they are empty.
 */
public final class LadderTiers {
    public static final ForgeTier COPPER = tier(1, "needs_ladder_copper");
    public static final ForgeTier BRONZE = tier(1, "needs_ladder_bronze");
    public static final ForgeTier DEEP_IRON = tier(2, "needs_ladder_deep_iron");
    public static final ForgeTier COBALT = tier(3, "needs_ladder_cobalt");
    public static final ForgeTier MITHRIL = tier(3, "needs_ladder_mithril");
    public static final ForgeTier MANYULLYN = tier(3, "needs_ladder_manyullyn");
    public static final ForgeTier ADAMANTIUM = tier(4, "needs_ladder_adamantium");

    private LadderTiers() {}

    private static ForgeTier tier(int level, String tag) {
        // uses, speed and damage are unused: Tinkers takes them from the material, only the level and tag matter here
        return new ForgeTier(level, 100, 2.0F, 0.0F, 0,
                TagKey.create(Registries.BLOCK, new ResourceLocation(BtcfInfo.MOD_ID, tag)), () -> Ingredient.EMPTY);
    }

    /** Called from common setup, before soulforged steel is sorted on top. */
    public static void registerSorting() {
        if (TierSortingRegistry.isTierSorted(COPPER)) return;
        sort(COPPER, "ladder_copper", Tiers.STONE, Tiers.IRON);
        sort(BRONZE, "ladder_bronze", COPPER, Tiers.IRON);
        sort(DEEP_IRON, "ladder_deep_iron", Tiers.IRON, Tiers.DIAMOND);
        sort(COBALT, "ladder_cobalt", Tiers.DIAMOND, Tiers.NETHERITE);
        sort(MITHRIL, "ladder_mithril", COBALT, Tiers.NETHERITE);
        sort(MANYULLYN, "ladder_manyullyn", MITHRIL, Tiers.NETHERITE);
        sort(ADAMANTIUM, "ladder_adamantium", Tiers.NETHERITE, null);
    }

    private static void sort(Tier tier, String name, Tier after, Tier before) {
        TierSortingRegistry.registerTier(tier, new ResourceLocation(BtcfInfo.MOD_ID, name),
                List.of(after), before == null ? List.of() : List.of(before));
    }
}
