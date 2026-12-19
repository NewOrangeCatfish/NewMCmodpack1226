package io.github.neworangecatfish.btcf.automation;

import io.github.neworangecatfish.btcf.heat.MechPower;
import io.github.neworangecatfish.btcf.recipe.BtcfRecipes;
import io.github.neworangecatfish.btcf.recipe.BulkRecipe;
import io.github.neworangecatfish.btcf.recipe.BulkSystem;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One loom. It holds one item (BTW getInvMaxStackAmount = 1). Looms side by side with the same facing and power form
 * one machine of up to 17 looms; the first one in the row is the controller and the only one that counts time. Rules
 * (BTW CE LoomTileEntity, read): while the items of the whole row match a loom recipe, 200 ticks of work with a sound
 * every 25; then one item is taken from every loom of the row and the outputs come out of randomly chosen looms,
 * toward the front. Each recipe input stack is spread out to single items, one per loom.
 */
public class LoomBlockEntity extends BlockEntity implements Container {
    public static final int WORK_TICKS = 200;
    public static final int MAX_AFTER_CONTROLLER = 16;

    private ItemStack item = ItemStack.EMPTY;
    private int progress;
    private boolean processing;

    public LoomBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public int progress() {
        return progress;
    }

    public boolean isProcessing() {
        return processing;
    }

    // ---------------------------------------------------------------- Container (1 slot, 1 item)
    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return item.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return item;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (item.isEmpty()) return ItemStack.EMPTY;
        ItemStack out = item.split(amount);
        changed();
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack out = item;
        item = ItemStack.EMPTY;
        return out;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        item = stack;
        if (item.getCount() > 1) item.setCount(1);
        changed();
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean stillValid(Player p) {
        return false;
    }

    @Override
    public void clearContent() {
        item = ItemStack.EMPTY;
        changed();
    }

    private void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!item.isEmpty()) tag.put("item", item.save(new CompoundTag()));
        tag.putInt("progress", progress);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        item = tag.contains("item") ? ItemStack.of(tag.getCompound("item")) : ItemStack.EMPTY;
        progress = tag.getInt("progress");
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // ---------------------------------------------------------------- the row
    private static boolean rowMember(Level level, BlockPos pos, Direction facing) {
        BlockState s = level.getBlockState(pos);
        return s.getBlock() instanceof LoomBlock && s.getValue(LoomBlock.FACING) == facing && MechPower.isPowered(level, pos);
    }

    /** The row axis of a facing: looms stand side by side along the other horizontal axis. */
    private static Direction minusSide(Direction facing) {
        return facing.getAxis() == Direction.Axis.Z ? Direction.WEST : Direction.NORTH;
    }

    /** Controller = the end of the powered row with the lowest x (or z). BTW walks west or north, at most 16 looms. */
    public static BlockPos controllerOf(Level level, BlockPos pos, Direction facing) {
        Direction step = minusSide(facing);
        BlockPos controller = pos;
        BlockPos next = pos.relative(step);
        int n = 0;
        while (rowMember(level, next, facing) && level.getBlockEntity(next) instanceof LoomBlockEntity) {
            controller = next;
            if (++n >= MAX_AFTER_CONTROLLER) break;
            next = next.relative(step);
        }
        return controller;
    }

    /** The controller and then up to 16 looms toward +x (or +z). */
    public static List<LoomBlockEntity> rowOf(Level level, BlockPos pos, Direction facing) {
        List<LoomBlockEntity> row = new ArrayList<>();
        BlockPos c = controllerOf(level, pos, facing);
        if (!(level.getBlockEntity(c) instanceof LoomBlockEntity ce)) return row;
        row.add(ce);
        Direction step = minusSide(facing).getOpposite();
        BlockPos next = c.relative(step);
        int n = 0;
        while (rowMember(level, next, facing) && level.getBlockEntity(next) instanceof LoomBlockEntity le) {
            row.add(le);
            if (++n >= MAX_AFTER_CONTROLLER) break;
            next = next.relative(step);
        }
        return row;
    }

    /** True when this loom is the one that counts time: powered and at the minus end of its row. */
    public boolean isController(Level level) {
        BlockState s = getBlockState();
        return MechPower.isPowered(level, worldPosition) && controllerOf(level, worldPosition, s.getValue(LoomBlock.FACING)).equals(worldPosition);
    }

    /** The recipe the whole row would work on right now (single items, one per loom). */
    public static Optional<BulkRecipe> recipeFor(Level level, List<LoomBlockEntity> row) {
        List<ItemStack> contents = new ArrayList<>();
        for (LoomBlockEntity l : row) if (!l.item.isEmpty()) contents.add(l.item);
        return BtcfRecipes.findBulk(level, BulkSystem.LOOM, contents);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LoomBlockEntity be) {
        if (!(state.getBlock() instanceof LoomBlock)) return;
        if (!be.isController(level)) return;
        Direction facing = state.getValue(LoomBlock.FACING);
        List<LoomBlockEntity> row = rowOf(level, pos, facing);
        Optional<BulkRecipe> recipe = recipeFor(level, row);
        boolean was = be.processing;
        be.processing = recipe.isPresent();
        if (be.processing != was) markRow(level, row, be);
        if (recipe.isEmpty()) return;
        if (be.progress < WORK_TICKS) {
            if (be.progress % 25 == 0) {
                level.playSound(null, pos, SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.15F, level.random.nextFloat() * 0.2F + 0.4F);
                markRow(level, row, be);
            }
            be.progress++;
            return;
        }
        // done: every loom of the row gives up its item, the outputs leave through random looms of the row
        for (LoomBlockEntity l : row) l.removeItem(0, 1);
        for (ItemStack out : recipe.get().outputs()) {
            LoomBlockEntity from = row.get(level.random.nextInt(row.size()));
            eject(level, from.worldPosition, facing, out.copy());
        }
        BlockPos mid = row.get(row.size() / 2).worldPosition;
        level.playSound(null, mid, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.2F, 1.4F);
        be.progress = 0;
        be.processing = false;
        markRow(level, row, be);
    }

    /** Shares progress and the working flag with every loom of the row (BTW updateConnectedLooms). */
    private static void markRow(Level level, List<LoomBlockEntity> row, LoomBlockEntity controller) {
        for (LoomBlockEntity l : row) {
            l.processing = controller.processing;
            l.progress = controller.progress;
            BlockState s = l.getBlockState();
            if (s.getBlock() instanceof LoomBlock && s.getValue(LoomBlock.PROCESSING) != l.processing) {
                level.setBlock(l.worldPosition, s.setValue(LoomBlock.PROCESSING, l.processing), 3);
            }
            l.changed();
        }
    }

    /** Throws a stack out of the front face of a block. */
    public static void eject(Level level, BlockPos pos, Direction facing, ItemStack stack) {
        ItemEntity e = new ItemEntity(level, pos.getX() + 0.5 + facing.getStepX() * 0.6, pos.getY() + 0.4, pos.getZ() + 0.5 + facing.getStepZ() * 0.6, stack);
        e.setDeltaMovement(facing.getStepX() * 0.15, 0.1, facing.getStepZ() * 0.15);
        e.setPickUpDelay(10);
        level.addFreshEntity(e);
    }
}
