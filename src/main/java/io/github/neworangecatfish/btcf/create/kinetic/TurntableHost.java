package io.github.neworangecatfish.btcf.create.kinetic;

import io.github.neworangecatfish.btcf.machine.entity.TurntableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The BTW turntable on Create power. */
public class TurntableHost extends KineticHostBlockEntity<TurntableBlockEntity> {
    public TurntableHost(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected TurntableBlockEntity createInner(BlockPos pos, BlockState state) {
        return new TurntableBlockEntity(pos, state);
    }

    @Override
    protected void tickInner(Level level, BlockPos pos, BlockState state) {
        TurntableBlockEntity.serverTick(level, pos, state, inner);
    }
}
