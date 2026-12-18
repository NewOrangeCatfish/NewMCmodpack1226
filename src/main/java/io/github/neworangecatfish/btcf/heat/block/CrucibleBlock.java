package io.github.neworangecatfish.btcf.heat.block;

import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.entity.CrucibleBlockEntity;
import io.github.neworangecatfish.btcf.heat.entity.VesselBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class CrucibleBlock extends VesselBlock {
    public CrucibleBlock(Properties props) { super(props); }

    @Override
    protected Supplier<? extends BlockEntityType<? extends VesselBlockEntity>> beType() { return HeatRegistry.CRUCIBLE_BE; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CrucibleBlockEntity(pos, state); }
}
