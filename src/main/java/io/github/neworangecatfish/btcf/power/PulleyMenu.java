package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

/** The pulley GUI: 4 rope slots and the player inventory. */
public class PulleyMenu extends AbstractContainerMenu {
    private final ContainerLevelAccess access;
    private int powered;

    /** Client side: the handler is filled by the server through slot syncing. */
    public PulleyMenu(int id, Inventory inv, BlockPos pos) {
        this(id, inv, new ItemStackHandler(PulleyBlockEntity.SLOTS) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return PulleyBlockEntity.isRope(stack);
            }
        }, ContainerLevelAccess.create(inv.player.level(), pos));
    }

    public PulleyMenu(int id, Inventory inv, IItemHandler handler, ContainerLevelAccess access) {
        super(PowerRegistry.PULLEY_MENU.get(), id);
        this.access = access;
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return access.evaluate((level, pos) -> MechPower.isPowered(level, pos, level.getBlockState(pos)) ? 1 : 0).orElse(powered);
            }

            @Override
            public void set(int value) {
                powered = value;
            }
        });
        for (int i = 0; i < PulleyBlockEntity.SLOTS; i++) addSlot(new SlotItemHandler(handler, i, 71 + i % 2 * 18, 43 + i / 2 * 18));
        for (int y = 0; y < 3; y++) for (int x = 0; x < 9; x++) addSlot(new Slot(inv, x + y * 9 + 9, 8 + x * 18, 93 + y * 18));
        for (int x = 0; x < 9; x++) addSlot(new Slot(inv, x, 8 + x * 18, 151));
    }

    /** For the screen: the gear lights up while the pulley has mechanical power. */
    public boolean powered() {
        return powered != 0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            int n = PulleyBlockEntity.SLOTS;
            if (index < n) {
                if (!moveItemStackTo(stack, n, slots.size(), true)) return ItemStack.EMPTY;
            } else if (!moveItemStackTo(stack, 0, n, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        }
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, PowerRegistry.PULLEY.get());
    }
}
