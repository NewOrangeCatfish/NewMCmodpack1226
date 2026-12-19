package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.machine.HopperFilters;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The hopper filter size classes (BTW Filtering), read from the item tags the datapack carries. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class HopperFilterGameTests {
    private static ItemStack s(Item item) {
        return new ItemStack(item);
    }

    private static boolean passes(Item filter, Item item) {
        return HopperFilters.canProcess(s(filter), s(item));
    }

    @GameTest(template = "arena")
    public static void everyFilterBlockIsAFilterAndHasItsCategory(GameTestHelper h) {
        h.assertTrue(HopperFilters.categoryOf(s(Items.SOUL_SAND)) == HopperFilters.Category.SOUL, "soul sand");
        h.assertTrue(HopperFilters.categoryOf(s(BtcfItems.get("wicker_pane_block"))) == HopperFilters.Category.POWDERY, "wicker pane");
        h.assertTrue(HopperFilters.categoryOf(s(BtcfItems.get("slats_pane"))) == HopperFilters.Category.THIN, "slats pane");
        h.assertTrue(HopperFilters.categoryOf(s(BtcfItems.get("grate_pane"))) == HopperFilters.Category.SMALL, "grate pane");
        h.assertTrue(HopperFilters.categoryOf(s(Items.OAK_TRAPDOOR)) == HopperFilters.Category.NARROW, "trapdoor");
        h.assertTrue(HopperFilters.categoryOf(s(Items.IRON_BARS)) == HopperFilters.Category.STACKABLE, "iron bars");
        h.assertTrue(HopperFilters.categoryOf(s(Items.LADDER)) == HopperFilters.Category.ITEMS, "ladder");
        h.assertTrue(HopperFilters.categoryOf(s(Items.GLASS_PANE)) == null, "a glass pane is no filter");
        h.assertTrue(HopperFilters.isFilter(s(Items.LADDER)) && !HopperFilters.isFilter(s(Items.DIRT)), "the filter slot rule");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void wickerPaneLetsPowdersThrough(GameTestHelper h) {
        Item wicker = BtcfItems.get("wicker_pane_block");
        h.assertTrue(passes(wicker, Items.GRAVEL), "gravel is a powder");
        h.assertTrue(passes(wicker, Items.WHEAT_SEEDS), "seeds are powders");
        h.assertFalse(passes(wicker, Items.DIRT), "dirt is not");
        h.assertFalse(passes(wicker, Items.DIAMOND_PICKAXE), "a pickaxe is not");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void grateAndTrapdoorFiltersTakeSmallAndNarrowThings(GameTestHelper h) {
        Item grate = BtcfItems.get("grate_pane");
        h.assertTrue(passes(grate, Items.FEATHER) && passes(grate, Items.GRAVEL), "small things pass the grate");
        h.assertFalse(passes(grate, Items.STICK), "a stick is too long for the grate");
        h.assertTrue(passes(Items.OAK_TRAPDOOR, Items.STICK) && passes(Items.OAK_TRAPDOOR, Items.FEATHER), "narrow things pass the trapdoor");
        h.assertFalse(passes(Items.OAK_TRAPDOOR, Items.IRON_INGOT), "an ingot is too wide for the trapdoor");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void barsAndLadderFiltersTakeStackableAndAllItems(GameTestHelper h) {
        h.assertTrue(passes(Items.IRON_BARS, Items.IRON_INGOT) && passes(Items.IRON_BARS, Items.STICK), "stackable items pass the bars");
        h.assertFalse(passes(Items.IRON_BARS, Items.DIAMOND_PICKAXE), "a tool does not stack");
        h.assertFalse(passes(Items.IRON_BARS, Items.DIRT), "a block item is no item to the bars");
        h.assertTrue(passes(Items.LADDER, Items.DIAMOND_PICKAXE) && passes(Items.LADDER, Items.IRON_INGOT), "every non-block item passes the ladder");
        h.assertFalse(passes(Items.LADDER, Items.COBBLESTONE), "a block item does not");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void unlistedFilterAndNoFilterTakeEverything(GameTestHelper h) {
        h.assertTrue(HopperFilters.canProcess(ItemStack.EMPTY, s(Items.COBBLESTONE)), "no filter");
        h.assertTrue(HopperFilters.canProcess(s(Items.GLASS_PANE), s(Items.COBBLESTONE)), "an unlisted filter");
        h.succeed();
    }
}
