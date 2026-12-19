package io.github.neworangecatfish.btcf.pottery;

import io.github.neworangecatfish.btcf.brick.BrickShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A wet brick or wet nether brick lying on a block (BTW UnfiredPotteryBlock subtypes 5, 6 and 7, 8). It lies along X or Z
 * like the placed crude brick ({@link BrickShape}); a turntable turns it a quarter turn. Unlike the sun-dried crude brick
 * it does not bake in daylight: it goes into the kiln.
 */
public class UnfiredBrickBlock extends UnfiredPotteryBlock {
    private final java.util.function.Supplier<net.minecraft.world.item.Item> pick;

    public UnfiredBrickBlock(Properties properties, java.util.function.Supplier<net.minecraft.world.item.Item> pick) {
        super(properties, BrickShape.ALONG_X);
        this.pick = pick;
        registerDefaultState(stateDefinition.any().setValue(BrickShape.AXIS, Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BrickShape.AXIS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(BrickShape.AXIS, BrickShape.axisFor(ctx.getClickedFace(), ctx.getHorizontalDirection()));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return BrickShape.shape(state.getValue(BrickShape.AXIS));
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90
                ? state.setValue(BrickShape.AXIS, state.getValue(BrickShape.AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) : state;
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return new ItemStack(pick.get());
    }
}
