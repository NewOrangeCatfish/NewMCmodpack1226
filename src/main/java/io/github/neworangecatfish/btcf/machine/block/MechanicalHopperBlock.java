package io.github.neworangecatfish.btcf.machine.block;

import io.github.neworangecatfish.btcf.power.PowerBreaks;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.entity.BlockEntityHost;
import io.github.neworangecatfish.btcf.machine.entity.MechanicalHopperBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

/**
 * BTW hopper: not a vanilla hopper. It needs mechanical power from a horizontal side to eject items downwards, takes
 * loose items from the top, and has a filter slot (wicker pane filters grain and gravel, soul sand filters souls and xp).
 */
public class MechanicalHopperBlock extends PoweredEntityBlock {
    /** True while the filter slot holds an item (used by the model). */
    public static final BooleanProperty HAS_FILTER = BooleanProperty.create("has_filter");
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 10, 0, 16, 16, 16), Block.box(4, 4, 4, 12, 10, 12),
            Block.box(6, 0, 6, 10, 4, 10));

    public MechanicalHopperBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POWERED, false).setValue(HAS_FILTER, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(HAS_FILTER);
    }

    @Override
    public boolean acceptsAxleFrom(BlockState state, Direction face) {
        return face.getAxis().isHorizontal();
    }

    @SuppressWarnings("deprecation")
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MechanicalHopperBlockEntity(pos, state);
    }

    /** BTW effect 2233: the hopper clanks as its trap door opens or shuts with the power. */
    @Override
    protected void onPoweredChanged(net.minecraft.server.level.ServerLevel level, BlockPos pos, BlockState state, boolean powered) {
        io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.HOPPER_CLOSE, pos, 0);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, MachineRegistry.HOPPER_BE.get(), MechanicalHopperBlockEntity::serverTick);
    }

    @SuppressWarnings("deprecation")
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof MenuProvider provider && player instanceof ServerPlayer sp) {
            NetworkHooks.openScreen(sp, provider, pos);
        }
        return InteractionResult.CONSUME;
    }

    @SuppressWarnings("deprecation")
    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @SuppressWarnings("deprecation")
    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        MechanicalHopperBlockEntity be = BlockEntityHost.unwrap(level.getBlockEntity(pos), MechanicalHopperBlockEntity.class);
        return be != null ? be.comparatorSignal() : 0;
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            MechanicalHopperBlockEntity be = BlockEntityHost.unwrap(level.getBlockEntity(pos), MechanicalHopperBlockEntity.class);
            if (be != null) {
                Containers.dropContents(level, pos, be);
                level.updateNeighbourForOutputSignal(pos, this);
            }
            super.onRemove(state, level, pos, newState, moved);
        }
    }


    @Override
    public void onOverpower(Level level, BlockPos pos, BlockState state) {
        PowerBreaks.explodeDevice(level, pos);
        PowerBreaks.drop(level, pos, net.minecraft.world.item.Items.STICK, 2);
        PowerBreaks.drop(level, pos, PowerBreaks.modItem("saw_dust"), 2);
        PowerBreaks.drop(level, pos, PowerBreaks.modItem("gear"), 1);
    }
}
