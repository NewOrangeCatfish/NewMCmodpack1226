package io.github.neworangecatfish.btcf.pottery;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * Wet pottery (BTW unfiredPottery subtypes): behaviour for the spec blocks {@code unfired_clay}, {@code unfired_crucible},
 * {@code unfired_planter}, {@code unfired_vase}, {@code unfired_urn}, {@code unfired_mould}, {@code unfired_crude_brick_placed}
 * (the wet clay brick, BTW subtype 5 and 6) and {@code unfired_nether_brick_placed} (subtype 7 and 8), and the items that
 * place the two bricks. The turntable chain (clay block, crucible, planter, vase, urn, brick, gone) and the kiln recipes
 * come from the recipe generator. Call from the mod constructor before the registry event.
 */
public final class PotteryRegistry {
    private PotteryRegistry() {}

    public static void register() {
        BtcfBlocks.overrideFactory("unfired_clay", p -> new UnfiredPotteryBlock(p, Shapes.block()));
        BtcfBlocks.overrideFactory("unfired_crucible", p -> new UnfiredPotteryBlock(p, Shapes.block()));
        BtcfBlocks.overrideFactory("unfired_planter", p -> new UnfiredPotteryBlock(p, Shapes.block()));
        BtcfBlocks.overrideFactory("unfired_vase", p -> new UnfiredPotteryBlock(p, Block.box(3, 0, 3, 13, 16, 13)));
        BtcfBlocks.overrideFactory("unfired_urn", p -> new UnfiredPotteryBlock(p, Block.box(5, 0, 5, 11, 10, 11)));
        BtcfBlocks.overrideFactory("unfired_mould", p -> new UnfiredPotteryBlock(p, Block.box(5, 0, 5, 11, 2, 11)));
        BtcfBlocks.overrideFactory("unfired_crude_brick_placed", p -> new UnfiredBrickBlock(p, () -> BtcfItems.get("unfired_brick")));
        BtcfBlocks.overrideFactory("unfired_nether_brick_placed", p -> new UnfiredBrickBlock(p, () -> BtcfItems.get("unfired_nether_brick")));
        BtcfItems.overrideFactory("unfired_brick", p -> new BlockItem(BtcfBlocks.get("unfired_crude_brick_placed"), p));
        BtcfItems.overrideFactory("unfired_nether_brick", p -> new BlockItem(BtcfBlocks.get("unfired_nether_brick_placed"), p));
    }
}
