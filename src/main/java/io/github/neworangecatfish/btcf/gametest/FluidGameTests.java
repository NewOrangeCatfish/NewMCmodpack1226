package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Cement (spreads and dries into stone) and chocolate milk (fluid block from a bucket). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class FluidGameTests {
    private static final String ARENA = "power_arena";

    private static void use(GameTestHelper h, Player p, ItemStack stack, BlockPos on) {
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos abs = h.absolutePos(on);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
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

    /** The bucket pours a source on the floor, leaves an empty bucket; the cement then spreads to the sides and dries to stone. */
    @GameTest(batch = "fluids", template = ARENA, timeoutTicks = 900)
    public static void cementSpreadsAndDriesToStone(GameTestHelper h) {
        BlockPos floor = new BlockPos(2, 1, 2);
        BlockPos source = floor.above();
        pit(h);
        Player p = h.makeMockPlayer();
        use(h, p, new ItemStack(BtcfItems.get("cement_bucket")), floor);
        h.assertBlock(source, b -> b == BtcfBlocks.get("cement"), "cement source is placed");
        h.assertTrue(h.getBlockState(source).getValue(CementBlock.DIST) == 0, "a bucket places a source");
        h.assertTrue(p.getItemInHand(InteractionHand.MAIN_HAND).is(Items.BUCKET), "an empty bucket is left");
        h.startSequence()
                .thenWaitUntil(() -> h.assertBlock(source.east(), b -> b == BtcfBlocks.get("cement") || b == Blocks.STONE, "cement spreads to the side"))
                .thenWaitUntil(() -> {
                    h.assertBlock(source, b -> b == Blocks.STONE, "the source dries to stone");
                    h.assertBlock(source.east(), b -> b == Blocks.STONE, "the neighbour dries to stone");
                })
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

    /** Pouring chocolate milk makes the fluid; the bucket becomes empty. */
    @GameTest(batch = "fluids", template = ARENA)
    public static void chocolateMilkBucketPoursFluid(GameTestHelper h) {
        BlockPos floor = new BlockPos(2, 1, 2);
        h.setBlock(floor, Blocks.STONE);
        Player p = h.makeMockPlayer();
        use(h, p, new ItemStack(BtcfItems.get("milk_chocolate_bucket")), floor);
        h.assertTrue(h.getLevel().getFluidState(h.absolutePos(floor.above())).getType() == BtcfFluids.CHOCOLATE_MILK_SOURCE.get(),
                "chocolate milk source placed");
        h.assertTrue(p.getItemInHand(InteractionHand.MAIN_HAND).is(Items.BUCKET), "an empty bucket is left");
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
