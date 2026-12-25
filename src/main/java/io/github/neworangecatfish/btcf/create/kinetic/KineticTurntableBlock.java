package io.github.neworangecatfish.btcf.create.kinetic;

import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntityTicker;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.block.TurntableBlock;
import io.github.neworangecatfish.btcf.power.ExternalPowered;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The BTW turntable when Create is installed: same id, same recipes, same switch (4 settings), but the shaft goes in
 * from below (Create rotation instead of a BTW axle). It turns while it gets at least {@link io.github.neworangecatfish.btcf.create.CreateNumbers#MIN_RPM}.
 */
public class KineticTurntableBlock extends TurntableBlock implements IRotate, ExternalPowered {
    public KineticTurntableBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean acceptsAxleFrom(BlockState state, Direction face) {
        return false; // BTW axles no longer drive this machine
    }

    @Override
    public boolean isExternallyPowered(LevelAccessor level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(pos) instanceof KineticHostBlockEntity<?> host && host.isRunning();
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == Direction.DOWN;
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return Direction.Axis.Y;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TurntableHost(MachineRegistry.TURNTABLE_BE.get(), pos, state);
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
