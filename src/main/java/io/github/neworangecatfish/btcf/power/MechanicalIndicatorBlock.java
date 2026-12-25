package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** A simple machine that only shows whether it gets power (it lights up). Takes axles from any side and cranks from the sides. */
public class MechanicalIndicatorBlock extends MechanicalConsumerBlock {
    public MechanicalIndicatorBlock(Properties props) {
        super(props);
    }

    @Override
    public boolean acceptsAxleFrom(BlockState state, Direction side) {
        return true;
    }

    @Override
    public boolean acceptsHandCrankFrom(BlockState state, Direction side) {
        return side != Direction.DOWN && side != Direction.UP;
    }
}
