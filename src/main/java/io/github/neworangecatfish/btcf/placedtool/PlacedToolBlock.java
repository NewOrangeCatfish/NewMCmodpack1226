package io.github.neworangecatfish.btcf.placedtool;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * BTW PlacedToolBlock: a tool stuck to the side of a block (placed with sneak + right click holding a tool). It has
 * no collision, a thin selection box, hands the tool back on a right click, and drops the tool when broken or when
 * the support goes away. Drawn by a block entity renderer.
 */
public class PlacedToolBlock extends BaseEntityBlock {
    public PlacedToolBlock(Properties props) {
        super(props.noCollission().noOcclusion());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PlacedToolBlockEntity(pos, state);
    }

    private static Direction attached(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof PlacedToolBlockEntity be ? be.attached() : Direction.DOWN;
    }

    /** The support block must offer a sturdy centre on the side the tool is stuck to. */
    public static boolean supported(LevelReader level, BlockPos pos, Direction attached) {
        BlockPos support = pos.relative(attached);
        return level.getBlockState(support).isFaceSturdy(level, support, attached.getOpposite(), net.minecraft.world.level.block.SupportType.CENTER);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return ToolShapes.of(attached(level, pos));
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (level.getBlockEntity(pos) instanceof PlacedToolBlockEntity be && dir == be.attached() && !supported(level, pos, dir)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    /** A right click gives the tool back to the player (BTW PlacedToolBlock.onBlockActivated). */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof PlacedToolBlockEntity be) {
            ItemStack tool = be.take();
            if (!tool.isEmpty()) {
                player.getInventory().placeItemBackInInventory(tool);
            }
            level.removeBlock(pos, false);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof PlacedToolBlockEntity be) {
            ItemStack tool = be.take();
            if (!tool.isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, tool);
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    /** The tool comes out of the block entity, not from a loot table. */
    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return List.of();
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(pos) instanceof PlacedToolBlockEntity be ? be.tool().copy() : ItemStack.EMPTY;
    }
}
