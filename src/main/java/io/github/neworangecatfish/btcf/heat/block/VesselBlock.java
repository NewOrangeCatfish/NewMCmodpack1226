package io.github.neworangecatfish.btcf.heat.block;

import io.github.neworangecatfish.btcf.heat.entity.VesselBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.Direction;
import io.github.neworangecatfish.btcf.power.MechanicalConsumer;
import javax.annotation.Nullable;
import java.util.function.Supplier;

/** Base of the cauldron and the crucible blocks. The facing is the side it tips toward when it gets mechanical power. */
public abstract class VesselBlock extends BaseEntityBlock implements MechanicalConsumer {
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);

    protected VesselBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(HorizontalDirectionalBlock.FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, ctx.getHorizontalDirection().getOpposite());
    }

    /** BTW VesselBlock.spawnParticles: white smoke over a vessel that sits on fire and is not mechanically powered. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource rand) {
        BlockState under = level.getBlockState(pos.below());
        if (!io.github.neworangecatfish.btcf.power.MechPower.isPowered(level, pos, state)
                && (under.is(net.minecraft.world.level.block.Blocks.FIRE) || StokedFireBlock.isStokedFire(level, pos.below()))) {
            level.addParticle(io.github.neworangecatfish.btcf.fx.BtcfParticles.WHITE_SMOKE.get(), pos.getX() + rand.nextFloat(),
                    pos.getY() + rand.nextFloat() * 0.5 + 1.0, pos.getZ() + rand.nextFloat(), 0, 0, 0);
        }
    }

    /** Vessels take axles and hand cranks from the 4 horizontal sides (data/power.json "vessel"). */
    @Override
    public boolean acceptsAxleFrom(BlockState state, Direction side) {
        return side.getAxis().isHorizontal();
    }

    @Override
    public boolean acceptsHandCrankFrom(BlockState state, Direction side) {
        return side.getAxis().isHorizontal();
    }

    /** A vessel ignores overpower. */
    @Override
    public void onOverpower(Level level, BlockPos pos, BlockState state) {}

    @Override
    public int powerTickRate(BlockState state) {
        return 1;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    protected abstract Supplier<? extends BlockEntityType<? extends VesselBlockEntity>> beType();

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != beType().get()) return null;
        return (lvl, pos, st, be) -> VesselBlockEntity.serverTick(lvl, pos, st, (VesselBlockEntity) be);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof VesselBlockEntity vessel && player instanceof ServerPlayer sp && !vessel.openSideBlocked()) {
            NetworkHooks.openScreen(sp, vessel, buf -> { buf.writeBlockPos(pos); buf.writeBoolean(vessel.isCrucible()); });
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof VesselBlockEntity vessel) Containers.dropContents(level, pos, vessel);
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    // BTW: a comparator reads what is inside
    @SuppressWarnings("deprecation")
    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @SuppressWarnings("deprecation")
    @Override
    public int getAnalogOutputSignal(BlockState state, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.inventory.AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
    }
}
