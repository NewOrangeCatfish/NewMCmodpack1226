package io.github.neworangecatfish.btcf.machine.menu;

import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.entity.BlockDispenserBlockEntity;
import io.github.neworangecatfish.btcf.machine.entity.MachineBlockEntity;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** One menu class for millstone, hopper and block dispenser: slots in a 9 column grid over the player inventory. */
public class MachineMenu extends AbstractContainerMenu {
    private final MachineMenuKind kind;
    private final Container container;
    private int nextSlot;

    /** Client side constructor (called by the menu type). */
    public MachineMenu(MenuType<?> type, int id, Inventory inv, MachineMenuKind kind) {
        this(type, id, inv, new SimpleContainer(kind.size), kind);
    }

    public MachineMenu(MenuType<?> type, int id, Inventory inv, Container container, MachineMenuKind kind) {
        super(type, id);
        checkContainerSize(container, kind.size);
        this.kind = kind;
        this.container = container;
        container.startOpen(inv.player);
        if (kind == MachineMenuKind.BLOCK_DISPENSER) {
            // BTW BlockDispenserContainer property 0: the screen marks the slot that goes out next
            addDataSlot(new DataSlot() {
                @Override
                public int get() {
                    return nextSlot();
                }

                @Override
                public void set(int value) {
                    nextSlot = value;
                }
            });
        }
        int[] shown = kind.displayed();
        for (int d = 0; d < shown.length; d++) {
            addSlot(new MachineSlot(container, shown[d], kind.slotX(d), kind.slotY(d), kind.slotLimit.applyAsInt(shown[d])));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, kind.inventoryY() + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inv, col, 8 + col * 18, kind.hotbarY()));
        }
    }

    public MachineMenuKind kind() {
        return kind;
    }

    /** The dispenser's next slot to go out (0 when it is empty); on the client, what the server last sent. */
    public int nextSlot() {
        if (container instanceof BlockDispenserBlockEntity dispenser) {
            return Math.max(dispenser.pickSlot(), 0);
        }
        return nextSlot;
    }

    public Container container() {
        return container;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack moved = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            moved = stack.copy();
            if (index < kind.displayedCount()) {
                if (!moveItemStackTo(stack, kind.displayedCount(), slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!moveItemStackTo(stack, 0, firstFilterSlot(), false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return moved;
    }

    /** Shift-click never fills the hopper filter slot (the last shown one). */
    private int firstFilterSlot() {
        return kind.filterMenuIndex() >= 0 ? kind.filterMenuIndex() : kind.displayedCount();
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        container.stopOpen(player);
    }

    /** Slot with a fixed stack limit and the machine's own rule for what a player may put in. */
    static class MachineSlot extends Slot {
        private final int limit;

        MachineSlot(Container container, int index, int x, int y, int limit) {
            super(container, index, x, y);
            this.limit = limit;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (container instanceof MachineBlockEntity machine) {
                return machine.mayPlaceByPlayer(getContainerSlot(), stack);
            }
            return true;
        }

        @Override
        public int getMaxStackSize() {
            return limit;
        }
    }

    public static MachineMenu create(MachineMenuKind kind, int id, Inventory inv, Container container) {
        return new MachineMenu(MachineRegistry.menuType(kind), id, inv, container, kind);
    }
}
