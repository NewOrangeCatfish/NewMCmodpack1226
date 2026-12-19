package io.github.neworangecatfish.btcf.create.kinetic;

import com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Create's hand crank block entity for our two crank blocks: stress values come from the block (registered in CreateBootstrap), not from Create's hand crank. */
public class BtcfCrankBlockEntity extends HandCrankBlockEntity {
    public BtcfCrankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected Block getStressConfigKey() {
        return getBlockState().getBlock();
    }

    @Override
    public void tickAudio() {
        // Create plays its cranking sound only for its own crank; ours are silent until a playtest says otherwise
    }
}
