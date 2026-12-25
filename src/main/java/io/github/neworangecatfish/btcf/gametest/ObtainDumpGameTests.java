package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Writes {@code build/obtainable/dump.json}: everything in the running server that gives items (recipes, loot, what blocks and
 * mobs really drop, spawns, world generation). {@code tools/check_obtainable.py} then walks it from an empty inventory and
 * fails if something can no longer be reached ({@code docs/threads/obtainable.md}).
 *
 * <p>It only writes when {@code BTCF_OBTAIN_DUMP} is set, which {@code tools/run_gametests.sh} does in a server run of its
 * own: breaking every block and killing every mob (Wither and Ender Dragon too) moves the world's progression on, and tests
 * sharing that world afterwards failed on it.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ObtainDumpGameTests {
    @GameTest(template = "arena", batch = "obtainDump", timeoutTicks = 400)
    public static void dumpEverythingThatGivesItems(GameTestHelper h) {
        if (System.getenv("BTCF_OBTAIN_DUMP") != null) {
            String problem = ObtainDump.write(h);
            h.assertTrue(problem == null, "obtainability dump: " + problem);
        }
        h.succeed();
    }
}
