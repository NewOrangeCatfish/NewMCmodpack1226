package io.github.neworangecatfish.btcf.ladder;

import io.github.neworangecatfish.btcf.item.ChiselItem;
import io.github.neworangecatfish.btcf.item.ToolKinds;
import io.github.neworangecatfish.btcf.tinkers.TinkersCompat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.TierSortingRegistry;

/**
 * What the BTW stone and ore rules ask while the pickaxe ladder is on. The ladder is on when Tinkers' Construct is
 * loaded: its pickaxes are the only way to climb it, so without Tinkers the game plays as plain BTW.
 */
public final class LadderRules {
    private LadderRules() {}

    public static boolean active() {
        return TinkersCompat.loaded();
    }

    /**
     * The rung a chisel counts as. The iron chisel takes bronze too (owner), so it stops at bronze and cannot get the
     * ores that wait for the iron pickaxe.
     */
    public static Tier chiselTier(int chiselLevel) {
        return switch (chiselLevel) {
            case 0 -> Tiers.WOOD;
            case 1 -> Tiers.STONE;
            case 2 -> LadderTiers.BRONZE;
            default -> Tiers.IRON;
        };
    }

    /** True when this pickaxe or chisel is high enough on the ladder to get what the block gives. */
    public static boolean canTake(ItemStack tool, BlockState state) {
        if (tool.getItem() instanceof ChiselItem chisel) {
            return TierSortingRegistry.isCorrectTierForDrops(chiselTier(chisel.harvestLevel()), state);
        }
        return tool.isCorrectToolForDrops(state);
    }

    /** A tool that carries its own tier (Tinkers) of bronze or better. */
    public static boolean bronzeOrBetter(ItemStack tool) {
        Tier own = ToolKinds.stackTier(tool);
        if (own == null) return false;
        var order = TierSortingRegistry.getSortedTiers();
        return order.indexOf(own) >= order.indexOf(LadderTiers.BRONZE);
    }
}
