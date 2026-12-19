package io.github.neworangecatfish.btcf.extras;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** BTW MouldItem: a crafting ingredient that is not consumed (isConsumedInCrafting is false), so it stays in the grid as the remainder. */
public class MouldItem extends Item {
    public MouldItem(Properties props) {
        super(props);
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        return stack.copyWithCount(1);
    }
}
