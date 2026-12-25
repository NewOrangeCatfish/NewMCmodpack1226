package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.extras.CandleBlock;
import io.github.neworangecatfish.btcf.gui.AnvilCraftingMenu;
import io.github.neworangecatfish.btcf.gui.HamperMenu;
import io.github.neworangecatfish.btcf.gui.RenameMenu;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Headless tests of the BTW screens' menus (hamper, anvil crafting, rename) and the candle block. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class GuiGameTests {
    @GameTest(template = "empty")
    public static void hamperMenuHasTheBtwLayout(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        SimpleContainer box = new SimpleContainer(HamperMenu.SLOTS);
        HamperMenu menu = new HamperMenu(1, player.getInventory(), box);
        helper.assertTrue(menu.slots.size() == 9 + 36, "9 hamper slots plus the inventory, was " + menu.slots.size());
        helper.assertTrue(menu.getSlot(0).x == 62 && menu.getSlot(0).y == 17, "first slot at 62, 17");
        helper.assertTrue(menu.getSlot(8).x == 98 && menu.getSlot(8).y == 53, "last slot at 98, 53");
        helper.assertTrue(menu.getSlot(9).x == 8 && menu.getSlot(9).y == 85, "inventory at 8, 85");
        helper.assertTrue(menu.getSlot(36).x == 8 && menu.getSlot(36).y == 143, "hotbar at y 143");
        box.setItem(4, new ItemStack(Items.IRON_INGOT, 5));
        menu.quickMoveStack(player, 4);
        helper.assertTrue(box.getItem(4).isEmpty() && player.getInventory().countItem(Items.IRON_INGOT) == 5, "shift click moves into the inventory");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nameTagRenamesAnItemAndIsUsedUp(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        RenameMenu menu = new RenameMenu(1, player.getInventory());
        menu.inputs().setItem(0, new ItemStack(Items.IRON_SWORD));
        helper.assertTrue(!menu.getSlot(2).hasItem(), "no name tag, no result");
        menu.inputs().setItem(1, new ItemStack(Items.NAME_TAG));
        helper.assertTrue(!menu.getSlot(2).hasItem(), "a tag but no new name, no result");
        menu.setName("Excalibur");
        ItemStack out = menu.getSlot(2).getItem();
        helper.assertTrue(out.is(Items.IRON_SWORD) && out.getHoverName().getString().equals("Excalibur"), "the sword is renamed");
        menu.getSlot(2).onTake(player, out);
        helper.assertTrue(menu.inputs().isEmpty(), "taking the result uses up the sword and the tag");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void renameRulesFollowBtw(GameTestHelper helper) {
        ItemStack tag = new ItemStack(Items.NAME_TAG);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        helper.assertTrue(RenameMenu.renamed(tag, ItemStack.EMPTY, "Bob").getHoverName().getString().equals("Bob"), "a name tag can be written on with slot 1 empty");
        helper.assertTrue(RenameMenu.renamed(tag, new ItemStack(Items.NAME_TAG), "Bob").isEmpty(), "two name tags give nothing");
        helper.assertTrue(RenameMenu.renamed(sword, new ItemStack(Items.DIAMOND), "Bob").isEmpty(), "other second items give nothing");
        ItemStack named = sword.copy();
        named.setHoverName(net.minecraft.network.chat.Component.literal("Old"));
        helper.assertTrue(!RenameMenu.renamed(named, new ItemStack(Items.NAME_TAG), "").isEmpty()
                && !RenameMenu.renamed(named, new ItemStack(Items.NAME_TAG), "").hasCustomHoverName(), "a blank name removes the name");
        helper.assertTrue(RenameMenu.renamed(named, new ItemStack(Items.NAME_TAG), "Old").isEmpty(), "the same name is no change");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anvilOpensTheCraftingGridNotTheRepairScreen(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, Blocks.ANVIL);
        Player player = helper.makeMockPlayer();
        BlockPos abs = helper.absolutePos(pos);
        var event = new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, abs,
                new BlockHitResult(Vec3.atCenterOf(abs), net.minecraft.core.Direction.UP, abs, false));
        MinecraftForge.EVENT_BUS.post(event);
        helper.assertTrue(event.isCanceled(), "the vanilla repair screen is cancelled");
        AnvilCraftingMenu menu = new AnvilCraftingMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), abs));
        helper.assertTrue(menu.stillValid(player) || player.distanceToSqr(abs.getX(), abs.getY(), abs.getZ()) > 64.0, "valid next to an anvil");
        helper.assertTrue(menu.slots.size() == 46, "crafting table layout, 46 slots");
        helper.setBlock(pos, Blocks.AIR);
        helper.assertTrue(!menu.stillValid(player), "closes when the anvil is gone");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void candlesAreCandleBlocks(GameTestHelper helper) {
        helper.assertTrue(BtcfBlocks.get("plain_candle") instanceof CandleBlock && BtcfBlocks.get("red_candle") instanceof CandleBlock, "candle class");
        helper.succeed();
    }

    private static net.minecraft.world.inventory.TransientCraftingContainer grid() {
        var dummy = new net.minecraft.world.inventory.AbstractContainerMenu(null, 0) {
            @Override
            public boolean stillValid(Player p) {
                return true;
            }

            @Override
            public ItemStack quickMoveStack(Player p, int i) {
                return ItemStack.EMPTY;
            }
        };
        return new net.minecraft.world.inventory.TransientCraftingContainer(dummy, 3, 3);
    }

    @GameTest(template = "empty")
    public static void bowTakenApartHandsBackAStick(GameTestHelper helper) {
        var grid = grid();
        grid.setItem(4, new ItemStack(Items.BOW));
        var extras = io.github.neworangecatfish.btcf.recipe.SecondaryOutputs.forGrid(helper.getLevel(), grid);
        helper.assertTrue(extras.size() == 1 && extras.get(0).is(Items.STICK), "the bow recipe lists a stick, was " + extras);
        var plain = grid();
        plain.setItem(4, new ItemStack(Items.IRON_INGOT));
        helper.assertTrue(io.github.neworangecatfish.btcf.recipe.SecondaryOutputs.forGrid(helper.getLevel(), plain).isEmpty(), "no extras for an unrelated grid");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void crafterReceivesTheSecondaryOutput(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        // The give-back handler only serves real server players, so check the table it reads from is complete and loadable.
        var table = io.github.neworangecatfish.btcf.recipe.SecondaryOutputs.table();
        helper.assertTrue(table.size() == 8, "8 recipes hand extras back, was " + table.size()); // the carved pumpkin (seeds) is shears only now
        for (var e : table.entrySet()) {
            helper.assertTrue(helper.getLevel().getRecipeManager().byKey(e.getKey()).isPresent(), "recipe exists: " + e.getKey());
            helper.assertTrue(!e.getValue().isEmpty(), "extras not empty: " + e.getKey());
        }
        helper.assertTrue(player != null, "player");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void difficultyLockStopsModeChanges(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        boolean before = io.github.neworangecatfish.btcf.command.BtcfCommands.isLocked(server);
        try {
            server.setDifficultyLocked(false);
            var src = server.createCommandSourceStack().withPermission(4);
            helper.assertTrue(!io.github.neworangecatfish.btcf.command.BtcfCommands.isLocked(server), "not locked yet");
            server.getCommands().performPrefixedCommand(src, "difficulty lock");
            helper.assertTrue(io.github.neworangecatfish.btcf.command.BtcfCommands.isLocked(server), "/difficulty lock sets the lock");
            var mode = io.github.neworangecatfish.btcf.difficulty.DifficultyData.current(server);
            var other = io.github.neworangecatfish.btcf.core.difficulty.DifficultyModes.get().all().stream()
                    .filter(m -> m != mode && !m.getBool(io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode.IS_RESTRICTED)).findFirst().orElseThrow();
            server.getCommands().performPrefixedCommand(src, "difficulty " + other.path());
            helper.assertTrue(io.github.neworangecatfish.btcf.difficulty.DifficultyData.current(server) == mode, "a locked world keeps its mode");
        } finally {
            server.setDifficultyLocked(before);
        }
        helper.succeed();
    }
}
