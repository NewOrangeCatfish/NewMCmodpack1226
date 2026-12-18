package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Base class for machines: keeps a POWERED property in step with {@link MechPower#isPowered} and calls
 * {@link #onPoweredChanged}. Machine threads extend this and implement {@link MechanicalConsumer#acceptsAxleFrom}.
 * Subclasses that add properties must call {@code super.createBlockStateDefinition(b)} first.
 */
public abstract class MechanicalConsumerBlock extends Block implements MechanicalConsumer {
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    protected MechanicalConsumerBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(POWERED);
    }

    /** Called on the server after the powered state changed. */
    protected void onPoweredChanged(ServerLevel level, BlockPos pos, BlockState state, boolean powered) {}

    private void schedule(Level level, BlockPos pos, BlockState state) {
        if (!level.isClientSide && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, powerTickRate(state));
        }
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        schedule(level, pos, state);
    }

    @Override
    public void neighborChanged(BlockState s, Level level, BlockPos pos, Block b, BlockPos from, boolean moving) {
        schedule(level, pos, s);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rnd) {
        boolean powered = MechPower.isPowered(level, pos, state);
        if (powered != state.getValue(POWERED)) {
            BlockState ns = state.setValue(POWERED, powered);
            level.setBlock(pos, ns, 3);
            onPoweredChanged(level, pos, ns, powered);
        }
    }
}
