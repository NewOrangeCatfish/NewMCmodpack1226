package io.github.neworangecatfish.btcf.nightmare;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** What a Blood Chest (six rows) or a Steel Locker (seven rows of nineteen) holds. */
public class NightmareChestBlockEntity extends BaseContainerBlockEntity {
    public static final int BLOOD_CHEST_SIZE = 54;
    public static final int LOCKER_SIZE = 133;

    private NonNullList<ItemStack> items;

    public NightmareChestBlockEntity(BlockPos pos, BlockState state) {
        super(NightmareBlocks.CHEST_BE.get(), pos, state);
        items = NonNullList.withSize(sizeFor(state), ItemStack.EMPTY);
    }

    private static int sizeFor(BlockState state) {
        return state.getBlock() instanceof NightmareChestBlock c && c.locker() ? LOCKER_SIZE : BLOOD_CHEST_SIZE;
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack out = ContainerHelper.removeItem(items, slot, count);
        if (!out.isEmpty()) {
            setChanged();
        }
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        setChanged();
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return items.size() == LOCKER_SIZE ? new SteelLockerMenu(id, inventory, this) : ChestMenu.sixRows(id, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items = NonNullList.withSize(sizeFor(getBlockState()), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
    }
}
