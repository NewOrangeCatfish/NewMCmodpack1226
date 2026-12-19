package io.github.neworangecatfish.btcf.create.kinetic;

import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntityTicker;
import io.github.neworangecatfish.btcf.power.ExternalPowered;
import io.github.neworangecatfish.btcf.power.PowerRegistry;
import io.github.neworangecatfish.btcf.power.PulleyBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * The BTW pulley when Create is installed: same id, rope slots and platform rules (raise while turning, lower when it
 * is not and has rope), driven by a Create shaft through either horizontal pair of sides.
 */
public class KineticPulleyBlock extends PulleyBlock implements IRotate, ExternalPowered {
    public static final EnumProperty<Direction.Axis> AXIS = KineticSupport.HORIZONTAL_AXIS;

    public KineticPulleyBlock(Properties props) {
        super(props);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(AXIS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AXIS, KineticSupport.horizontalAxis(context.getClickedFace(), context.getHorizontalDirection()));
    }

    @Override
    public boolean acceptsAxleFrom(BlockState state, Direction side) {
        return false;
    }

    @Override
    public boolean acceptsHandCrankFrom(BlockState state, Direction side) {
        return false;
    }

    @Override
    public boolean isExternallyPowered(LevelAccessor level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(pos) instanceof KineticHostBlockEntity<?> host && host.isRunning();
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == state.getValue(AXIS);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(AXIS);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PulleyHost(PowerRegistry.PULLEY_ENTITY_TYPE.get(), pos, state);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return new SmartBlockEntityTicker();
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        KineticSupport.onPlace(state, level, pos, old);
        super.onPlace(state, level, pos, old, moving);
    }

    @Override
    public void updateIndirectNeighbourShapes(BlockState state, LevelAccessor level, BlockPos pos, int flags, int count) {
        KineticSupport.updateIndirectNeighbourShapes(level, pos);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        KineticSupport.setPlacedBy(level, pos, placer, stack);
    }
}
