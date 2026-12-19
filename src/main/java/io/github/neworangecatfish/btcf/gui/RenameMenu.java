package io.github.neworangecatfish.btcf.gui;

import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * BTW ItemRenameContainer (read): the name tag renames the item. Slot 0 holds the item, slot 1 the name tag, slot 2 the result;
 * taking the result uses up both inputs. No experience is charged (BTW's result only checks that the name changes). Writing a
 * name on a name tag itself needs slot 1 empty. Layout is the vanilla anvil picture (27, 47), (76, 47), (134, 47).
 */
public class RenameMenu extends AbstractContainerMenu {
    public static final int MAX_NAME = 40;
    private final Container input = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            slotsChanged(this);
        }
    };
    private final ResultContainer result = new ResultContainer();
    private String name = "";

    public RenameMenu(int id, Inventory inv) {
        super(GuiRegistry.RENAME_MENU.get(), id);
        addSlot(new Slot(input, 0, 27, 47));
        addSlot(new Slot(input, 1, 76, 47));
        addSlot(new Slot(result, 2, 134, 47) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return hasItem();
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                input.setItem(0, ItemStack.EMPTY);
                input.setItem(1, ItemStack.EMPTY);
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inv, col, 8 + col * 18, 142));
        }
    }

    public Container inputs() {
        return input;
    }

    /** The name written in the text field (server and client). */
    public boolean setName(String text) {
        String clean = text == null ? "" : text.length() > MAX_NAME ? text.substring(0, MAX_NAME) : text;
        if (clean.equals(name)) {
            return false;
        }
        name = clean;
        updateResult();
        return true;
    }

    public String name() {
        return name;
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (container == input) {
            updateResult();
        }
    }

    /** BTW updateRepairOutput without the repair branches (they never produce a result): only a changed name does. */
    public static ItemStack renamed(ItemStack first, ItemStack second, String name) {
        if (first.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack out = first.copy();
        boolean blank = name == null || name.isBlank();
        boolean changed = false;
        if (second.is(Items.NAME_TAG) && !first.is(Items.NAME_TAG)) {
            changed = rename(out, first, name, blank);
        } else if (second.isEmpty() && first.is(Items.NAME_TAG)) {
            changed = rename(out, first, name, blank);
        }
        return changed ? out : ItemStack.EMPTY;
    }

    private static boolean rename(ItemStack out, ItemStack first, String name, boolean blank) {
        if (blank) {
            if (first.hasCustomHoverName()) {
                out.resetHoverName();
                return true;
            }
            return false;
        }
        if (!name.equals(first.hasCustomHoverName() ? first.getHoverName().getString() : null)) {
            out.setHoverName(Component.literal(name));
            return true;
        }
        return false;
    }

    private void updateResult() {
        result.setItem(0, renamed(input.getItem(0), input.getItem(1), name));
        broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack moved = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            moved = stack.copy();
            if (index == 2) {
                if (!moveItemStackTo(stack, 3, 39, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(stack, moved);
            } else if (index < 2) {
                if (!moveItemStackTo(stack, 3, 39, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!moveItemStackTo(stack, 0, 2, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (stack.getCount() == moved.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, stack);
        }
        return moved;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) {
            for (int i = 0; i < 2; i++) {
                ItemStack stack = input.removeItemNoUpdate(i);
                if (!stack.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(stack);
                }
            }
        }
    }
}
