package io.github.neworangecatfish.btcf.villager;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The generated trade files hold exactly what data/trades.json (extractor completeness check) says. */
class TradeDataFilesTest {
    private static TradeData.Profession load(String name) throws IOException {
        try (InputStream in = TradeDataFilesTest.class.getResourceAsStream("/data/btcf/btcf_trades/" + name + ".json")) {
            assertNotNull(in, name + ".json missing");
            JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            return TradeData.parseProfession(o);
        }
    }

    @Test
    void tradeCountsPerProfessionMatchTheExtraction() throws IOException {
        Map<String, Integer> expected = Map.of("farmer", 34, "librarian", 32, "priest", 18, "blacksmith", 26, "butcher", 35);
        int total = 0;
        for (var e : expected.entrySet()) {
            TradeData.Profession p = load(e.getKey());
            assertEquals(e.getValue(), p.trades.size(), e.getKey());
            total += p.trades.size();
        }
        assertEquals(145, total, "145 top level trades (data/trades.json completeness_check.top_level_trades)");
    }

    @Test
    void tradesPerLevelMatchTheExtraction() throws IOException {
        int[][] expected = { // one row per profession (farmer, librarian, priest, blacksmith, butcher), columns are levels 1..5
                {6, 11, 9, 6, 2}, {5, 7, 7, 8, 5}, {6, 3, 3, 5, 1}, {5, 6, 7, 5, 3}, {7, 6, 8, 8, 6}};
        String[] names = {"farmer", "librarian", "priest", "blacksmith", "butcher"};
        for (int i = 0; i < names.length; i++) {
            TradeData.Profession p = load(names[i]);
            for (int level = 1; level <= 5; level++) {
                int lv = level;
                long n = p.trades.stream().filter(t -> t.level() == lv).count();
                assertEquals(expected[i][level - 1], n, names[i] + " level " + level);
            }
        }
    }

    @Test
    void everyProfessionHasALevelUpTradeForLevels1To4() throws IOException {
        for (String name : new String[] {"farmer", "librarian", "priest", "blacksmith", "butcher"}) {
            TradeData.Profession p = load(name);
            for (int level = 1; level <= 4; level++) {
                int lv = level;
                assertTrue(p.trades.stream().anyMatch(t -> t.levelUp() && t.level() == lv), name + " level-up " + level);
            }
        }
    }

    @Test
    void variantsCountMatchesTheExtraction() throws IOException {
        int leaves = 0;
        for (String name : new String[] {"farmer", "librarian", "priest", "blacksmith", "butcher"}) {
            leaves += load(name).leafCount();
        }
        // 230 name calls - 1 duplicated builder = 145 top level + 86 variants, but a variants trade is itself a name call: leaves = 145 - parents + 86
        assertEquals(213, leaves);
    }
}
