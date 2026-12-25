package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.fx.BtcfFx;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.mob.CowMilk;
import io.github.neworangecatfish.btcf.mob.MilkPuddleBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Headless tests of the M7 milk puddle and the effect system server API. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MilkFxGameTests {
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void squirtingCowLeavesAMilkPuddle(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 1, 2));
        cow.setNoAi(true);
        helper.runAfterDelay(3, () -> {
            CowMilk.setGotMilk(cow, true);
            BlockPos at = helper.relativePos(cow.blockPosition());
            CowMilk.squirt(cow);
            helper.assertTrue(!CowMilk.gotMilk(cow), "milk is gone");
            helper.assertTrue(helper.getLevel().getBlockState(cow.blockPosition()).is(BtcfMobs.milkPuddle()), "a puddle lies where the cow stood");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void puddleDriesUpInTwoSteps(GameTestHelper helper) {
        BlockPos p = new BlockPos(3, 1, 3);
        helper.setBlock(new BlockPos(3, 0, 3), Blocks.STONE);
        helper.setBlock(p, BtcfMobs.milkPuddle().defaultBlockState());
        // Watch the block every tick (condition based, no fixed sample time): it must show decay 1 before it disappears.
        long[] seen = {-1};
        helper.succeedWhen(() -> {
            var state = helper.getBlockState(p);
            if (state.is(BtcfMobs.milkPuddle())) {
                if (state.getValue(MilkPuddleBlock.DECAY) == 1 && seen[0] < 0) seen[0] = helper.getTick();
                helper.assertTrue(false, "puddle still there at tick " + helper.getTick() + " with decay " + state.getValue(MilkPuddleBlock.DECAY));
            }
            helper.assertTrue(seen[0] >= 0, "the puddle vanished without ever showing decay 1 (gone at tick " + helper.getTick() + ")");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void puddleFallsLikeSand(GameTestHelper helper) {
        BlockPos top = new BlockPos(3, 4, 3);
        helper.setBlock(top, BtcfMobs.milkPuddle().defaultBlockState());
        helper.runAfterDelay(8, () -> {
            helper.assertBlockNotPresent(BtcfMobs.milkPuddle(), top);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void everyEffectIdIsDistinctAndInBtwRange(GameTestHelper helper) {
        int[] ids = {BtcfFx.COW_REGEN_MILK, BtcfFx.COW_MILKING, BtcfFx.COW_TO_MOOSHROOM, BtcfFx.WOLF_HOWL, BtcfFx.WOLF_TO_DIRE_WOLF,
                BtcfFx.SQUID_TENTACLE_FLING, BtcfFx.GLOOM_BITES};
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        for (int id : ids) {
            helper.assertTrue(id >= 2222 && id <= 2295, "id in BTW range " + id);
            helper.assertTrue(seen.add(id), "distinct " + id);
        }
        helper.succeed();
    }
}
