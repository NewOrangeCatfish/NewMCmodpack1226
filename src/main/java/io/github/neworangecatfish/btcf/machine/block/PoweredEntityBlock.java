package io.github.neworangecatfish.btcf.machine.block;

import io.github.neworangecatfish.btcf.heat.MechPower;
import io.github.neworangecatfish.btcf.power.MechanicalConsumer;
import io.github.neworangecatfish.btcf.power.MechanicalConsumerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Block-entity twin of {@link MechanicalConsumerBlock}: keeps the shared POWERED property in step with the power network
 * from a scheduled tick. The power thread's base class extends plain Block, but a machine with an inventory has to be a
 * {@code BaseEntityBlock}, so the same few lines live here. The answer comes from {@link MechPower} (the heat package's
 * query, which asks the real network unless a test pins it).
 */
public abstract class PoweredEntityBlock extends BaseEntityBlock implements MechanicalConsumer {
    public static final BooleanProperty POWERED = MechanicalConsumerBlock.POWERED;

    protected PoweredEntityBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(POWERED);
    }

    /** Called on the server after POWERED changed. */
    protected void onPoweredChanged(ServerLevel level, BlockPos pos, BlockState state, boolean powered) {
    }

    /** Re-reads the power now (the scheduled tick and the tests call this). */
    public void refreshPower(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(this)) {
            return;
        }
        boolean powered = MechPower.isPowered(level, pos);
        if (powered != state.getValue(POWERED)) {
            BlockState next = state.setValue(POWERED, powered);
            level.setBlock(pos, next, 3);
            onPoweredChanged(level, pos, next, powered);
        }
    }

    private void schedule(Level level, BlockPos pos, BlockState state) {
        if (!level.isClientSide && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, powerTickRate(state));
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        schedule(level, pos, state);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void neighborChanged(BlockState s, Level level, BlockPos pos, Block b, BlockPos from, boolean moving) {
        schedule(level, pos, s);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rnd) {
        refreshPower(level, pos);
    }

    public static boolean isOn(BlockState state) {
        return state.hasProperty(POWERED) && state.getValue(POWERED);
    }
}
