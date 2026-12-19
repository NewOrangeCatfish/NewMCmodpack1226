package io.github.neworangecatfish.btcf.pottery;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A fired urn standing in the world (BTW aestheticNonOpaque, subtype 0). It is placed from the {@code btcf:urn} item and
 * drops it again. Under a powered soul sand hopper it collects the hopper's souls: with 8 souls the hopper turns it into a
 * soul urn item (see {@code MechanicalHopperBlockEntity}). The box is BTW's (0.3125 to 0.6875 wide, 0.625 high); BTW lifts
 * the box 0.375 when a hopper is above, not ported (the model is static). (read)
 */
public class UrnBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 10, 11);

    public UrnBlock(Properties props) {
        super(props);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return dir == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, dir, neighbour, level, pos, neighbourPos);
    }
}
