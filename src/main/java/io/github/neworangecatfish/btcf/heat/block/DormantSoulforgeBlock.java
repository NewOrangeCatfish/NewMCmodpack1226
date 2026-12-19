package io.github.neworangecatfish.btcf.heat.block;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Dormant soulforge (read from BTW DormantSoulforgeBlock; registry name {@code dormand_soulforge} is BTW's spelling): a block that
 * faces the player when placed (BTW: horizontal, never up or down, facing away from the player like the soulforge) and is 10/16
 * thick, 3 to 13 across its facing, strength 3, metal. It does nothing else: the soulforge is made from it by crafting
 * ({@code NetherStarCrafting}). The BTW head model is not ported, the block is one box with the dormant texture.
 */
public class DormantSoulforgeBlock extends Block {
    private static final VoxelShape NS = Block.box(3, 0, 0, 13, 16, 16);
    private static final VoxelShape EW = Block.box(0, 0, 3, 16, 16, 13);

    public DormantSoulforgeBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
    }

    public static void register() {
        BtcfBlocks.overrideFactory("dormand_soulforge", DormantSoulforgeBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(HorizontalDirectionalBlock.FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(HorizontalDirectionalBlock.FACING).getAxis() == Direction.Axis.Z ? NS : EW;
    }

    @Override
    public BlockState rotate(BlockState s, net.minecraft.world.level.block.Rotation r) {
        return s.setValue(HorizontalDirectionalBlock.FACING, r.rotate(s.getValue(HorizontalDirectionalBlock.FACING)));
    }
}
