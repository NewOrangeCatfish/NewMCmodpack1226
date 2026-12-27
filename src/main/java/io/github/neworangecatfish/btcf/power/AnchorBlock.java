package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The weight under the rope. It and the platform blocks linked to it become a {@link MovingPlatformEntity} when the pulley moves.
 * BTW AnchorBlock: a plate 6 pixels high with a knob in the middle, turned to the face it was placed on, and a thin piece of rope
 * to the knob when a rope (or, above, a pulley) is in line with it.
 */
public class AnchorBlock extends Block {
    /** The way the knob side of the plate looks: the face that was clicked when it was placed. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /** True when the thin piece of rope is drawn: above an upright anchor, below any other. */
    public static final BooleanProperty ROPE = BooleanProperty.create("rope");

    private static final VoxelShape[] SHAPES = {
            Block.box(0, 10, 0, 16, 16, 16), // down
            Block.box(0, 0, 0, 16, 6, 16),   // up
            Block.box(0, 0, 10, 16, 16, 16), // north
            Block.box(0, 0, 0, 16, 16, 6),   // south
            Block.box(10, 0, 0, 16, 16, 16), // west
            Block.box(0, 0, 0, 6, 16, 16)};  // east

    public AnchorBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(ROPE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ROPE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).get3DDataValue()];
    }

    private static boolean ropeAt(BlockGetter level, BlockPos pos, Direction facing) {
        if (facing == Direction.UP) {
            BlockState above = level.getBlockState(pos.above());
            return above.getBlock() instanceof RopeBlock || above.getBlock() instanceof PulleyBlock;
        }
        return level.getBlockState(pos.below()).getBlock() instanceof RopeBlock;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getClickedFace();
        return defaultBlockState().setValue(FACING, facing).setValue(ROPE, ropeAt(context.getLevel(), context.getClickedPos(), facing));
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return state.setValue(ROPE, ropeAt(level, pos, state.getValue(FACING)));
    }

    /** A platform that stops puts the anchor back with the state it left with, so the rope piece is read again. */
    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        boolean rope = ropeAt(level, pos, state.getValue(FACING));
        if (!level.isClientSide && rope != state.getValue(ROPE)) level.setBlock(pos, state.setValue(ROPE, rope), 2);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /** BTW AnchorBlock.retractRope: an empty hand takes back the lowest block of the rope hanging under the anchor. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty()
                || !(level.getBlockState(pos.below()).getBlock() instanceof RopeBlock)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            BlockPos end = pos.below();
            while (level.getBlockState(end.below()).getBlock() instanceof RopeBlock) end = end.below();
            level.levelEvent(2001, end, Block.getId(level.getBlockState(end)));
            level.setBlock(end, Blocks.AIR.defaultBlockState(), 3);
            ItemStack rope = new ItemStack(PowerRegistry.ROPE_ITEM.get());
            if (!player.getInventory().add(rope)) player.drop(rope, false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public boolean isLadder(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.LevelReader level,
                            net.minecraft.core.BlockPos pos, net.minecraft.world.entity.LivingEntity entity) {
        return true;
    }
}
