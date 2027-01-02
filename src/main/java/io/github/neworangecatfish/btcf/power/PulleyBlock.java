package io.github.neworangecatfish.btcf.power;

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
}
