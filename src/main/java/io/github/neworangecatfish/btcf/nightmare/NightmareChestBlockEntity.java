package io.github.neworangecatfish.btcf.nightmare;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a Blood Chest (six rows) or a Steel Locker (seven rows of nineteen) holds. A structure can name a loot table for it
 * to fill from when it is first looked into.
 */
public class NightmareChestBlockEntity extends RandomizableContainerBlockEntity {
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
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> list) {
        items = list;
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
        if (!trySaveLootTable(tag)) {
            ContainerHelper.saveAllItems(tag, items);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items = NonNullList.withSize(sizeFor(getBlockState()), ItemStack.EMPTY);
        if (!tryLoadLootTable(tag)) {
            ContainerHelper.loadAllItems(tag, items);
        }
    }
}
