package io.github.neworangecatfish.btcf.gametest;

import com.mojang.logging.LogUtils;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.laddertest.LadderChecks;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

/** TEST BRANCH ONLY: the proposed 12 pickaxe ladder in real Tinkers (REAL_MODS=tinkers; without it every test just passes). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class LadderGameTests {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static boolean skip(GameTestHelper h) {
        if (ModList.get().isLoaded("tconstruct")) return false;
        h.succeed();
        return true;
    }

    private static void done(GameTestHelper h, List<String> bad) {
        for (String m : LadderChecks.LOG) LOGGER.info("LADDER {}", m);
        LadderChecks.LOG.clear();
        h.assertTrue(bad.isEmpty(), String.join("; ", bad));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ladder1")
    public static void ladderPickaxesMineTheirOwnOresAndNoLater(GameTestHelper h) {
        if (skip(h)) return;
        done(h, LadderChecks.grid(h, "pickaxe"));
    }

    @GameTest(template = "empty", batch = "ladder2")
    public static void ladderSledgeHammersFollowTheSameLevels(GameTestHelper h) {
        if (skip(h)) return;
        done(h, LadderChecks.grid(h, "sledge"));
    }

    @GameTest(template = "empty", batch = "ladder3")
    public static void ladderVeinHammersFollowTheSameLevels(GameTestHelper h) {
        if (skip(h)) return;
        done(h, LadderChecks.grid(h, "vein"));
    }

    @GameTest(template = "empty", batch = "ladder4")
    public static void ladderStatsAndTraits(GameTestHelper h) {
        if (skip(h)) return;
        LadderChecks.allHeads();
        LadderChecks.stats(h);
        LadderChecks.traits(h);
        done(h, LadderChecks.newHeads());
    }

    @GameTest(template = "empty", batch = "ladder6")
    public static void ladderNetheriteHeadDoesNotBurn(GameTestHelper h) {
        if (skip(h)) return;
        for (int step : new int[] {4, 10, 12}) LadderChecks.lavaDrop(h, step);
        h.runAfterDelay(5, () -> done(h, LadderChecks.lavaResult(h)));
    }

    @GameTest(template = "empty", batch = "ladder5")
    public static void ladderUpgradesAndHammerParts(GameTestHelper h) {
        if (skip(h)) return;
        LadderChecks.upgrades(h);
        LadderChecks.hammerParts(h);
        LadderChecks.hammerAoe(h);
        LadderChecks.drops(h);
        LadderChecks.claims(h);
        done(h, List.of());
    }
}
