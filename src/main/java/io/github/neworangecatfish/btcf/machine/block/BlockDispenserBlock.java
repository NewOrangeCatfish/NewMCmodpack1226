package io.github.neworangecatfish.btcf.machine.block;

import io.github.neworangecatfish.btcf.machine.DispenserRules;
import io.github.neworangecatfish.btcf.machine.entity.BlockDispenserBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Block dispenser: on a redstone rising edge it places one block from its inventory in front; on the falling edge it
 * takes the item entities, or a collectable block, in front into its inventory (BTW CE behaviour, tick rate 4).
 */
public class BlockDispenserBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty TRIGGERED = BlockStateProperties.TRIGGERED;
    public static final int TICK_RATE = 4;

    public BlockDispenserBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TRIGGERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TRIGGERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BlockDispenserBlockEntity(pos, state);
    }

    @SuppressWarnings("deprecation")
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof MenuProvider provider && player instanceof ServerPlayer sp) {
            net.minecraftforge.network.NetworkHooks.openScreen(sp, provider, pos);
        }
        return InteractionResult.CONSUME;
    }

    public static boolean isReceivingPower(Level level, BlockPos pos) {
        return level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.above());
    }

    @SuppressWarnings("deprecation")
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        if (level.isClientSide) {
            return;
        }
        if (state.getValue(TRIGGERED) != isReceivingPower(level, pos) && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, TICK_RATE);
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean powered = isReceivingPower(level, pos);
        boolean triggered = state.getValue(TRIGGERED);
        if (powered && !triggered) {
            level.setBlock(pos, state.setValue(TRIGGERED, true), 3);
            dispense(level, pos, state);
        } else if (!powered && triggered) {
            level.setBlock(pos, state.setValue(TRIGGERED, false), 3);
            consume(level, pos, state);
        }
    }

    /** Places one block from the next occupied slot in front. Returns true if a block was placed. */
    public boolean dispense(ServerLevel level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        BlockPos target = pos.relative(facing);
        BlockState ts = level.getBlockState(target);
        if (level.getBlockEntity(pos) instanceof BlockDispenserBlockEntity be && (ts.isAir() || ts.canBeReplaced())) {
            int slot = be.pickSlot();
            if (slot >= 0 && DispenserRules.dispenseMiningCharge(level, pos, facing, be, slot)) {
                be.advancePast(slot);
                DispenserRules.smoke(level, pos, facing);
                return true;
            }
            if (slot >= 0 && DispenserRules.throwItem(level, pos, be, slot)) {
                be.advancePast(slot);
                DispenserRules.smoke(level, pos, facing);
                return true;
            }
            if (slot >= 0 && be.getItem(slot).getItem() instanceof BlockItem blockItem) {
                ItemStack one = be.getItem(slot).copy();
                one.setCount(1);
                InteractionResult result = blockItem.place(new DirectionalPlaceContext(level, target, facing, one, facing.getOpposite()));
                if (result.consumesAction()) {
                    be.getItem(slot).shrink(1);
                    be.advancePast(slot);
                    // BTW effect 2236: the placed block's own place sound at pitch 0.8, then the smoke of effect 2241
                    BlockState placed = level.getBlockState(target);
                    level.playSound(null, target, placed.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
                    DispenserRules.smoke(level, pos, facing);
                    return true;
                }
            }
        }
        // BTW effect 2238: a quiet, low click
        level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.1F, 0.5F);
        return false;
    }

    /**
     * BTW order: an entity in front that the dispenser eats (wolf, sheep) first, else the item entities, else the block
     * in front by {@link DispenserRules#retrieved} (destroyed blocks vanish even when the inventory is full).
     */
    public boolean consume(ServerLevel level, BlockPos pos, BlockState state) {
        BlockPos target = pos.relative(state.getValue(FACING));
        if (!(level.getBlockEntity(pos) instanceof BlockDispenserBlockEntity be)) {
            return false;
        }
        if (DispenserRules.consumeEntity(level, pos, target, be)) {
            return true;
        }
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, new AABB(target));
        for (ItemEntity e : items) {
            if (e.isRemoved()) {
                continue;
            }
            ItemStack rest = be.addItem(e.getItem().copy());
            if (rest.getCount() != e.getItem().getCount()) {
                if (rest.isEmpty()) {
                    e.discard();
                } else {
                    e.setItem(rest);
                }
                return true;
            }
        }
        BlockState ts = level.getBlockState(target);
        if (ts.isAir()) {
            return false;
        }
        boolean destroyed = DispenserRules.isDestroyed(ts);
        List<ItemStack> got = destroyed ? List.of() : DispenserRules.retrieved(level, target, ts);
        if (got == null) {
            return false;
        }
        for (ItemStack s : got) {
            if (be.roomFor(s, 0, be.getContainerSize() - 1) < s.getCount()) {
                return false;
            }
        }
        for (ItemStack s : got) {
            be.addItem(s);
        }
        DispenserRules.onRemoved(level, target, ts);
        return true;
    }

    @SuppressWarnings("deprecation")
    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @SuppressWarnings("deprecation")
    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BlockDispenserBlockEntity be ? net.minecraft.world.inventory.AbstractContainerMenu.getRedstoneSignalFromContainer(be) : 0;
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof BlockDispenserBlockEntity be) {
                Containers.dropContents(level, pos, be);
                level.updateNeighbourForOutputSignal(pos, this);
            }
            super.onRemove(state, level, pos, newState, moved);
        }
    }
}
