package io.github.neworangecatfish.btcf.nightmare;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Iron Knitting Needles (Nightmare Mode 1.1.6, MIT): 64 uses, a stack of one, and a craft that uses them takes one use
 * (the source's isDamagedInCrafting). The craft hands back the needles with one more point of damage; the last use breaks them.
 */
public class KnittingNeedlesItem extends Item {
    public static final int USES = 64;

    public KnittingNeedlesItem(Item.Properties props) {
        super(props.stacksTo(1).durability(USES));
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        ItemStack next = stack.copy();
        next.setCount(1);
        next.setDamageValue(stack.getDamageValue() + 1);
        if (next.getDamageValue() >= USES) {
            return ItemStack.EMPTY; // broke (the source plays random.break; the crafting grid has no player to hear it here)
        }
        return next;
    }

    @Override
    public boolean isRepairable(ItemStack stack) {
        return false;
    }
}
