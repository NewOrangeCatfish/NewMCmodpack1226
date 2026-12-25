package io.github.neworangecatfish.btcf.loot;

import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * BTW ShovelItemStone (read): with {@code DoesStoneShovelDropPiles} (all modes but classic) a stone shovel cannot
 * lift a whole block, only clay; dirt, sand and gravel fall apart into piles.
 */
public final class StoneShovelRule {
    public static boolean blocksDrops(LootContext ctx) {
        ItemStack tool = ctx.getParamOrNull(LootContextParams.TOOL);
        BlockState state = ctx.getParamOrNull(LootContextParams.BLOCK_STATE);
        return tool != null && state != null && blocksDrops(tool, state,
                DifficultyData.current(ctx.getLevel().getServer()).getBool("DoesStoneShovelDropPiles"));
    }

    public static boolean blocksDrops(ItemStack tool, BlockState state, boolean dropsPiles) {
        return dropsPiles && tool.is(Items.STONE_SHOVEL) && !state.is(Blocks.CLAY);
    }

    private StoneShovelRule() {}
}
