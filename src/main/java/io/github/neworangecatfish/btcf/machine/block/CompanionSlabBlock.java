package io.github.neworangecatfish.btcf.machine.block;

import io.github.neworangecatfish.btcf.machine.Sawable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/** Companion slab: a saw blade from above or below takes the slab away and drops it (a side blade does nothing). */
public class CompanionSlabBlock extends SlabBlock implements Sawable {
    public CompanionSlabBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean onSawed(ServerLevel level, BlockPos pos, BlockState state, BlockPos sawPos, Direction sawFacing) {
        if (sawFacing.getAxis().isHorizontal() || state.getValue(TYPE) == SlabType.DOUBLE) {
            return false;
        }
        Block.popResource(level, pos, new ItemStack(this));
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        return true;
    }
}
