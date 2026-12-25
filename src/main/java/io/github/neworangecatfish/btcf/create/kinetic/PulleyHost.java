package io.github.neworangecatfish.btcf.create.kinetic;

import io.github.neworangecatfish.btcf.power.PulleyBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The BTW pulley (rope slots and the moving platform id) on Create power. The platform logic is in the block and MovingPlatformEntity. */
public class PulleyHost extends KineticHostBlockEntity<PulleyBlockEntity> {
    public PulleyHost(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected PulleyBlockEntity createInner(BlockPos pos, BlockState state) {
        return new PulleyBlockEntity(pos, state);
    }

    @Override
    protected void tickInner(Level level, BlockPos pos, BlockState state) {
        // the pulley has no tick of its own: its block ticks it (scheduled ticks), see KineticPulleyBlock
    }
}
