package io.github.neworangecatfish.btcf.placed;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A tool stuck into a block (BTW PlacedToolBlock and PlacedToolTileEntity, read). The tool is in the block entity; ORIENT is
 * whether it stands on the block below, hangs from the block above or sticks into the wall behind it (FACING points to the
 * block it is stuck in, for the wall case; for floor and ceiling it is where the player looked). A right click takes the
 * tool back. It has no collision, breaks when the block it is stuck in goes, and gives the tool back instead of itself.
 */
public class PlacedToolBlock extends BaseEntityBlock {
    public enum Orient implements StringRepresentable {
        FLOOR("floor"), CEILING("ceiling"), WALL("wall");

        private final String name;

        Orient(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final DirectionProperty FACING = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Orient> ORIENT = EnumProperty.create("orient", Orient.class);
    /** Box size of a placed tool (BTW getBlockBoundingBoxHeight and Width of tools and swords: both 0.75). */
    public static final double SIZE = 0.75;

    public PlacedToolBlock(Properties props) {
        super(props.noCollission().noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ORIENT, Orient.FLOOR));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, ORIENT);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PlacedToolBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    /** The direction from this block to the block the tool is stuck in. */
    public static Direction attachedTo(BlockState state) {
        return switch (state.getValue(ORIENT)) {
            case FLOOR -> Direction.DOWN;
            case CEILING -> Direction.UP;
            case WALL -> state.getValue(FACING);
        };
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        double w = SIZE, h = SIZE;
        double lo = 0.5 - w / 2, hi = 0.5 + w / 2;
        Direction facing = state.getValue(FACING);
        double x0 = lo, x1 = hi, z0 = lo, z1 = hi, y0 = lo, y1 = hi;
        // BTW: the box is thin (0.125) across the facing axis
        if (facing.getAxis() == Direction.Axis.Z) {
            x0 = 0.4375;
            x1 = 0.5625;
        } else {
            z0 = 0.4375;
            z1 = 0.5625;
        }
        switch (state.getValue(ORIENT)) {
            case FLOOR -> {
                y0 = 0.0;
                y1 = h;
            }
            case CEILING -> {
                y0 = 1.0 - h;
                y1 = 1.0;
            }
            case WALL -> {
                switch (facing) {
                    case NORTH -> {
                        z0 = 0.0;
                        z1 = h;
                    }
                    case SOUTH -> {
                        z0 = 1.0 - h;
                        z1 = 1.0;
                    }
                    case WEST -> {
                        x0 = 0.0;
                        x1 = h;
                    }
                    default -> {
                        x0 = 1.0 - h;
                        x1 = 1.0;
                    }
                }
            }
        }
        return Block.box(x0 * 16, y0 * 16, z0 * 16, x1 * 16, y1 * 16, z1 * 16);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction side = attachedTo(state);
        BlockPos support = pos.relative(side);
        return level.getBlockState(support).isFaceSturdy(level, support, side.getOpposite());
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (dir == attachedTo(state) && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PlacedToolBlockEntity be) || be.tool().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            ItemStack tool = be.takeTool();
            if (!player.getInventory().add(tool)) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, tool);
            }
            level.removeBlock(pos, false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PlacedToolBlockEntity be) {
            ItemStack tool = be.takeTool();
            if (!tool.isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, tool);
            }
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    /** The block gives the tool back (above), never itself. */
    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return List.of();
    }
}
