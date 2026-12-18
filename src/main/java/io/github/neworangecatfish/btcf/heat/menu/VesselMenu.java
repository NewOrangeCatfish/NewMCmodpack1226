package io.github.neworangecatfish.btcf.heat.menu;

import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 27 slot menu of a cooking vessel (3 rows, like a chest). Slots 0 to 8 are the input row, 9 to 26 hold outputs. */
public class VesselMenu extends AbstractContainerMenu {
    public static final int ROWS = 3;
    private final Container container;

    public VesselMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(ROWS * 9));
    }

    public VesselMenu(int id, Inventory inv, Container container) {
        super(HeatRegistry.VESSEL_MENU.get(), id);
        checkContainerSize(container, ROWS * 9);
        this.container = container;
        container.startOpen(inv.player);
        for (int r = 0; r < ROWS; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(container, c + r * 9, 8 + c * 18, 18 + r * 18));
        int y = (ROWS - 4) * 18;
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 103 + r * 18 + y));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 161 + y));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            int n = ROWS * 9;
            if (index < n) {
                if (!moveItemStackTo(stack, n, slots.size(), true)) return ItemStack.EMPTY;
            } else if (!moveItemStackTo(stack, 0, n, false)) {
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
