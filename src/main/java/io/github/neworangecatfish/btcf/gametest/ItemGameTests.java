package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.item.ProgressiveCraftingItem;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** BTW item behaviours that run headless: progressive crafting (bone carving, web untangling, sinew, wicker, knitting). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ItemGameTests {
    private static final String ARENA = "power_arena";

    private static Item item(String id) {
        Item i = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id.contains(":") ? id : "btcf:" + id));
        if (i == null) throw new IllegalStateException(id + " not registered");
        return i;
    }

    /** Holds use for as many ticks as it takes; returns the number of progress steps (every 4 ticks) used. */
    private static int holdUntilDone(Player p, ItemStack held, int maxSteps) {
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        p.startUsingItem(InteractionHand.MAIN_HAND);
        int steps = 0;
        for (int tick = 0; tick < maxSteps * 4 && p.getItemInHand(InteractionHand.MAIN_HAND).getItem() == held.getItem(); tick++) {
            int remaining = 72000 - tick;
            if (remaining % 4 == 0) steps++;
            held.getItem().onUseTick(p.level(), p, p.getItemInHand(InteractionHand.MAIN_HAND), remaining);
        }
        return steps;
    }

    private static void check(GameTestHelper h, String tool, String result, int startDamage) {
        Player p = h.makeMockPlayer();
        ItemStack held = new ItemStack(item(tool));
        held.setDamageValue(startDamage);
        int steps = holdUntilDone(p, held, 2000);
        ItemStack now = p.getItemInHand(InteractionHand.MAIN_HAND);
        int extra = 0; // the default difficulty mode has no extra progress
        h.assertTrue(now.getItem() == item(result), tool + " turns into " + result + ", got " + now);
        h.assertTrue(steps == ProgressiveCraftingItem.stepsToFinish(startDamage, extra),
                tool + " took " + steps + " steps, expected " + ProgressiveCraftingItem.stepsToFinish(startDamage, extra));
    }

    @GameTest(batch = "items", template = ARENA)
    public static void boneCarvingBecomesAFishHook(GameTestHelper h) {
        check(h, "bone_carving", "bone_fish_hook", 599);
        h.succeed();
    }

    @GameTest(batch = "items", template = ARENA)
    public static void webUntanglingBecomesString(GameTestHelper h) {
        check(h, "web_untangling", "minecraft:string", 599);
        h.succeed();
    }

    @GameTest(batch = "items", template = ARENA)
    public static void sinewExtractingBecomesSinew(GameTestHelper h) {
        check(h, "sinew_extracting_beef", "sinew", 599);
        check(h, "sinew_extracting_wolf", "sinew", 599);
        h.succeed();
    }

    @GameTest(batch = "items", template = ARENA)
    public static void wickerWeavingIsHalfAsLong(GameTestHelper h) {
        check(h, "wicker_weaving", "wicker_pane", 299);
        h.succeed();
    }

    /** Knitting hands out the closest knit wool and leaves the needles; a red colour gives red knit wool. */
    @GameTest(batch = "items", template = ARENA)
    public static void knittingGivesKnitWoolAndNeedles(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        ItemStack held = new ItemStack(item("knitting"));
        held.setDamageValue(599);
        held.getOrCreateTagElement("display").putInt("color", io.github.neworangecatfish.btcf.recipe.logic.WoolColors.RGB[1]); // red wool
        holdUntilDone(p, held, 2000);
        h.assertTrue(p.getItemInHand(InteractionHand.MAIN_HAND).getItem() == item("knitting_needles"), "needles are left in hand");
        boolean wool = false;
        for (ItemStack s : p.getInventory().items) wool |= s.getItem() == item("red_knit_wool");
        h.assertTrue(wool, "red knit wool is in the inventory");
        h.succeed();
    }

    /** Dung on a sheep startles it and is kept; on a cow nothing happens. */
    @GameTest(batch = "items", template = ARENA)
    public static void dungStartlesSheepOnly(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        ItemStack dung = new ItemStack(item("dung"), 3);
        var sheep = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.SHEEP, new net.minecraft.core.BlockPos(2, 1, 2));
        var cow = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.COW, new net.minecraft.core.BlockPos(4, 1, 2));
        h.assertTrue(dung.getItem().interactLivingEntity(dung, p, sheep, InteractionHand.MAIN_HAND).consumesAction(), "dung works on a sheep");
        h.assertTrue(!dung.getItem().interactLivingEntity(dung, p, cow, InteractionHand.MAIN_HAND).consumesAction(), "dung does nothing to a cow");
        h.assertTrue(dung.getCount() == 3, "dung is not used up");
        h.assertTrue(sheep.getHealth() == sheep.getMaxHealth(), "a hit of 0 does no damage");
        h.succeed();
    }
}
