package io.github.neworangecatfish.btcf.guide;

import com.mojang.datafixers.util.Pair;
import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The guide slot: takes one instruction book (tag {@code btcf:guide_books}) and shows a book outline while empty. */
public final class GuideSlot extends Slot {
    /** Position relative to the left top corner of the inventory screen: just left of the panel, level with the armor slots. */
    public static final int X = -22;
    public static final int Y = 8;
    /** The drawn tab, relative to the same corner: from (X-6, Y-5) to (X+25, Y+23). A click on it belongs to the screen, not to "outside". */
    public static final int TAB_LEFT = X - 6;
    public static final int TAB_TOP = Y - 5;
    public static final int TAB_RIGHT = X + 25;
    public static final int TAB_BOTTOM = Y + 23;
    public static final ResourceLocation EMPTY_ICON = new ResourceLocation(BtcfInfo.MOD_ID, "item/empty_guide_slot");

    /** True when a point (relative to the left top corner of the inventory screen) is on the guide tab. */
    public static boolean overTab(double relX, double relY) {
        return relX >= TAB_LEFT && relX < TAB_RIGHT && relY >= TAB_TOP && relY < TAB_BOTTOM;
    }

    public GuideSlot(Container container) {
        super(container, 0, X, Y);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return GuideRules.isGuideBook(stack);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
        return Pair.of(InventoryMenu.BLOCK_ATLAS, EMPTY_ICON);
    }
}
