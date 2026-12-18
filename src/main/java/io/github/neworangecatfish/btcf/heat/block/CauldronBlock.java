package io.github.neworangecatfish.btcf.heat.block;

import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.entity.CauldronBlockEntity;
import io.github.neworangecatfish.btcf.heat.entity.VesselBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class CauldronBlock extends VesselBlock {
    public CauldronBlock(Properties props) { super(props); }

    @Override
    protected Supplier<? extends BlockEntityType<? extends VesselBlockEntity>> beType() { return HeatRegistry.CAULDRON_BE; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CauldronBlockEntity(pos, state); }
}
