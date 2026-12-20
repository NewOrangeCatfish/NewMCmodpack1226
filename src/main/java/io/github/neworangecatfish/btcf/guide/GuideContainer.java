package io.github.neworangecatfish.btcf.guide;

import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * A one-slot container that reads and writes the guide book in the player's {@link BtcfPlayerData}. The slot of the inventory
 * screen sits on it. Because the book lives in the capability and not in the inventory, dying does not drop it and the capability
 * clone keeps it. The player data is looked up on every call (a player's capabilities do not exist yet while its inventory menu
 * is being built).
 */
public final class GuideContainer implements Container {
    private final Player player;

    public GuideContainer(Player player) {
        this.player = player;
    }

    private BtcfPlayerData data() {
        return BtcfPlayerData.get(player);
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return getItem(0).isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        BtcfPlayerData d = data();
        return d == null || slot != 0 ? ItemStack.EMPTY : d.guideBook;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        BtcfPlayerData d = data();
        if (d == null || slot != 0 || d.guideBook.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack out = d.guideBook.split(amount);
        if (d.guideBook.isEmpty()) {
            d.guideBook = ItemStack.EMPTY;
        }
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        BtcfPlayerData d = data();
        if (d == null || slot != 0) {
            return ItemStack.EMPTY;
        }
        ItemStack out = d.guideBook;
        d.guideBook = ItemStack.EMPTY;
        return out;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        BtcfPlayerData d = data();
        if (d != null && slot == 0) {
            d.guideBook = stack.isEmpty() ? ItemStack.EMPTY : stack;
        }
    }

    @Override
    public void setChanged() {}

    @Override
    public boolean stillValid(Player p) {
        return true;
    }

    @Override
    public void clearContent() {
        setItem(0, ItemStack.EMPTY);
    }
}
