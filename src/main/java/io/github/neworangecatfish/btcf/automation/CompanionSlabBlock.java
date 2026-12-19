package io.github.neworangecatfish.btcf.automation;

import io.github.neworangecatfish.btcf.machine.Sawable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/** Half of a companion cube. A saw with its blade pointing up or down cuts the slab up (one slab, two for a double slab); a sideways blade does nothing. */
public class CompanionSlabBlock extends SlabBlock implements Sawable {
    public CompanionSlabBlock(Properties p) {
        super(p);
    }

    @Override
    public boolean sawedBy(Level level, BlockPos pos, BlockState state, BlockPos sawPos, Direction sawFacing, boolean simulate) {
        if (sawFacing.getAxis().isHorizontal()) return false;
        if (simulate) return true;
        if (level instanceof ServerLevel sl) {
            CompanionCubeBlock.eject(sl, pos, state.getValue(TYPE) == SlabType.DOUBLE ? 2 : 1);
            sl.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            sl.playSound(null, pos, SoundEvents.WOLF_HURT, SoundSource.BLOCKS, 5.0F, 1.0F + (level.random.nextFloat() - level.random.nextFloat()) * 0.2F);
        }
        return true;
    }
}
