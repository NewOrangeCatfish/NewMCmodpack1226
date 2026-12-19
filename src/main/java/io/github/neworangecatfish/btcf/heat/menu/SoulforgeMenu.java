package io.github.neworangecatfish.btcf.heat.menu;

import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes;
import java.util.Optional;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;

/** Soulforge menu: 4x4 grid (slots 0 to 15), result (slot 16). Recipes come from {@link HeatRecipes#SOULFORGE}. */
public class SoulforgeMenu extends AbstractContainerMenu {
    public static final int W = 4, H = 4;
    public static final int RESULT = 16;
    private final CraftingContainer grid = new TransientCraftingContainer(this, W, H);
    private final ResultContainer result = new ResultContainer();
    private final ContainerLevelAccess access;
    private final Player player;

    public SoulforgeMenu(int id, Inventory inv) {
        this(id, inv, ContainerLevelAccess.NULL);
    }

    public SoulforgeMenu(int id, Inventory inv, ContainerLevelAccess access) {
        super(HeatRegistry.SOULFORGE_MENU.get(), id);
        this.access = access;
        this.player = inv.player;
        addSlot(new ResultSlot(inv.player, grid, result, 0, 136, 44));
        for (int r = 0; r < H; r++) for (int c = 0; c < W; c++) addSlot(new Slot(grid, c + r * W, 23 + c * 18, 17 + r * 18));
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 102 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 160));
        restoreMoulds(inv.player);
    }

    /** Legacy BTW rule: cells that held a mould item get one back when the screen opens, then the mask is cleared. */
    private void restoreMoulds(Player p) {
        if (p.level().isClientSide) return;
        access.execute((level, pos) -> {
            if (level.getBlockEntity(pos) instanceof io.github.neworangecatfish.btcf.heat.entity.SoulforgeBlockEntity be && be.mouldMask() != 0) {
                var mould = io.github.neworangecatfish.btcf.heat.entity.SoulforgeBlockEntity.mouldItem();
                if (mould != net.minecraft.world.item.Items.AIR) {
                    for (int cell = 0; cell < W * H; cell++) if (be.hasMould(cell)) grid.setItem(cell, new ItemStack(mould));
                }
                be.clearMoulds();
            }
        });
    }

    public CraftingContainer grid() { return grid; }
    public ResultContainer resultContainer() { return result; }

    @Override
    public void slotsChanged(net.minecraft.world.Container c) {
        if (c == grid) {
            Optional<ItemStack> r = HeatRecipes.findSoulforge(player.level(), grid.getItems(), W, H);
            result.setItem(0, r.map(ItemStack::copy).orElse(ItemStack.EMPTY));
            broadcastChanges();
        }
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        access.execute((level, pos) -> clearContainer(p, grid));
    }

    @Override
    public boolean stillValid(Player p) {
        return access == ContainerLevelAccess.NULL
                || stillValid(access, p, HeatRegistry.SOULFORGE.get());
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            int gridEnd = 1 + W * H;
            if (index == 0) {
                if (!moveItemStackTo(stack, gridEnd, slots.size(), true)) return ItemStack.EMPTY;
                slot.onQuickCraft(stack, copy);
            } else if (index < gridEnd) {
                if (!moveItemStackTo(stack, gridEnd, slots.size(), false)) return ItemStack.EMPTY;
            } else if (!moveItemStackTo(stack, 1, gridEnd, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
            if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
            slot.onTake(p, stack);
        }
        return copy;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack s, Slot slot) {
        return slot.container != result && super.canTakeItemForPickAll(s, slot);
    }
}
