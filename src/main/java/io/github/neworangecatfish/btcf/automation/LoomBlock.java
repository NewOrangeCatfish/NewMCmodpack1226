package io.github.neworangecatfish.btcf.automation;

import io.github.neworangecatfish.btcf.power.PowerBreaks;
import io.github.neworangecatfish.btcf.power.MechanicalConsumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Loom block (BTW CE LoomBlock, read). FACING is the front (items come out there; the front looks at the player on
 * placement). An axle may feed it from any side except the top and the front. A right click puts one item from the
 * hand into the empty loom, or throws the item out of the front. POWERED follows the axle, PROCESSING the work.
 * An overpowered loom breaks and drops its parts.
 */
public class LoomBlock extends BaseEntityBlock implements MechanicalConsumer {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final BooleanProperty PROCESSING = BooleanProperty.create("processing");
    public static final int TICK_RATE = 10;

    public LoomBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false).setValue(PROCESSING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, POWERED, PROCESSING);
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
    public boolean acceptsAxleFrom(BlockState state, Direction side) {
        return side != Direction.UP && side != state.getValue(FACING);
    }

    @Override
    public int powerTickRate(BlockState state) {
        return TICK_RATE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LoomBlockEntity(AutomationRegistry.LOOM_BE.get(), pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != AutomationRegistry.LOOM_BE.get()) return null;
        return (lvl, pos, st, be) -> LoomBlockEntity.serverTick(lvl, pos, st, (LoomBlockEntity) be);
    }

    private void schedule(Level level, BlockPos pos) {
        if (!level.isClientSide && !level.getBlockTicks().hasScheduledTick(pos, this)) level.scheduleTick(pos, this, TICK_RATE);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        schedule(level, pos);
    }

    @Override
    public void neighborChanged(BlockState s, Level level, BlockPos pos, Block b, BlockPos from, boolean moving) {
        schedule(level, pos);
    }

    /** Random ticks heal a missed update (BTW randomUpdateTick). */
    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rnd) {
        schedule(level, pos);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rnd) {
        boolean powered = io.github.neworangecatfish.btcf.heat.MechPower.isPowered(level, pos);
        if (powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered), 3);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof LoomBlockEntity be)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (be.isEmpty()) {
            if (held.isEmpty()) return InteractionResult.PASS;
            be.setItem(0, held.split(1));
            io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.ITEM_COLLECTION_POP, pos, 0); // BTW effect 2231
        } else {
            LoomBlockEntity.eject(level, pos, state.getValue(FACING), be.removeItemNoUpdate(0));
            be.setChanged();
        }
        level.updateNeighbourForOutputSignal(pos, this);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof LoomBlockEntity be) {
            Containers.dropContents(level, pos, be);
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof LoomBlockEntity be ? AbstractContainerMenu.getRedstoneSignalFromContainer(be) : 0;
    }

    @Override
    public void onOverpower(Level level, BlockPos pos, BlockState state) {
        PowerBreaks.explodeDevice(level, pos);
        PowerBreaks.drop(level, pos, PowerBreaks.modItem("saw_dust"), 2);
        PowerBreaks.drop(level, pos, PowerBreaks.modItem("gear"), 1);
    }
}
