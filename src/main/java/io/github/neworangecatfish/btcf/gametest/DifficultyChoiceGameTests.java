package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyModes;
import io.github.neworangecatfish.btcf.core.difficulty.WorldCreationChoice;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class DifficultyChoiceGameTests {
    /** The mode picked on the create-world screen becomes the new world's difficulty, once; later worlds get the default. */
    @GameTest(batch = "difficulty", template = "power_arena")
    public static void pickedDifficultyBecomesTheNewWorldsMode(GameTestHelper h) {
        WorldCreationChoice.clear();
        WorldCreationChoice.set(DifficultyModes.get().byId("btw:hostile"), System.nanoTime());
        h.assertTrue(DifficultyData.create().mode().id().equals("btw:hostile"), "the picked mode is used");
        h.assertTrue(DifficultyData.create().mode().id().equals(DifficultyModes.get().defaultMode().id()), "the pick is used once");
        h.succeed();
    }
}
