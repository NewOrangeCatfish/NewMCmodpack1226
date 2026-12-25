package io.github.neworangecatfish.btcf.nightmare;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The Steel Locker's screen: nineteen by seven slots above the player's inventory (the source's layout). */
public class SteelLockerMenu extends AbstractContainerMenu {
    public static final int COLUMNS = 19;
    public static final int ROWS = 7;
    public static final int WIDTH = 16 + COLUMNS * 18;
    public static final int HEIGHT = 238;
    private static final int PLAYER_X = 98;
    private static final int PLAYER_Y = 156;

    private final Container locker;

    /** Client side: the server fills the slots. */
    public SteelLockerMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(NightmareChestBlockEntity.LOCKER_SIZE));
    }

    public SteelLockerMenu(int id, Inventory inventory, Container locker) {
        super(NightmareBlocks.STEEL_LOCKER_MENU.get(), id);
        checkContainerSize(locker, COLUMNS * ROWS);
        this.locker = locker;
        locker.startOpen(inventory.player);
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLUMNS; col++) {
                addSlot(new Slot(locker, row * COLUMNS + col, 8 + col * 18, 18 + row * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, PLAYER_X + col * 18, PLAYER_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, PLAYER_X + col * 18, PLAYER_Y + 58));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return locker.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int own = COLUMNS * ROWS;
        if (index < own ? !moveItemStackTo(stack, own, slots.size(), true) : !moveItemStackTo(stack, 0, own, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        locker.stopOpen(player);
    }
}
