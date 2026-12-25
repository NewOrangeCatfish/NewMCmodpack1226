package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.cluster.PlacedStoneBlock;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Headless tests of the placed stone clusters (package cluster): up to four pieces in the corners of a cell. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ClusterGameTests {
    private static final String BATCH = "cluster";

    private static InteractionResult placeAt(GameTestHelper h, Player p, ItemStack stack, BlockPos floorRel, double fx, double fz) {
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos abs = h.absolutePos(floorRel);
        BlockHitResult hit = new BlockHitResult(new Vec3(abs.getX() + fx, abs.getY() + 1.0, abs.getZ() + fz), Direction.UP, abs, false);
        return stack.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit));
    }

    private static int dropped(GameTestHelper h, BlockPos rel, Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(rel)).inflate(1.5)).stream()
                .filter(e -> e.getItem().is(item)).mapToInt(e -> e.getItem().getCount()).sum();
    }

    @GameTest(template = "arena", batch = BATCH)
    public static void cornerChoiceFollowsTheClick(GameTestHelper h) {
        h.assertTrue(PlacedStoneBlock.cornerAt(0.2, 0.8) == 0, "x low, z high is sw");
        h.assertTrue(PlacedStoneBlock.cornerAt(0.8, 0.8) == 1, "x high, z high is se");
        h.assertTrue(PlacedStoneBlock.cornerAt(0.8, 0.2) == 2, "x high, z low is ne");
        h.assertTrue(PlacedStoneBlock.cornerAt(0.2, 0.2) == 3, "x low, z low is nw");
        h.succeed();
    }

    @GameTest(template = "arena", batch = BATCH)
    public static void piecesFillTheFourCornersOfACell(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        String[][] kinds = {{"stone_piece", "upper_strata_placed_stone"}, {"deep_strata_stone_piece", "deep_strata_placed_stone"}, {"white_stone", "white_stone_placed_stone"},
                {"deepslate_piece", "deepslate_placed_stone"}};
        for (int k = 0; k < kinds.length; k++) {
            BlockPos floor = new BlockPos(1 + 2 * k, 1, 3), cell = floor.above();
            h.setBlock(floor, Blocks.STONE);
            ItemStack stack = new ItemStack(BtcfItems.get(kinds[k][0]), 6);
            double[][] clicks = {{0.25, 0.75}, {0.75, 0.75}, {0.75, 0.25}, {0.25, 0.25}};
            for (int i = 0; i < 4; i++) {
                InteractionResult r = placeAt(h, p, stack, floor, clicks[i][0], clicks[i][1]);
                h.assertTrue(r.consumesAction(), kinds[k][0] + " piece " + (i + 1) + " placed");
                final int n = i + 1, kk = k;
                h.assertBlock(cell, b -> b == BtcfBlocks.get(kinds[kk][1]), () -> kinds[kk][1] + " stands there");
                h.assertTrue(PlacedStoneBlock.count(h.getBlockState(cell)) == n, kinds[k][1] + " holds " + n + " pieces, has " + PlacedStoneBlock.count(h.getBlockState(cell)));
            }
            h.assertTrue(stack.getCount() == 2, "four pieces used up, " + stack.getCount() + " left");
            // a fifth click on a full cluster builds a new cluster on top, not a fifth piece
            placeAt(h, p, stack, floor, 0.25, 0.75);
            h.assertTrue(PlacedStoneBlock.count(h.getBlockState(cell)) == 4, "still four");
        }
        h.succeed();
    }

    @GameTest(template = "arena", batch = BATCH)
    public static void anEmptyHandTakesTheCornerPieceAndBreakingDropsEachPiece(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        BlockPos floor = new BlockPos(3, 1, 3), cell = floor.above();
        h.setBlock(floor, Blocks.STONE);
        Block block = BtcfBlocks.get("white_stone_placed_stone");
        Item piece = BtcfItems.get("white_stone");
        h.setBlock(cell, block.defaultBlockState().setValue(PlacedStoneBlock.SE, true).setValue(PlacedStoneBlock.NE, true));
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        BlockPos abs = h.absolutePos(cell);
        BlockHitResult hitNe = new BlockHitResult(new Vec3(abs.getX() + 0.75, abs.getY() + 0.1, abs.getZ() + 0.25), Direction.UP, abs, false);
        h.assertTrue(h.getBlockState(cell).use(h.getLevel(), p, InteractionHand.MAIN_HAND, hitNe).consumesAction(), "empty hand takes a piece");
        h.assertTrue(p.getInventory().countItem(piece) == 1, "the piece is in the inventory");
        h.assertTrue(PlacedStoneBlock.count(h.getBlockState(cell)) == 2 && !h.getBlockState(cell).getValue(PlacedStoneBlock.NE), "the ne corner is empty now");
        BlockHitResult hitNw = new BlockHitResult(new Vec3(abs.getX() + 0.25, abs.getY() + 0.1, abs.getZ() + 0.25), Direction.UP, abs, false);
        h.assertTrue(!h.getBlockState(cell).use(h.getLevel(), p, InteractionHand.MAIN_HAND, hitNw).consumesAction(), "an empty corner gives nothing");
        h.getLevel().destroyBlock(abs, true);
        h.assertTrue(dropped(h, cell, piece) == 2, "breaking drops one piece per corner, got " + dropped(h, cell, piece));
        h.succeed();
    }

    @GameTest(template = "arena", batch = BATCH)
    public static void aTurntableTurnsCornersAndTheFloorIsNeeded(GameTestHelper h) {
        for (int probe = 0; probe < 4; probe++) { BlockPos at = h.absolutePos(new BlockPos(3,2,3)); System.out.println("[probe] turntable " + probe + " loaded=" + h.getLevel().areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(at)) + " ticking=" + h.getLevel().isPositionEntityTicking(at)); break; }
        BlockPos floor = new BlockPos(3, 1, 3), cell = floor.above();
        h.setBlock(floor, Blocks.STONE);
        BlockState one = BtcfBlocks.get("upper_strata_placed_stone").defaultBlockState(); // sw
        BlockState cw = one.rotate(Rotation.CLOCKWISE_90);
        h.assertTrue(cw.getValue(PlacedStoneBlock.NW) && PlacedStoneBlock.count(cw) == 1, "sw turns to nw clockwise");
        h.assertTrue(cw.rotate(Rotation.CLOCKWISE_90).getValue(PlacedStoneBlock.NE), "nw turns to ne");
        h.assertTrue(one.rotate(Rotation.COUNTERCLOCKWISE_90).getValue(PlacedStoneBlock.SE), "counter clockwise sw to se");
        h.assertTrue(one.rotate(Rotation.CLOCKWISE_180).getValue(PlacedStoneBlock.NE), "half turn sw to ne");
        h.setBlock(cell, one);
        h.setBlock(floor, Blocks.AIR);
        h.assertBlock(cell, b -> b == Blocks.AIR, () -> "the cluster breaks when the floor goes");
        h.assertTrue(dropped(h, cell, BtcfItems.get("stone_piece")) == 1, "and drops its piece, items near: " + h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(cell)).inflate(3)));
        h.succeed();
    }
    @GameTest(template = "arena", batch = BATCH)
    public static void aBlockDispenserTakesTheWholeCluster(GameTestHelper h) {
        BlockPos floor = new BlockPos(3, 1, 3), cell = floor.above();
        h.setBlock(floor, Blocks.STONE);
        BlockState three = BtcfBlocks.get("deepslate_placed_stone").defaultBlockState()
                .setValue(PlacedStoneBlock.SE, true).setValue(PlacedStoneBlock.NE, true);
        h.setBlock(cell, three);
        var got = io.github.neworangecatfish.btcf.machine.DispenserRules.retrieved(h.getLevel(), h.absolutePos(cell), three);
        h.assertTrue(got != null && got.size() == 1 && got.get(0).is(BtcfItems.get("deepslate_piece")) && got.get(0).getCount() == 3,
                "the dispenser gets all 3 pieces in one stack, got " + got);
        h.succeed();
    }

    /** BTW convertBlock: a tool that cannot harvest the cluster takes one piece, a pickaxe breaks it whole. */
    @GameTest(template = "arena", batch = BATCH)
    public static void aHandTakesOnePieceAndAPickaxeBreaksTheCluster(GameTestHelper h) {
        var p = EndgameGameTests.newPlayer(h);
        BlockPos floor = new BlockPos(3, 1, 3), cell = floor.above();
        h.setBlock(floor, Blocks.STONE);
        BlockState three = BtcfBlocks.get("upper_strata_placed_stone").defaultBlockState()
                .setValue(PlacedStoneBlock.SE, true).setValue(PlacedStoneBlock.NW, true);
        h.setBlock(cell, three);
        BlockPos abs = h.absolutePos(cell);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        var e = new net.minecraftforge.event.level.BlockEvent.BreakEvent(h.getLevel(), abs, h.getBlockState(cell), p);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(e);
        h.assertTrue(e.isCanceled(), "the hand converts instead of breaking");
        h.assertTrue(PlacedStoneBlock.count(h.getBlockState(cell)) == 2 && !h.getBlockState(cell).getValue(PlacedStoneBlock.NW), "one piece less, the nw corner (highest mask) went first");
        h.assertTrue(dropped(h, cell, BtcfItems.get("stone_piece")) == 1, "one piece dropped");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.WOODEN_PICKAXE));
        var e2 = new net.minecraftforge.event.level.BlockEvent.BreakEvent(h.getLevel(), abs, h.getBlockState(cell), p);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(e2);
        h.assertTrue(!e2.isCanceled(), "a pickaxe breaks the cluster the normal way");
        h.succeed();
    }
}
