package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.bucket.PlacedBucketBlock;
import io.github.neworangecatfish.btcf.cement.CementBlock;
import io.github.neworangecatfish.btcf.fluid.BtcfFluids;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Cement, placed buckets and the milk fluids. All in their own batch and walled in so nothing runs into neighbouring tests. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class FluidGameTests {
    private static final String ARENA = "power_arena";

    /** Use the item on a face of the block at {@code on}. */
    private static void use(GameTestHelper h, Player p, ItemStack stack, BlockPos on, Direction face) {
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos abs = h.absolutePos(on);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), face, abs, false);
        stack.useOn(new UseOnContext(h.getLevel(), p, InteractionHand.MAIN_HAND, stack, hit));
    }

    /** Stone floor and a wall around a 3x3 pit, so cement cannot run into the neighbouring test areas. */
    private static void pit(GameTestHelper h) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                if (x == 0 || x == 4 || z == 0 || z == 4) {
                    for (int y = 2; y <= 6; y++) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                }
            }
        }
    }

    private static net.minecraft.world.level.block.Block placed(String name) {
        return BtcfBlocks.get(name);
    }

    /** On the floor the bucket stands upright and keeps its cement. */
    @GameTest(batch = "fluids", template = ARENA, timeoutTicks = 100)
    public static void uprightCementBucketKeepsItsCement(GameTestHelper h) {
        pit(h);
        Player p = h.makeMockPlayer();
        ItemStack bucket = new ItemStack(BtcfItems.get("cement_bucket"));
        use(h, p, bucket, new BlockPos(2, 1, 2), Direction.UP);
        BlockPos at = new BlockPos(2, 2, 2);
        h.assertBlock(at, b -> b == placed("placed_cement_bucket"), "the bucket stands on the floor");
        h.assertTrue(h.getBlockState(at).getValue(PlacedBucketBlock.FACING) == Direction.UP, "it is upright");
        h.assertTrue(bucket.isEmpty(), "the held bucket is used up");
        h.startSequence().thenIdle(40).thenExecute(() -> {
            h.assertBlock(at, b -> b == placed("placed_cement_bucket"), "still a full bucket");
            h.assertBlock(at.east(), b -> b == Blocks.AIR, "nothing spilled");
        }).thenSucceed();
    }

    /** Tilted on a wall the bucket spills a cement source in front of it; the cement spreads and dries to stone. */
    @GameTest(batch = "fluids", template = ARENA, timeoutTicks = 900)
    public static void tiltedCementBucketSpillsAndTheCementDries(GameTestHelper h) {
        pit(h);
        h.setBlock(new BlockPos(1, 2, 2), Blocks.STONE);
        Player p = h.makeMockPlayer();
        use(h, p, new ItemStack(BtcfItems.get("cement_bucket")), new BlockPos(1, 2, 2), Direction.EAST);
        BlockPos bucket = new BlockPos(2, 2, 2);
        BlockPos source = new BlockPos(3, 2, 2);
        h.assertBlock(bucket, b -> b == placed("placed_cement_bucket"), "the bucket hangs on the wall");
        h.startSequence()
                .thenWaitUntil(() -> h.assertBlock(bucket, b -> b == placed("placed_bucket"), "the bucket is empty after spilling"))
                .thenWaitUntil(() -> h.assertBlock(source, b -> b == BtcfBlocks.get("cement") || b == Blocks.STONE, "cement was poured in front"))
                .thenWaitUntil(() -> h.assertBlock(source, b -> b == Blocks.STONE, "the cement dries to stone"))
                .thenSucceed();
    }

    /** With open air below, cement pours down. */
    @GameTest(batch = "fluids", template = ARENA, timeoutTicks = 200)
    public static void cementPoursDown(GameTestHelper h) {
        BlockPos top = new BlockPos(2, 3, 2);
        pit(h);
        h.setBlock(top, ((CementBlock) BtcfBlocks.get("cement")).source());
        h.startSequence()
                .thenWaitUntil(() -> h.assertBlock(top.below(), b -> b == BtcfBlocks.get("cement"), "cement flows into the air below"))
                .thenSucceed();
    }

    /** Cement washes away plants and sugar cane but is stopped by solid blocks. */
    @GameTest(batch = "fluids", template = ARENA, timeoutTicks = 200)
    public static void cementReplacesPlantsAndStopsAtSolidBlocks(GameTestHelper h) {
        pit(h);
        h.setBlock(new BlockPos(3, 2, 2), Blocks.POPPY);
        h.setBlock(new BlockPos(2, 2, 3), Blocks.OAK_PLANKS);
        h.setBlock(new BlockPos(2, 2, 2), ((CementBlock) BtcfBlocks.get("cement")).source());
        h.startSequence()
                .thenWaitUntil(() -> h.assertBlock(new BlockPos(3, 2, 2), b -> b == BtcfBlocks.get("cement"), "cement replaced the poppy"))
                .thenExecute(() -> h.assertBlock(new BlockPos(2, 2, 3), b -> b == Blocks.OAK_PLANKS, "planks stop the cement"))
                .thenSucceed();
    }

    /** Chocolate milk bucket tilted on a wall pours chocolate milk; upright it stays full. */
    @GameTest(batch = "fluids", template = ARENA, timeoutTicks = 100)
    public static void tiltedChocolateMilkBucketPoursFluid(GameTestHelper h) {
        pit(h);
        h.setBlock(new BlockPos(1, 2, 2), Blocks.STONE);
        Player p = h.makeMockPlayer();
        use(h, p, new ItemStack(BtcfItems.get("milk_chocolate_bucket")), new BlockPos(1, 2, 2), Direction.EAST);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(h.getLevel().getFluidState(h.absolutePos(new BlockPos(3, 2, 2))).getType()
                        == BtcfFluids.CHOCOLATE_MILK_SOURCE.get(), "chocolate milk was poured in front"))
                .thenExecute(() -> h.assertBlock(new BlockPos(2, 2, 2), b -> b == placed("placed_bucket"), "the bucket is empty"))
                .thenSucceed();
    }

    /** An empty upright bucket fills with water that falls into it, and with milk through tryFill. */
    @GameTest(batch = "fluids", template = ARENA, timeoutTicks = 200)
    public static void emptyBucketFillsFromAbove(GameTestHelper h) {
        pit(h);
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at, ((PlacedBucketBlock) placed("placed_bucket")).defaultBlockState());
        h.setBlock(new BlockPos(2, 3, 2), Blocks.WATER);
        h.startSequence()
                .thenWaitUntil(() -> h.assertBlock(at, b -> b == placed("placed_water_bucket"), "water ran into the bucket"))
                .thenExecute(() -> {
                    BlockPos b2 = new BlockPos(3, 2, 3);
                    h.setBlock(b2, ((PlacedBucketBlock) placed("placed_bucket")).defaultBlockState());
                    h.assertTrue(PlacedBucketBlock.tryFill(h.getLevel(), h.absolutePos(b2), BtcfFluids.MILK_SOURCE.get()), "tryFill takes milk");
                    h.assertBlock(b2, b -> b == placed("placed_milk_bucket"), "the bucket holds milk");
                    h.assertTrue(!PlacedBucketBlock.tryFill(h.getLevel(), h.absolutePos(b2), Fluids.LAVA), "a full bucket takes nothing");
                })
                .thenSucceed();
    }

    /** Breaking a placed bucket gives the bucket item back. */
    @GameTest(batch = "fluids", template = ARENA)
    public static void placedBucketDropsItsItem(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        h.setBlock(at, ((PlacedBucketBlock) placed("placed_cement_bucket")).defaultBlockState());
        var drops = net.minecraft.world.level.block.Block.getDrops(h.getBlockState(at), h.getLevel(), h.absolutePos(at), null);
        h.assertTrue(drops.size() == 1 && drops.get(0).getItem() == BtcfItems.get("cement_bucket"), "drops the cement bucket, got " + drops);
        h.succeed();
    }

    /** Milk fluid blocks exist for the mobs thread (cow squirting, dispensers) and flow. */
    @GameTest(batch = "fluids", template = ARENA, timeoutTicks = 100)
    public static void milkFluidFlows(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(new BlockPos(2, 0, 2), Blocks.STONE);
        h.getLevel().setBlock(h.absolutePos(at), BtcfFluids.MILK_SOURCE.get().defaultFluidState().createLegacyBlock(), 3);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(
                        h.getLevel().getFluidState(h.absolutePos(at.east())).getType() == BtcfFluids.MILK_FLOWING.get(),
                        "milk flows to the side"))
                .thenSucceed();
    }
}
