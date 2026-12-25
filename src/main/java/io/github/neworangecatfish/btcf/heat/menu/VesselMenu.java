package io.github.neworangecatfish.btcf.heat.menu;

import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Cooking vessel menu: a 3x3 grid (slots 0 to 8) at (62, 43), player inventory at (8, 111). The one synced number is
 * the cook progress scaled to 0..1000. Layout numbers are BTW's (CookingVesselContainer).
 */
public class VesselMenu extends AbstractContainerMenu {
    public static final int SIZE = 9;
    private final Container container;
    private final ContainerData data;
    private final boolean crucible;

    public VesselMenu(int id, Inventory inv, boolean crucible) {
        this(id, inv, new SimpleContainer(SIZE), new SimpleContainerData(1), crucible);
    }

    public VesselMenu(int id, Inventory inv, Container container, ContainerData data, boolean crucible) {
        super(HeatRegistry.VESSEL_MENU.get(), id);
        checkContainerSize(container, SIZE);
        checkContainerDataCount(data, 1);
        this.container = container;
        this.data = data;
        this.crucible = crucible;
        container.startOpen(inv.player);
        for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++) addSlot(new Slot(container, c + r * 3, 62 + c * 18, 43 + r * 18));
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 111 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 169));
        addDataSlots(data);
    }

    public boolean isCrucible() { return crucible; }

    /** Cook progress 0..1000. */
    public int cookProgress() { return data.get(0); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            if (index < SIZE) {
                if (!moveItemStackTo(stack, SIZE, slots.size(), true)) return ItemStack.EMPTY;
            } else if (!moveItemStackTo(stack, 0, SIZE, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        }
        return copy;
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
}
