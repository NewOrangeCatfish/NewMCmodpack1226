package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.underworld.UnderworldBlocks;
import io.github.neworangecatfish.btcf.underworld.UnderworldTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Regressions from the bug hunt over the Underworld. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class BugHunt5GameTests {
    /** A second rift from one altar builds its landing where the first one did: boxes left there must stay. */
    @GameTest(template = "empty", batch = "bugHunt5Landing")
    public static void aNewLandingKeepsWhatHoldsSomething(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 20, 2);
        BlockPos inTheAir = at.offset(1, 0, 1);
        BlockPos inTheFloor = at.offset(-1, -1, 0);
        for (BlockPos p : new BlockPos[] {inTheAir, inTheFloor}) {
            h.setBlock(p, Blocks.SHULKER_BOX);
            ((ShulkerBoxBlockEntity) h.getBlockEntity(p)).setItem(0, new ItemStack(Items.DIAMOND, 3));
        }
        h.setBlock(at.offset(0, 1, 0), Blocks.DIRT);

        UnderworldTravel.buildLanding(h.getLevel(), h.absolutePos(at));

        for (BlockPos p : new BlockPos[] {inTheAir, inTheFloor}) {
            h.assertTrue(h.getBlockState(p).is(Blocks.SHULKER_BOX), "the box is still there at " + p);
            h.assertTrue(((ShulkerBoxBlockEntity) h.getBlockEntity(p)).getItem(0).getCount() == 3, "with its diamonds");
        }
        h.assertTrue(h.getBlockState(at.offset(0, 1, 0)).isAir(), "plain blocks are still cleared");
        h.assertTrue(h.getBlockState(at.below()).is(UnderworldBlocks.UNDERCOBBLE.get()), "and the floor laid");
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, -1, -2), at.offset(2, 4, 2))) {
            if (h.getBlockEntity(p) != null) {
                ((ShulkerBoxBlockEntity) h.getBlockEntity(p)).clearContent();
            }
            h.setBlock(p, Blocks.AIR);
        }
        h.succeed();
    }
}
