package io.github.neworangecatfish.btcf.gametest;

import com.mojang.logging.LogUtils;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.tinkers.LadderChecks;
import io.github.neworangecatfish.btcf.tinkers.TinkersCompat;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

/** The pickaxe ladder (needs REAL_MODS=tinkers; without Tinkers the ladder is off and every test passes at once). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class LadderGameTests {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static void run(GameTestHelper h, String name, Supplier<List<String>> check) {
        if (!TinkersCompat.loaded()) {
            LOGGER.info("TINKERS GAMETEST SKIPPED (Tinkers' Construct is not in the run): {}", name);
            h.succeed();
            return;
        }
        LOGGER.info("TINKERS GAMETESTS RAN WITH THE MOD: {}", name);
        List<String> bad = check.get();
        h.assertTrue(bad.isEmpty(), String.join("; ", bad));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ladder_grid")
    public static void everyPickaxeReachesItsOwnRungAndNoHigher(GameTestHelper h) {
        run(h, "ladderGrid", () -> LadderChecks.grid(h));
    }

    @GameTest(template = "empty", batch = "ladder_hits")
    public static void stoneTakesThreeHitsAndGivesTheSameStone(GameTestHelper h) {
        run(h, "ladderHits", () -> LadderChecks.threeHits(h));
    }

    @GameTest(template = "empty", batch = "ladder_hammers")
    public static void hammersDigTheirAreaOnBtwStoneAndOre(GameTestHelper h) {
        run(h, "ladderHammers", () -> LadderChecks.hammers(h));
    }

    @GameTest(template = "empty", batch = "ladder_data")
    public static void ladderHeadsAndUpgradesHoldInRealTinkers(GameTestHelper h) {
        run(h, "ladderMaterials", LadderChecks::materials);
    }

    @GameTest(template = "empty", batch = "ladder_data")
    public static void ladderRecipesAndOreVeinsLoad(GameTestHelper h) {
        run(h, "ladderData", () -> LadderChecks.data(h.getLevel().getServer()));
    }
}
