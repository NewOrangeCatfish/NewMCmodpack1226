package io.github.neworangecatfish.nbtw.gametest;

import io.github.neworangecatfish.nbtw.NbtwInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Headless tests run by `./gradlew runGameTestServer`. They need no EULA. */
@GameTestHolder(NbtwInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class SkeletonGameTests {

    @GameTest(template = "empty")
    public static void modIsLoaded(GameTestHelper helper) {
        helper.assertTrue(ModList.get().isLoaded(NbtwInfo.MOD_ID), "mod " + NbtwInfo.MOD_ID + " is loaded");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void worldPlacesBlocks(GameTestHelper helper) {
        BlockPos pos = new BlockPos(0, 1, 0);
        helper.setBlock(pos, Blocks.STONE);
        helper.assertBlockPresent(Blocks.STONE, pos);
        helper.succeed();
    }
}
