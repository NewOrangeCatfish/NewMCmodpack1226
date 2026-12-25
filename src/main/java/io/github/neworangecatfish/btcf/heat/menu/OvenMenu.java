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

/** Brick oven menu: input, fuel and output slots, plus four synced numbers (fuel reserve, lit, progress, total). */
public class OvenMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public OvenMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(3), new SimpleContainerData(4));
    }

    public OvenMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(HeatRegistry.OVEN_MENU.get(), id);
        checkContainerSize(container, 3);
        checkContainerDataCount(data, 4);
        this.container = container;
        this.data = data;
        addSlot(new Slot(container, 0, 56, 17));
        addSlot(new Slot(container, 1, 56, 53) {
            @Override public boolean mayPlace(ItemStack s) { return io.github.neworangecatfish.btcf.heat.entity.OvenBlockEntity.acceptsAsFuel(s); }
        });
        addSlot(new Slot(container, 2, 116, 35) {
            @Override public boolean mayPlace(ItemStack s) { return false; }
        });
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 142));
        addDataSlots(data);
    }

    public int fuel() { return data.get(0); }
    public boolean lit() { return data.get(1) != 0; }
    public int progress() { return data.get(2); }
    public int total() { return data.get(3); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            if (index < 3) {
                if (!moveItemStackTo(stack, 3, slots.size(), true)) return ItemStack.EMPTY;
            } else if (!moveItemStackTo(stack, 0, 2, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) { return container.stillValid(player); }
}
