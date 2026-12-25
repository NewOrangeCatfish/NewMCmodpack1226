package io.github.neworangecatfish.btcf.machine.entity;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.entity.player.Player;
import io.github.neworangecatfish.btcf.machine.menu.MachineMenu;
import io.github.neworangecatfish.btcf.machine.menu.MachineMenuKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Item storage shared by the three machines that have a screen. */
public abstract class MachineBlockEntity extends RandomizableContainerBlockEntity {
    private final MachineMenuKind kind;
    private NonNullList<ItemStack> items;

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, MachineMenuKind kind) {
        super(type, pos, state);
        this.kind = kind;
        this.items = NonNullList.withSize(kind.size, ItemStack.EMPTY);
    }

    public MachineMenuKind kind() {
        return kind;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> list) {
        this.items = list;
    }

    /** Vanilla asks whether the world holds this very object; under Create it holds the host that carries it. */
    @Override
    public boolean stillValid(Player player) {
        BlockEntity there = level == null ? null : level.getBlockEntity(worldPosition);
        return BlockEntityHost.unwrap(there, MachineBlockEntity.class) == this && player.distanceToSqr(
                worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override
    public int getContainerSize() {
        return kind.size;
    }

    /** Container wide limit. The hopper filter slot is limited to 1 in the menu slot and in {@link #canPlaceItem}. */
    @Override
    public int getMaxStackSize() {
        return kind == MachineMenuKind.MILLSTONE ? 1 : 64;
    }

    /** What a player may put into a slot by hand (automation uses {@link #canPlaceItem}). */
    public boolean mayPlaceByPlayer(int slot, ItemStack stack) {
        return true;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.btcf." + kind.id);
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inv) {
        return MachineMenu.create(kind, id, inv, this);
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
        items = NonNullList.withSize(kind.size, ItemStack.EMPTY);
        if (!tryLoadLootTable(tag)) {
            ContainerHelper.loadAllItems(tag, items);
        }
    }

    /** Adds as much of {@code stack} as fits into slots first..last. Returns what is left. */
    public ItemStack insertRange(ItemStack stack, int first, int last) {
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            for (int i = first; i <= last && !stack.isEmpty(); i++) {
                ItemStack in = getItem(i);
                if (pass == 0 && !in.isEmpty() && ItemStack.isSameItemSameTags(in, stack)) {
                    int move = Math.min(stack.getCount(), in.getMaxStackSize() - in.getCount());
                    if (move > 0) {
                        in.grow(move);
                        stack.shrink(move);
                        setChanged();
                    }
                } else if (pass == 1 && in.isEmpty()) {
                    setItem(i, stack.copy());
                    stack = ItemStack.EMPTY;
                }
            }
        }
        return stack;
    }

    /** How many of {@code stack} fit into slots first..last. */
    public int roomFor(ItemStack stack, int first, int last) {
        int room = 0;
        for (int i = first; i <= last; i++) {
            ItemStack in = getItem(i);
            if (in.isEmpty()) {
                room += stack.getMaxStackSize();
            } else if (ItemStack.isSameItemSameTags(in, stack)) {
                room += in.getMaxStackSize() - in.getCount();
            }
        }
        return room;
    }
}
