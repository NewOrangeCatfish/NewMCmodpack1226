package io.github.neworangecatfish.btcf.machine;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Which items a hopper filter lets into the hopper (BTW Filtering and HopperTileEntity.canCurrentFilterProcessItem, read).
 * Each filter block belongs to one category, and the category is a size class of items:
 * <ul>
 * <li>soul sand: soul items, wicker pane: powders, slats pane: thin things, grate pane: small things,
 * trapdoors: narrow things, metal bars: stackable items, ladders: any item that is not a block item;</li>
 * <li>the classes nest: powder is inside thin and small, small is inside narrow, thin and narrow are inside stackable,
 * stackable is inside items. Besides the listed members every item that is not a block item and stacks is "stackable", and
 * every item that is not a block item is an "item" (except heads, tag {@code btcf:filtered_as_blocks}).</li>
 * </ul>
 * A filter that is not in the list lets everything through. The lists are the item tags written by
 * {@code tools/gen_hopper_filters.py}; a datapack can change them.
 */
public final class HopperFilters {
    private HopperFilters() {}

    public static final TagKey<Item> FILTERS = tag("hopper_filters");
    public static final TagKey<Item> SOUL = tag("hopper_filters/soul");
    public static final TagKey<Item> POWDERY = tag("hopper_filters/powdery");
    public static final TagKey<Item> THIN = tag("hopper_filters/thin");
    public static final TagKey<Item> SMALL = tag("hopper_filters/small");
    public static final TagKey<Item> NARROW = tag("hopper_filters/narrow");
    public static final TagKey<Item> STACKABLE = tag("hopper_filters/stackable");
    public static final TagKey<Item> ITEMS = tag("hopper_filters/items");

    public static final TagKey<Item> AS_POWDER = tag("filtered_as_powder");
    public static final TagKey<Item> AS_THIN = tag("filtered_as_thin");
    public static final TagKey<Item> AS_SMALL = tag("filtered_as_small");
    public static final TagKey<Item> AS_NARROW = tag("filtered_as_narrow");
    public static final TagKey<Item> AS_STACKABLE = tag("filtered_as_stackable");
    public static final TagKey<Item> AS_ITEMS = tag("filtered_as_items");
    public static final TagKey<Item> AS_BLOCKS = tag("filtered_as_blocks");
    public static final TagKey<Item> SOUL_ITEMS = tag("soul_items");

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, new ResourceLocation(BtcfInfo.MOD_ID, path));
    }

    /** Categories, in BTW's order (the last category that contains the filter wins). */
    public enum Category { SOUL, POWDERY, THIN, SMALL, NARROW, STACKABLE, ITEMS }

    /** Whether the stack may go in a hopper filter slot (BTW SlotHopperFilter). */
    public static boolean isFilter(ItemStack stack) {
        return stack.is(FILTERS);
    }

    /** The category of a filter item, or null if it is not a listed filter. */
    public static Category categoryOf(ItemStack filter) {
        Category found = null;
        if (filter.is(SOUL)) found = Category.SOUL;
        if (filter.is(POWDERY)) found = Category.POWDERY;
        if (filter.is(THIN)) found = Category.THIN;
        if (filter.is(SMALL)) found = Category.SMALL;
        if (filter.is(NARROW)) found = Category.NARROW;
        if (filter.is(STACKABLE)) found = Category.STACKABLE;
        if (filter.is(ITEMS)) found = Category.ITEMS;
        return found;
    }

    /** True if the hopper holding {@code filter} (may be empty) takes {@code stack} in. */
    public static boolean canProcess(ItemStack filter, ItemStack stack) {
        if (filter.isEmpty()) {
            return true;
        }
        Category c = categoryOf(filter);
        return c == null || in(c, stack);
    }

    public static boolean in(Category c, ItemStack s) {
        return switch (c) {
            case SOUL -> s.is(SOUL_ITEMS);
            case POWDERY -> powder(s);
            case THIN -> thin(s);
            case SMALL -> small(s);
            case NARROW -> narrow(s);
            case STACKABLE -> stackable(s);
            case ITEMS -> anyItem(s);
        };
    }

    private static boolean powder(ItemStack s) {
        return s.is(AS_POWDER);
    }

    private static boolean thin(ItemStack s) {
        return s.is(AS_THIN) || powder(s);
    }

    private static boolean small(ItemStack s) {
        return s.is(AS_SMALL) || powder(s);
    }

    private static boolean narrow(ItemStack s) {
        return s.is(AS_NARROW) || small(s);
    }

    private static boolean notBlockItem(ItemStack s) {
        return !(s.getItem() instanceof BlockItem) && !s.is(AS_BLOCKS);
    }

    private static boolean stackable(ItemStack s) {
        return s.is(AS_STACKABLE) || thin(s) || narrow(s) || (notBlockItem(s) && s.getMaxStackSize() > 1);
    }

    private static boolean anyItem(ItemStack s) {
        return s.is(AS_ITEMS) || stackable(s) || notBlockItem(s);
    }
}
