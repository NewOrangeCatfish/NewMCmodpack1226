package io.github.neworangecatfish.btcf.log;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * BTW wood cinders: what a smouldering log leaves. Falls like gravel (a stump does not), dissolves in rain one time in five,
 * drops nothing. A stump (the flag follows the log it came from) can not be harvested: any tool turns it into a charred stump,
 * see {@link LogChewing}. (read from BTW WoodCindersBlock; BTW also scatters ash on landing, not ported)
 */
public class WoodCindersBlock extends FallingBlock {
    public static final BooleanProperty STUMP = BooleanProperty.create("stump");

    public WoodCindersBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(STUMP, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(STUMP);
    }

    @Override
    public boolean isRandomlyTicking(BlockState s) {
        return true;
    }

    @Override
    public void tick(BlockState s, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!s.getValue(STUMP)) super.tick(s, level, pos, random);
    }

    @Override
    public void randomTick(BlockState s, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!s.getValue(STUMP) && random.nextInt(Smoulder.RAIN_OUT_CHANCE) == 0 && level.isRainingAt(pos.above())) {
            level.removeBlock(pos, false);
        }
    }
}
