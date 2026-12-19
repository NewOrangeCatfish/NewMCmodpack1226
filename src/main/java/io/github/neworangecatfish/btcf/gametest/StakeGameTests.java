package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.automation.StakeBlock;
import io.github.neworangecatfish.btcf.automation.StakeStringBlock;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Stake and stake string (arena template, 7x7x7). A stone row at y=1 carries two stakes four cells apart. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class StakeGameTests {
    private static final BlockPos A = new BlockPos(1, 2, 3);
    private static final BlockPos B = new BlockPos(5, 2, 3);

    private static Block block(String name) {
        return BtcfBlocks.get(name);
    }

    private static BlockState stake(Direction facing) {
        return block("stake_block").defaultBlockState().setValue(StakeBlock.FACING, facing);
    }

    private static void floorWithTwoStakes(GameTestHelper h) {
        for (int x = 0; x <= 6; x++) h.setBlock(new BlockPos(x, 1, 3), Blocks.STONE);
        h.setBlock(A, stake(Direction.UP));
        h.setBlock(B, stake(Direction.UP));
    }

    private static Player eastFacing(GameTestHelper h, ItemStack held, boolean survival) {
        Player p = h.makeMockPlayer();
        p.getAbilities().instabuild = !survival;
        p.setYRot(-90);
        p.setYHeadRot(-90);
        p.setXRot(0);
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        return p;
    }

    private static void rightClick(GameTestHelper h, Player p, BlockPos rel) {
        BlockPos abs = h.absolutePos(rel);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        h.getBlockState(rel).use(h.getLevel(), p, InteractionHand.MAIN_HAND, hit);
    }

    private static int strings(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO), h.absolutePos(new BlockPos(7, 7, 7)))).stream()
                .filter(e -> e.getItem().is(Items.STRING)).mapToInt(e -> e.getItem().getCount()).sum();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void aStakeIsPlacedPointingAwayFromTheClickedBlockAndFallsWithIt(GameTestHelper h) {
        h.setBlock(new BlockPos(3, 2, 3), Blocks.STONE);
        Player p = h.makeMockPlayer();
        ItemStack st = new ItemStack(BtcfItems.get("stake"));
        p.setItemInHand(InteractionHand.MAIN_HAND, st);
        BlockPos wall = h.absolutePos(new BlockPos(3, 2, 3));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(wall).add(0.5, 0, 0), Direction.EAST, wall, false);
        st.useOn(new UseOnContext(h.getLevel(), p, InteractionHand.MAIN_HAND, st, hit));
        BlockState placed = h.getBlockState(new BlockPos(4, 2, 3));
        h.assertTrue(placed.getBlock() == block("stake_block"), "stake placed");
        h.assertTrue(placed.getValue(StakeBlock.FACING) == Direction.EAST, "points east, was " + placed.getValue(StakeBlock.FACING));
        h.setBlock(new BlockPos(3, 2, 3), Blocks.AIR);
        h.runAfterDelay(2, () -> {
            h.assertBlockPresent(Blocks.AIR, new BlockPos(4, 2, 3));
            h.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void stringRunsBetweenTwoStakesAndCostsOnePerCell(GameTestHelper h) {
        floorWithTwoStakes(h);
        ItemStack held = new ItemStack(Items.STRING, 5);
        Player p = eastFacing(h, held, true);
        rightClick(h, p, A);
        for (int x = 2; x <= 4; x++) {
            BlockState s = h.getBlockState(new BlockPos(x, 2, 3));
            h.assertTrue(s.getBlock() == block("stake_string") && s.getValue(StakeStringBlock.X), "string cell at x=" + x);
        }
        h.assertTrue(held.getCount() == 2, "three strings used, " + held.getCount() + " left");
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void tooLittleStringDoesNothing(GameTestHelper h) {
        floorWithTwoStakes(h);
        ItemStack held = new ItemStack(Items.STRING, 2);
        Player p = eastFacing(h, held, true);
        rightClick(h, p, A);
        h.assertBlockPresent(Blocks.AIR, new BlockPos(3, 2, 3));
        h.assertTrue(held.getCount() == 2, "nothing used");
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void aBlockedLineDoesNotConnect(GameTestHelper h) {
        floorWithTwoStakes(h);
        h.setBlock(new BlockPos(3, 2, 3), Blocks.STONE);
        ItemStack held = new ItemStack(Items.STRING, 8);
        Player p = eastFacing(h, held, true);
        rightClick(h, p, A);
        h.assertTrue(held.getCount() == 8, "nothing used");
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void removingAStakeDropsTheWholeString(GameTestHelper h) {
        floorWithTwoStakes(h);
        Player p = eastFacing(h, new ItemStack(Items.STRING, 5), true);
        rightClick(h, p, A);
        h.setBlock(B, Blocks.AIR);
        h.runAfterDelay(6, () -> {
            for (int x = 2; x <= 4; x++) h.assertBlockPresent(Blocks.AIR, new BlockPos(x, 2, 3));
            h.assertTrue(strings(h) == 3, "three strings dropped, " + strings(h));
            h.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void clickingTheStakeTowardTheStringTakesItBack(GameTestHelper h) {
        floorWithTwoStakes(h);
        Player p = eastFacing(h, new ItemStack(Items.STRING, 5), true);
        rightClick(h, p, A);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.assertTrue(StakeBlock.hasStringTo(h.getLevel(), h.absolutePos(A), Direction.EAST), "string leaves the stake east");
        h.assertTrue(Direction.orderedByNearest(p)[0] == Direction.EAST, "player looks east, was " + Direction.orderedByNearest(p)[0]);
        rightClick(h, p, A);
        for (int x = 2; x <= 4; x++) h.assertBlockPresent(Blocks.AIR, new BlockPos(x, 2, 3));
        h.assertTrue(strings(h) == 3, "three strings returned, " + strings(h));
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void theStringKnowsItsLength(GameTestHelper h) {
        floorWithTwoStakes(h);
        Player p = eastFacing(h, new ItemStack(Items.STRING, 5), true);
        rightClick(h, p, A);
        StakeStringBlock sb = (StakeStringBlock) block("stake_string");
        int len = sb.stringLength(h.getLevel(), h.absolutePos(new BlockPos(3, 2, 3)));
        h.assertTrue(len == 3, "string is 3 cells, was " + len);
        h.succeed();
    }
}
