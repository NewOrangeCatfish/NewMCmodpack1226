package io.github.neworangecatfish.btcf.storage;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Shared rules of BTW's lidded wicker and bark containers (hamper, wicker basket, bark box): they face the player,
 * need a solid top face under them, and break (dropping their parts and their contents) when that support goes.
 * The state holds FACING, OPEN (lid up) and HAS_CONTENTS (lid shape). Source: BTW CE BasketBlock (read).
 */
public abstract class BasketBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final BooleanProperty HAS_CONTENTS = BooleanProperty.create("has_contents");

    protected BasketBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false).setValue(HAS_CONTENTS, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, OPEN, HAS_CONTENTS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState s, Rotation r) {
        return s.setValue(FACING, r.rotate(s.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState s, Mirror m) {
        return s.rotate(m.getRotation(s.getValue(FACING)));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!level.isClientSide && !canSurvive(state, level, pos)) breakToParts(level, pos);
    }

    /** What BTW gives back when the container is broken by anything but a proper dig (rules only, CC BY 4.0). */
    protected abstract void dropParts(Level level, BlockPos pos);

    /** Breaks the container into its parts; what is inside falls out with it. */
    protected void breakToParts(Level level, BlockPos pos) {
        level.destroyBlock(pos, false);
        dropParts(level, pos);
    }

    /** Contents fall out when the block goes (also when a piston or fluid replaces it). */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof BasketContents c) c.ejectContents(level, pos);
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BasketContents c ? c.comparatorSignal() : 0;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(OPEN) ? OPEN_SHAPE : CLOSED_SHAPE;
    }

    protected static final VoxelShape CLOSED_SHAPE = Block.box(0, 0, 0, 16, 8, 16);
    protected static final VoxelShape OPEN_SHAPE = Block.box(0, 0, 0, 16, 12, 16);

    /** What the block entity of a basket-like block offers to the block. */
    public interface BasketContents {
        void ejectContents(Level level, BlockPos pos);

        int comparatorSignal();
    }

    protected static void sound(Level level, BlockPos pos, SoundEvent ev, float vol, float pitch) {
        level.playSound(null, pos, ev, SoundSource.BLOCKS, vol, pitch);
    }

    /** Gives a stack to the player, or throws what does not fit out of the front of the block. */
    public static void giveOrEject(Level level, BlockPos pos, Direction facing, Player player, ItemStack stack) {
        if (stack.isEmpty()) return;
        if (!player.getInventory().add(stack) && !stack.isEmpty()) {
            net.minecraft.world.entity.item.ItemEntity e = new net.minecraft.world.entity.item.ItemEntity(level,
                    pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, stack);
            e.setDeltaMovement(facing.getStepX() * 0.15, 0.2, facing.getStepZ() * 0.15);
            e.setPickUpDelay(10);
            level.addFreshEntity(e);
        }
    }

    @Nullable
    protected static Direction front(BlockState s) {
        return s.getValue(FACING);
    }
}
