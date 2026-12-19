package io.github.neworangecatfish.btcf.storage;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Item store of the wicker basket (4 stacks) and the bark box (1 stack). It is deliberately not a vanilla Container:
 * BTW's hoppers do not reach into baskets, only the player does (right click). Source: BTW CE WickerBasketTileEntity,
 * BarkBoxTileEntity (read).
 */
public class StorageBlockEntity extends BlockEntity implements BasketBlock.BasketContents {
    /** Players farther than this (blocks) from an open basket let its lid close (BTW MAX_KEEP_OPEN_RANGE = 8). */
    public static final double KEEP_OPEN_RANGE = 8.0;
    private final NonNullList<ItemStack> items;

    public StorageBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {
        super(type, pos, state);
        this.items = NonNullList.withSize(slots, ItemStack.EMPTY);
    }

    public int size() {
        return items.size();
    }

    public ItemStack get(int slot) {
        return items.get(slot);
    }

    public void set(int slot, ItemStack stack) {
        items.set(slot, stack);
        changed();
    }

    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    public boolean isFull() {
        return items.stream().noneMatch(ItemStack::isEmpty);
    }

    /** Puts the stack in the first free slot. */
    public boolean insert(ItemStack stack) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).isEmpty()) {
                set(i, stack.copy());
                return true;
            }
        }
        return false;
    }

    /** Takes the stack of the highest filled slot (BTW takeLatestSlotStack), or EMPTY. */
    public ItemStack takeLast() {
        for (int i = items.size() - 1; i >= 0; i--) {
            if (!items.get(i).isEmpty()) return take(i);
        }
        return ItemStack.EMPTY;
    }

    public ItemStack take(int slot) {
        ItemStack s = items.get(slot);
        items.set(slot, ItemStack.EMPTY);
        changed();
        return s;
    }

    private void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    public void ejectContents(Level level, BlockPos pos) {
        Containers.dropContents(level, pos, items);
        items.clear();
    }

    /** Wicker basket: 1 + floor(14 * fullness) with every slot worth a quarter; bark box: its one stack (BTW calculateComparatorPower). */
    @Override
    public int comparatorSignal() {
        float fullness = 0;
        for (ItemStack s : items) {
            if (!s.isEmpty()) fullness += (float) s.getCount() / s.getMaxStackSize() / items.size();
        }
        return fullness > 0 ? 1 + (int) (14 * fullness) : 0;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.clear();
        ContainerHelper.loadAllItems(tag, items);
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

    /** Server tick: an open lid closes when no player is within range (BTW shouldStartClosingServerSide). */
    public static void serverTick(Level level, BlockPos pos, BlockState state, StorageBlockEntity be) {
        if (state.getValue(BasketBlock.OPEN) && level.getGameTime() % 20 == (pos.asLong() & 7)) {
            Player p = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, KEEP_OPEN_RANGE, false);
            if (p == null) {
                level.setBlock(pos, state.setValue(BasketBlock.OPEN, false), 3);
            }
        }
    }
}
