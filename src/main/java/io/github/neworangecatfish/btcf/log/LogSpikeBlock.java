package io.github.neworangecatfish.btcf.log;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** BTW log spike: what is left of a chewed log, pointing toward its open end. Harvest level 1000: it only ever gives saw dust. */
public class LogSpikeBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    private static final VoxelShape[] SHAPES = new VoxelShape[6];

    static {
        SHAPES[Direction.DOWN.ordinal()] = Block.box(4, 0, 4, 12, 16, 12);
        SHAPES[Direction.UP.ordinal()] = Block.box(4, 0, 4, 12, 16, 12);
        SHAPES[Direction.NORTH.ordinal()] = Block.box(4, 4, 0, 12, 12, 16);
        SHAPES[Direction.SOUTH.ordinal()] = Block.box(4, 4, 0, 12, 12, 16);
        SHAPES[Direction.WEST.ordinal()] = Block.box(0, 4, 4, 16, 12, 12);
        SHAPES[Direction.EAST.ordinal()] = Block.box(0, 4, 4, 16, 12, 12);
    }

    public LogSpikeBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getClickedFace());
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos pos, CollisionContext c) {
        return SHAPES[s.getValue(FACING).ordinal()];
    }

    @Override
    public int getFlammability(BlockState s, BlockGetter level, BlockPos pos, Direction face) {
        return 5;
    }

    @Override
    public int getFireSpreadSpeed(BlockState s, BlockGetter level, BlockPos pos, Direction face) {
        return 5;
    }
}
