package io.github.neworangecatfish.btcf.machine.block;

import io.github.neworangecatfish.btcf.power.PowerBreaks;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.entity.TurntableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Turntable: powered from below, it turns the blocks above it and runs turntable recipes. */
public class TurntableBlock extends PoweredEntityBlock {
    /** Switch setting 0 to 3, see {@link TurntableBlockEntity#TICKS_BY_SETTING}. */
    public static final IntegerProperty SETTING = IntegerProperty.create("setting", 0, 3);

    public TurntableBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POWERED, false).setValue(SETTING, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SETTING);
    }

    @Override
    public boolean acceptsAxleFrom(BlockState state, Direction face) {
        return face == Direction.DOWN;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TurntableBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, MachineRegistry.TURNTABLE_BE.get(), TurntableBlockEntity::serverTick);
    }

    /** Empty hand click cycles the switch (4 settings). */
    @SuppressWarnings("deprecation")
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.getItemInHand(hand).isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            int next = (state.getValue(SETTING) + 1) % 4;
            level.setBlock(pos, state.setValue(SETTING, next), 3);
            player.displayClientMessage(Component.translatable("message.btcf.turntable_setting", TurntableBlockEntity.TICKS_BY_SETTING[next]), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onOverpower(Level level, BlockPos pos, BlockState state) {
        PowerBreaks.explodeDevice(level, pos);
        PowerBreaks.drop(level, pos, net.minecraft.world.item.Items.REDSTONE, 1);
        PowerBreaks.stonePieces(level, pos, 16);
        PowerBreaks.drop(level, pos, PowerBreaks.modItem("oak_siding"), 2);
    }
}
