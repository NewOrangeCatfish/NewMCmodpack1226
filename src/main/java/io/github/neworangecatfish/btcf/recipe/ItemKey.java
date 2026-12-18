package io.github.neworangecatfish.btcf.recipe;

import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** What kind of item a stack is (item plus NBT), used to count items in a container. */
public record ItemKey(Item item, @Nullable CompoundTag tag) {
    public static ItemKey of(ItemStack stack) {
        return new ItemKey(stack.getItem(), stack.getTag() == null ? null : stack.getTag().copy());
    }

    public ItemStack asStack(int count) {
        ItemStack s = new ItemStack(item, count);
        if (tag != null) {
            s.setTag(tag.copy());
        }
        return s;
    }
}
