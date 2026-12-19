package io.github.neworangecatfish.btcf.brick;

import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * An unfired crude clay brick lying on a block (BTW UnfiredBrickBlock). In full sunlight it bakes into a
 * {@link FiredBrickBlock} after 11900 ticks, rain on it undoes progress, and (in the difficulty modes that set
 * ShouldCrudeClayBricksBeTrampled) any walking creature crushes it. COOK 0 to 7 is the drying stage shown by the overlay.
 */
public class CrudeBrickBlock extends BaseEntityBlock {
    public static final IntegerProperty COOK = IntegerProperty.create("cook", 0, 7);

    public CrudeBrickBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BrickShape.AXIS, Direction.Axis.X).setValue(COOK, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BrickShape.AXIS, COOK);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CrudeBrickBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != BrickRegistry.CRUDE_BRICK_BE.get()) return null;
        return (lvl, pos, st, be) -> CrudeBrickBlockEntity.serverTick(lvl, pos, st, (CrudeBrickBlockEntity) be);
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
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return BrickSupport.canRestOn(level, pos);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!level.isClientSide && !canSurvive(state, level, pos)) level.destroyBlock(pos, true);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || entity.isRemoved() || !(entity instanceof LivingEntity) || entity instanceof AmbientCreature) return;
        if (!DifficultyData.current(level.getServer()).getBool("ShouldCrudeClayBricksBeTrampled")) return;
        if (entity.getBoundingBox().intersects(getShape(state, level, pos, CollisionContext.empty()).bounds().move(pos))) {
            level.destroyBlock(pos, true); // BTW plays the step sound and drops the brick's clay
        }
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90
                ? state.setValue(BrickShape.AXIS, state.getValue(BrickShape.AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) : state;
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return new ItemStack(BrickRegistry.crudeBrickItem());
    }
}
