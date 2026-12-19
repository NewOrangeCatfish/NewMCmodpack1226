package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.automation.AutomationRegistry;
import io.github.neworangecatfish.btcf.automation.LoomBlock;
import io.github.neworangecatfish.btcf.automation.LoomBlockEntity;
import io.github.neworangecatfish.btcf.automation.ScrewPumpBlock;
import io.github.neworangecatfish.btcf.heat.MechPower;
import io.github.neworangecatfish.btcf.power.AxleBlock;
import io.github.neworangecatfish.btcf.power.PowerRegistry;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Headless tests of the loom and the screw pump (arena template, 7x7x7). Machines are ticked by hand. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class AutomationGameTests {
    private static BlockState loom(Direction facing) {
        return BtcfBlocks.get("loom").defaultBlockState().setValue(LoomBlock.FACING, facing);
    }

    private static LoomBlockEntity loomAt(GameTestHelper h, BlockPos rel) {
        return (LoomBlockEntity) h.getBlockEntity(rel);
    }

    private static void tickLoom(GameTestHelper h, BlockPos rel, int times) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(rel);
        for (int i = 0; i < times; i++) {
            BlockState s = level.getBlockState(abs);
            LoomBlockEntity.serverTick(level, abs, s, (LoomBlockEntity) level.getBlockEntity(abs));
        }
    }

    private static void power(GameTestHelper h, BlockPos rel, Boolean on) {
        MechPower.force(h.getLevel(), h.absolutePos(rel), on);
    }

    private static int itemsNear(GameTestHelper h, net.minecraft.world.item.Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(10)).stream()
                .filter(e -> e.getItem().is(item)).mapToInt(e -> e.getItem().getCount()).sum();
    }

    // ---------------------------------------------------------------- loom
    @GameTest(template = "arena")
    public static void loomRowWeavesAfter200Ticks(GameTestHelper h) {
        for (int x = 1; x <= 4; x++) {
            BlockPos p = new BlockPos(x, 2, 3);
            h.setBlock(p, loom(Direction.SOUTH));
            power(h, p, true);
            loomAt(h, p).setItem(0, new ItemStack(Items.SUGAR_CANE));
        }
        // a loom that is not the controller does not count time
        tickLoom(h, new BlockPos(3, 2, 3), 300);
        h.assertTrue(loomAt(h, new BlockPos(1, 2, 3)).progress() == 0, "only the controller works");
        // the controller is the row's west end (lowest x) for a loom that faces north or south
        tickLoom(h, new BlockPos(1, 2, 3), 199);
        h.assertTrue(loomAt(h, new BlockPos(4, 2, 3)).progress() == 175, "progress is shared along the row every 25 ticks (BTW updateConnectedLooms)");
        h.assertTrue(loomAt(h, new BlockPos(2, 2, 3)).isProcessing(), "row shows it is working");
        h.assertTrue(itemsNear(h, BtcfItems.get("wicker_pane")) == 0, "nothing yet");
        tickLoom(h, new BlockPos(1, 2, 3), 2);
        h.assertTrue(itemsNear(h, BtcfItems.get("wicker_pane")) == 1, "one wicker pane came out");
        for (int x = 1; x <= 4; x++) h.assertTrue(loomAt(h, new BlockPos(x, 2, 3)).isEmpty(), "every loom gave up its item");
        for (int x = 1; x <= 4; x++) power(h, new BlockPos(x, 2, 3), null);
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void loomRowNeedsEveryLoomPowered(GameTestHelper h) {
        for (int x = 1; x <= 4; x++) {
            BlockPos p = new BlockPos(x, 2, 3);
            h.setBlock(p, loom(Direction.SOUTH));
            power(h, p, x != 2); // the second loom is off: two rows of 1 and 2 looms, neither has 4 canes
            loomAt(h, p).setItem(0, new ItemStack(Items.SUGAR_CANE));
        }
        h.assertTrue(LoomBlockEntity.rowOf(h.getLevel(), h.absolutePos(new BlockPos(4, 2, 3)), Direction.SOUTH).size() == 2, "rows split at the unpowered loom");
        tickLoom(h, new BlockPos(3, 2, 3), 400);
        tickLoom(h, new BlockPos(1, 2, 3), 400);
        h.assertTrue(itemsNear(h, BtcfItems.get("wicker_pane")) == 0, "no recipe fits a broken row");
        h.assertTrue(!loomAt(h, new BlockPos(3, 2, 3)).isEmpty(), "items untouched");
        for (int x = 1; x <= 4; x++) power(h, new BlockPos(x, 2, 3), null);
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void loomWrongItemsDoNothing(GameTestHelper h) {
        for (int x = 1; x <= 4; x++) {
            BlockPos p = new BlockPos(x, 2, 3);
            h.setBlock(p, loom(Direction.SOUTH));
            power(h, p, true);
            loomAt(h, p).setItem(0, new ItemStack(Items.STONE));
        }
        tickLoom(h, new BlockPos(1, 2, 3), 250);
        h.assertTrue(loomAt(h, new BlockPos(1, 2, 3)).progress() == 0 && !loomAt(h, new BlockPos(1, 2, 3)).isEmpty(), "no recipe, no work");
        for (int x = 1; x <= 4; x++) power(h, new BlockPos(x, 2, 3), null);
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void loomRowAlongZForEastFacing(GameTestHelper h) {
        // facing east: the row runs along z and the controller is the north end (lowest z)
        for (int z = 1; z <= 4; z++) {
            BlockPos p = new BlockPos(3, 2, z);
            h.setBlock(p, loom(Direction.EAST));
            power(h, p, true);
            loomAt(h, p).setItem(0, new ItemStack(Items.SUGAR_CANE));
        }
        tickLoom(h, new BlockPos(3, 2, 4), 250);
        h.assertTrue(itemsNear(h, BtcfItems.get("wicker_pane")) == 0, "south end is no controller");
        tickLoom(h, new BlockPos(3, 2, 1), 201);
        h.assertTrue(itemsNear(h, BtcfItems.get("wicker_pane")) == 1, "north end controls");
        for (int z = 1; z <= 4; z++) power(h, new BlockPos(3, 2, z), null);
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void loomRightClickStoresOneAndEjects(GameTestHelper h) {
        BlockPos p = new BlockPos(3, 2, 3);
        h.setBlock(p, loom(Direction.SOUTH));
        Player pl = h.makeMockPlayer();
        pl.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 5));
        BlockPos abs = h.absolutePos(p);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.NORTH, abs, false);
        h.getBlockState(p).use(h.getLevel(), pl, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(loomAt(h, p).getItem(0).is(Items.STICK) && loomAt(h, p).getItem(0).getCount() == 1, "one stick went in");
        h.assertTrue(pl.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 4, "four left in the hand");
        h.getBlockState(p).use(h.getLevel(), pl, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(loomAt(h, p).isEmpty() && itemsNear(h, Items.STICK) == 1, "second click throws it out of the front");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void loomAxleSidesAndPower(GameTestHelper h) {
        LoomBlock block = (LoomBlock) BtcfBlocks.get("loom");
        BlockState s = loom(Direction.SOUTH);
        h.assertTrue(!block.acceptsAxleFrom(s, Direction.UP) && !block.acceptsAxleFrom(s, Direction.SOUTH), "no axle from the top or the front");
        h.assertTrue(block.acceptsAxleFrom(s, Direction.NORTH) && block.acceptsAxleFrom(s, Direction.EAST)
                && block.acceptsAxleFrom(s, Direction.WEST) && block.acceptsAxleFrom(s, Direction.DOWN), "axle from the other sides");
        // a real source axle behind the loom powers it, one at the front does not
        BlockPos p = new BlockPos(3, 2, 3);
        h.setBlock(p, s);
        h.setBlock(p.north(), PowerRegistry.POWERED_AXLE.get().defaultBlockState().setValue(AxleBlock.AXIS, Direction.Axis.Z));
        h.setBlock(p.south(), PowerRegistry.POWERED_AXLE.get().defaultBlockState().setValue(AxleBlock.AXIS, Direction.Axis.Z));
        h.getBlockState(p).tick(h.getLevel(), h.absolutePos(p), h.getLevel().random);
        h.assertTrue(h.getBlockState(p).getValue(LoomBlock.POWERED), "axle behind powers the loom");
        h.setBlock(p.north(), Blocks.AIR);
        h.getBlockState(p).tick(h.getLevel(), h.absolutePos(p), h.getLevel().random);
        h.assertTrue(!h.getBlockState(p).getValue(LoomBlock.POWERED), "axle at the front does not power it");
        h.succeed();
    }

    // ---------------------------------------------------------------- screw pump
    private static BlockState pump(Direction intake) {
        return BtcfBlocks.get("screw_pump").defaultBlockState().setValue(ScrewPumpBlock.FACING, intake);
    }

    private static void tickPump(GameTestHelper h, BlockPos rel) {
        h.getBlockState(rel).tick(h.getLevel(), h.absolutePos(rel), h.getLevel().random);
    }

    private static void sourceAxleBelow(GameTestHelper h, BlockPos pumpRel) {
        h.setBlock(pumpRel.below(), PowerRegistry.POWERED_AXLE.get().defaultBlockState().setValue(AxleBlock.AXIS, Direction.Axis.Y));
    }

    @GameTest(template = "arena")
    public static void pumpFillsTheBlockAboveFromASource(GameTestHelper h) {
        BlockPos p = new BlockPos(3, 2, 3);
        h.setBlock(p, pump(Direction.EAST));
        h.setBlock(p.east(), Blocks.WATER);
        sourceAxleBelow(h, p);
        tickPump(h, p);
        BlockState above = h.getBlockState(p.above());
        h.assertTrue(above.is(Blocks.WATER) && above.getValue(LiquidBlock.LEVEL) == 0, "water above the pump");
        h.assertTrue(h.getBlockState(p).getValue(ScrewPumpBlock.FEEDING) && h.getBlockState(p).getValue(ScrewPumpBlock.POWERED), "pump runs");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void pumpJamsWithoutARealSourceAndDrainsWhenStopped(GameTestHelper h) {
        BlockPos p = new BlockPos(3, 2, 3);
        h.setBlock(p, pump(Direction.WEST));
        sourceAxleBelow(h, p);
        // flowing water with nothing behind it (level 3, no source, no higher neighbour)
        h.setBlock(p.west(), Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 3));
        tickPump(h, p);
        h.assertTrue(h.getBlockState(p).getValue(ScrewPumpBlock.JAMMED), "no source, the pump jams");
        h.assertTrue(h.getBlockState(p.above()).isAir(), "nothing pumped");
        // a real source next to it (higher: level 0 < 3) clears the jam when the intake is rechecked
        h.setBlock(p.west().west(), Blocks.WATER);
        h.setBlock(p.west(), Blocks.AIR);
        tickPump(h, p); // intake gone: unjam
        h.assertTrue(!h.getBlockState(p).getValue(ScrewPumpBlock.JAMMED), "intake gone, jam cleared");
        h.setBlock(p.west(), Blocks.WATER);
        tickPump(h, p);
        h.assertTrue(h.getBlockState(p.above()).is(Blocks.WATER) && h.getBlockState(p).getValue(ScrewPumpBlock.FEEDING), "working again");
        // the axle goes: the pump stops and takes its water back
        h.setBlock(p.below(), Blocks.AIR);
        tickPump(h, p);
        h.assertTrue(h.getBlockState(p.above()).isAir() && !h.getBlockState(p).getValue(ScrewPumpBlock.FEEDING), "stopped pump drains");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void pumpTakesPowerOnlyFromBelow(GameTestHelper h) {
        ScrewPumpBlock b = (ScrewPumpBlock) BtcfBlocks.get("screw_pump");
        BlockState s = pump(Direction.NORTH);
        for (Direction d : Direction.values()) h.assertTrue(b.acceptsAxleFrom(s, d) == (d == Direction.DOWN), "axle side " + d);
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void pumpLeavesANaturalSourceAboveAlone(GameTestHelper h) {
        BlockPos p = new BlockPos(3, 2, 3);
        h.setBlock(p, pump(Direction.EAST));
        h.setBlock(p.east(), Blocks.WATER);
        h.setBlock(p.above(), Blocks.WATER);
        sourceAxleBelow(h, p);
        tickPump(h, p);
        h.assertTrue(!h.getBlockState(p).getValue(ScrewPumpBlock.FEEDING), "does not claim a source it did not place");
        h.setBlock(p.below(), Blocks.AIR);
        tickPump(h, p);
        h.assertTrue(h.getBlockState(p.above()).is(Blocks.WATER), "that source stays");
        h.succeed();
    }
}
