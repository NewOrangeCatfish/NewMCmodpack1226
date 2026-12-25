package io.github.neworangecatfish.btcf.villager;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TradeRulesTest {
    private static List<TradeRules.Entry> pool() {
        List<TradeRules.Entry> p = new ArrayList<>();
        for (int level = 1; level <= 5; level++) {
            for (int i = 0; i < 4; i++) {
                p.add(new TradeRules.Entry("t" + level + "_" + i, level, 1.0, false, false));
            }
            if (level < 5) {
                p.add(new TradeRules.Entry("up" + level, level, 1.0, false, true));
            }
        }
        p.add(new TradeRules.Entry("must3", 3, 1.0, true, false));
        return p;
    }

    @Test
    void clientXpFillsTheVanillaBarAtBtwThresholds() {
        assertEquals(0, TradeRules.clientXp(1, 0));
        assertEquals(10, TradeRules.clientXp(1, 5));
        assertEquals(10, TradeRules.clientXp(2, 0));
        assertEquals(70, TradeRules.clientXp(2, 7));
        assertEquals(150, TradeRules.clientXp(3, 10));
        assertEquals(250, TradeRules.clientXp(4, 15));
        assertEquals(300, TradeRules.clientXp(5, 300));
        assertEquals(10, TradeRules.clientXp(1, 99), "overflow stays at the level's top");
    }

    @Test
    void xpTableMatchesData() {
        assertArrayEquals(new int[] {0, 5, 7, 10, 15, 20}, TradeRules.XP_NEEDED);
        assertEquals(15, TradeRules.xpNeeded(4));
    }

    @Test
    void maxOffersIsCapped() {
        assertEquals(1, TradeRules.maxOffers(1, 0));
        assertEquals(4, TradeRules.maxOffers(3, 1));
        assertEquals(8, TradeRules.maxOffers(5, 6));
    }

    @Test
    void firstLevelOffersLevelUpTradeAndFillsToTheCap() {
        Random r = new Random(1);
        for (int level = 1; level <= 5; level++) {
            List<String> got = TradeRules.select(pool(), level, Set.of(), r::nextDouble, r::nextInt);
            long mand = level >= 3 ? 1 : 0;
            assertEquals(TradeRules.maxOffers(level, (int) mand), got.size(), "level " + level);
            assertEquals(got.size(), Set.copyOf(got).size(), "no duplicates");
            if (level < 5) {
                assertTrue(got.contains("up" + level), "level-up trade of level " + level);
            }
            if (level >= 3) {
                assertTrue(got.contains("must3"));
            }
            for (String id : got) {
                int tl = id.equals("must3") ? 3 : Integer.parseInt(id.substring(id.startsWith("up") ? 2 : 1, id.startsWith("up") ? 3 : 2));
                assertTrue(tl <= level, id + " above level " + level);
            }
        }
    }

    @Test
    void presentTradesAreNotOfferedTwice() {
        Random r = new Random(7);
        List<String> got = TradeRules.select(pool(), 2, Set.of("up1", "t1_0"), r::nextDouble, r::nextInt);
        assertFalse(got.contains("up1"));
        assertFalse(got.contains("t1_0"));
        assertTrue(got.contains("up2"));
        assertEquals(1, got.size(), "only the level-up trade is added: the offer cap (2) is already met");
    }

    @Test
    void higherLevelTradesAreFavoured() {
        TradeRules.Entry low = new TradeRules.Entry("low", 1, 1.0, false, false);
        TradeRules.Entry high = new TradeRules.Entry("high", 4, 1.0, false, false);
        assertEquals(0.25, TradeRules.adjustedWeight(low, 4), 1e-9);
        assertEquals(1.0, TradeRules.adjustedWeight(high, 4), 1e-9);
        // statistically: at level 4 with one slot, "high" should win about 80% of the time
        Random r = new Random(3);
        int highWins = 0;
        for (int i = 0; i < 2000; i++) {
            // level 4 villager that already offers 3 trades gets one more; none of them is level-up or mandatory
            List<String> got = TradeRules.select(List.of(low, high), 4, Set.of("a", "b", "c"), r::nextDouble, r::nextInt);
            if (got.contains("high")) highWins++;
        }
        assertTrue(highWins > 1400 && highWins < 1800, "high won " + highWins + " of 2000");
    }
}
