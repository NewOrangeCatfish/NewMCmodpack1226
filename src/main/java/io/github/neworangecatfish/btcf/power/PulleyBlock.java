package io.github.neworangecatfish.btcf.power;

import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import io.github.neworangecatfish.btcf.machine.entity.BlockEntityHost;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Pulley: raises a platform when it has mechanical power and no redstone, lowers it when it has neither (and holds rope),
 * redstone on the block or the block above freezes it. Takes axles from the 4 horizontal sides and a hand crank.
 * Rope is put in by right clicking with rope (the rope item is registered by the items thread, looked up by name).
 */
public class PulleyBlock extends MechanicalConsumerBlock implements EntityBlock {
    public static final int ROPE_TICKS = 20;
    public PulleyBlock(Properties props) {
        super(props);
    }

    @Override
    public boolean acceptsAxleFrom(BlockState state, Direction side) {
        return side.getAxis().isHorizontal();
    }

    @Override
    public boolean acceptsHandCrankFrom(BlockState state, Direction side) {
        return side != Direction.DOWN && side != Direction.UP;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PulleyBlockEntity(pos, state);
    }

    /** +1 raise, -1 lower, 0 stay. */
    public static int desiredDirection(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof PulleyBlock)) return 0;
        if (level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.above())) return 0;
        if (MechPower.isPowered(level, pos, s)) return 1;
        PulleyBlockEntity be = BlockEntityHost.unwrap(level.getBlockEntity(pos), PulleyBlockEntity.class);
        return be != null && be.getRope() > 0 ? -1 : 0;
    }

    @Override
    protected void onPoweredChanged(ServerLevel level, BlockPos pos, BlockState state, boolean powered) {
        MovingPlatformEntity.tryStart(level, pos);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource rnd) {
        super.tick(state, level, pos, rnd);
        MovingPlatformEntity.tryStart(level, pos);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != PowerRegistry.PULLEY_ENTITY_TYPE.get()) return null;
        return (lvl, pos, st, be) -> {
            if ((lvl.getGameTime() + pos.asLong()) % ROPE_TICKS == 0) reelRope((ServerLevel) lvl, pos);
        };
    }

    /**
     * BTW PulleyTileEntity: with no anchor on the end, the pulley lets its rope down one block a second, and winds it back
     * up while it has power. Redstone stops both.
     */
    public static void reelRope(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        PulleyBlockEntity be = BlockEntityHost.unwrap(level.getBlockEntity(pos), PulleyBlockEntity.class);
        if (!(state.getBlock() instanceof PulleyBlock) || be == null) return;
        if (level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.above())) return;
        if (be.getMovingEntityId() != -1 && level.getEntity(be.getMovingEntityId()) instanceof MovingPlatformEntity e && !e.isRemoved()) return;
        BlockPos end = pos.below();
        while (level.getBlockState(end).getBlock() instanceof RopeBlock) end = end.below();
        if (level.getBlockState(end).getBlock() instanceof AnchorBlock) return; // the anchor moves as a platform instead
        if (MechPower.isPowered(level, pos, state)) {
            BlockPos last = end.above();
            if (!(level.getBlockState(last).getBlock() instanceof RopeBlock)) return;
            level.setBlock(last, Blocks.AIR.defaultBlockState(), 3);
            if (be.addRope(1) == 0) PowerBreaks.drop(level, pos, PowerRegistry.ROPE_ITEM.get(), 1);
            level.playSound(null, last, SoundType.WOOL.getBreakSound(), SoundSource.BLOCKS, 0.25F, 0.8F);
        } else {
            if (level.isOutsideBuildHeight(end) || !level.getBlockState(end).canBeReplaced() || !be.takeRope(1)) return;
            level.setBlock(end, PowerRegistry.ROPE.get().defaultBlockState(), 3);
            level.playSound(null, end, SoundType.WOOL.getPlaceSound(), SoundSource.BLOCKS, 0.25F, 0.8F);
            MovingPlatformEntity.tryStart(level, pos);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        PulleyBlockEntity be = BlockEntityHost.unwrap(level.getBlockEntity(pos), PulleyBlockEntity.class);
        if (be == null) return InteractionResult.PASS;
        if (!level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer sp) {
            net.minecraftforge.network.NetworkHooks.openScreen(sp, new net.minecraft.world.MenuProvider() {
                @Override
                public Component getDisplayName() {
                    return Component.translatable("block.btcf.pulley");
                }

                @Override
                public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id, net.minecraft.world.entity.player.Inventory inv, Player p) {
                    return new PulleyMenu(id, inv, be.getItems(), net.minecraft.world.inventory.ContainerLevelAccess.create(level, pos));
                }
            }, pos);
            level.scheduleTick(pos, this, 20);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        PulleyBlockEntity be = state.is(newState.getBlock()) || level.isClientSide ? null : BlockEntityHost.unwrap(level.getBlockEntity(pos), PulleyBlockEntity.class);
        if (be != null) {
            int all = be.takeAllRope();
            var rope = PowerRegistry.ROPE_ITEM.get();
            while (all > 0) {
                int n = Math.min(all, 64);
                PowerBreaks.drop(level, pos, rope, n);
                all -= n;
            }
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder b) {
        return List.of(new ItemStack(PowerRegistry.PULLEY_ITEM.get()));
    }

    // BTW: a comparator reads the rope inside
    @SuppressWarnings("deprecation")
    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @SuppressWarnings("deprecation")
    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        PulleyBlockEntity be = BlockEntityHost.unwrap(level.getBlockEntity(pos), PulleyBlockEntity.class);
        return be == null ? 0 : net.minecraftforge.items.ItemHandlerHelper.calcRedstoneFromInventory(be.getItems());
    }

    @Override
    public void onOverpower(Level level, BlockPos pos, BlockState state) {
        PowerBreaks.explodeDevice(level, pos);
        PowerBreaks.drop(level, pos, net.minecraft.world.item.Items.STICK, 2);
        PowerBreaks.drop(level, pos, PowerBreaks.modItem("saw_dust"), 2);
        PowerBreaks.drop(level, pos, PowerBreaks.modItem("gear"), 1);
        PowerBreaks.drop(level, pos, net.minecraft.world.item.Items.GOLD_NUGGET, 2);
        PowerBreaks.drop(level, pos, net.minecraft.world.item.Items.IRON_INGOT, 1);
    }
}
