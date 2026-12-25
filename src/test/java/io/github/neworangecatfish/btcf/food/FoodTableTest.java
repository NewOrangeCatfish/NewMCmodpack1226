package io.github.neworangecatfish.btcf.food;

import static org.junit.jupiter.api.Assertions.*;

import io.github.neworangecatfish.btcf.core.food.DeathDropMath;
import io.github.neworangecatfish.btcf.core.food.FoodTable;
import io.github.neworangecatfish.btcf.core.food.DeathDropMath.Meat;
import org.junit.jupiter.api.Test;

class FoodTableTest {
    private final FoodTable t = FoodTable.get();

    @Test
    void tableHasAllBtwAndVanillaFoods() {
        long btcf = t.all().keySet().stream().filter(k -> k.startsWith("btcf:") && !k.startsWith("btcf:nm_")).count(); // nm_: Nightmare Mode's own
        long vanilla = t.all().keySet().stream().filter(k -> k.startsWith("minecraft:")).count();
        assertEquals(43, btcf, "43 BTW food items");
        assertEquals(25, vanilla, "25 vanilla foods BTW redefines (24 rows plus fish split into cod and salmon)");
        for (var e : t.all().entrySet()) {
            assertTrue(e.getValue().points() > 0, e.getKey());
            assertTrue(e.getValue().points() <= 60, e.getKey());
            assertTrue(e.getValue().saturation() >= 0f, e.getKey());
        }
    }

    @Test
    void shankFoodsAreTimesThree() {
        assertEquals(15, t.food("minecraft:cooked_beef").points());
        assertEquals(12, t.food("minecraft:beef").points());
        assertEquals(9, t.food("minecraft:bread").points());
        assertEquals(30, t.food("btcf:hearty_stew").points());
        assertEquals(24, t.food("btcf:steak_dinner").points());
        assertEquals(3, t.food("minecraft:apple").points());
        assertEquals(3, t.food("btcf:foul_food").points());
    }

    @Test
    void highResolutionClassesAreRawPoints() {
        assertEquals(3, t.food("minecraft:carrot").points(), "SeedFoodItem");
        assertEquals(3, t.food("minecraft:potato").points());
        assertEquals(1, t.food("btcf:brown_mushroom").points(), "MushroomItem");
        assertEquals(1, t.food("btcf:red_mushroom").points());
        assertEquals(1, t.food("btcf:cocoa_beans").points(), "CocoaBeanItem");
        assertEquals(2, t.food("btcf:mashed_melon").points(), "HighResolutionFoodItem");
        assertEquals(2, t.food("minecraft:melon_slice").points());
        assertEquals(1, t.food("minecraft:pumpkin_seeds").points());
    }

    @Test
    void poisoningAndSpecialEffects() {
        var beef = t.food("minecraft:beef");
        assertEquals(1, beef.effects().size());
        assertEquals("hunger", beef.effects().get(0).effect());
        assertEquals(1200, beef.effects().get(0).ticks());
        assertEquals(0.5f, beef.effects().get(0).chance());
        assertEquals(0.8f, t.food("minecraft:rotten_flesh").effects().get(0).chance());
        assertEquals(0.8f, t.food("btcf:foul_food").effects().get(0).chance());
        assertEquals("poison", t.food("minecraft:spider_eye").effects().get(0).effect());
        assertEquals(100, t.food("minecraft:spider_eye").effects().get(0).ticks());
        assertEquals(0.6f, t.food("minecraft:poisonous_potato").effects().get(0).chance());
        assertEquals("regeneration", t.food("minecraft:golden_apple").effects().get(0).effect());
        assertTrue(t.food("minecraft:cooked_beef").effects().isEmpty());
    }

    @Test
    void alwaysEdibleAndMeatFlags() {
        assertTrue(t.food("minecraft:cookie").alwaysEdible());
        assertTrue(t.food("minecraft:golden_apple").alwaysEdible());
        assertTrue(t.food("minecraft:pumpkin_pie").alwaysEdible());
        assertTrue(t.food("btcf:donut").alwaysEdible());
        assertTrue(t.food("btcf:chocolate").alwaysEdible());
        assertFalse(t.food("minecraft:bread").alwaysEdible());
        assertTrue(t.food("minecraft:beef").meat());
        assertFalse(t.food("minecraft:apple").meat());
    }

    @Test
    void cakeAndDeathNumbers() {
        assertEquals(4, t.cake().points());
        assertEquals(4.0f, t.cake().saturation());
        assertEquals(6, t.cake().slices());
        assertEquals(200, t.death().headRoll());
        assertEquals(5, t.death().headBelow());
        assertEquals(10800, t.death().meatWindowTicks());
        assertEquals(2, t.death().meatBase());
        assertEquals(2, t.death().meatFatDivisor());
    }

    @Test
    void vanillaNutritionRoundsUp() {
        assertEquals(5, t.food("minecraft:cooked_beef").vanillaNutrition());
        assertEquals(1, t.food("btcf:brown_mushroom").vanillaNutrition());
        assertEquals(1, t.food("minecraft:melon_slice").vanillaNutrition());
        assertEquals(15, FoodTable.fallbackPoints(5));
    }

    @Test
    void headRollRules() {
        FoodTable.Death d = t.death();
        assertTrue(DeathDropMath.headDrops(d, 4, 0, false));
        assertFalse(DeathDropMath.headDrops(d, 5, 0, false));
        assertTrue(DeathDropMath.headDrops(d, 7, 3, false), "looting 3 turns 7 into 4");
        assertTrue(DeathDropMath.headDrops(d, 199, 0, true), "battleaxe or chopping block always");
        assertFalse(DeathDropMath.headDrops(d, 199, 0, false));
        int hits = 0;
        for (int r = 0; r < d.headRoll(); r++) {
            if (DeathDropMath.headDrops(d, r, 0, false)) hits++;
        }
        assertEquals(5, hits, "5 of 200 rolls");
    }

    @Test
    void meatWindowAndKind() {
        FoodTable.Death d = t.death();
        assertTrue(DeathDropMath.meatWindowOpen(d, 0, 500), "never assigned");
        assertTrue(DeathDropMath.meatWindowOpen(d, 90000, 500), "assignment in the future (time went back)");
        assertFalse(DeathDropMath.meatWindowOpen(d, 1000, 1000 + 10799));
        assertTrue(DeathDropMath.meatWindowOpen(d, 1000, 1000 + 10800));
        assertEquals(Meat.RAW, DeathDropMath.meatKind(false, false, true));
        assertEquals(Meat.ROTTEN_FLESH, DeathDropMath.meatKind(true, true, true), "beacon wins over fire");
        assertEquals(Meat.COOKED, DeathDropMath.meatKind(false, true, true));
        assertEquals(Meat.BURNED, DeathDropMath.meatKind(false, true, false));
    }

    @Test
    void meatCountGrowsWithFat() {
        FoodTable.Death d = t.death();
        assertEquals(2, DeathDropMath.meatCount(d, 0));
        assertEquals(2, DeathDropMath.meatCount(d, 1));
        assertEquals(3, DeathDropMath.meatCount(d, 2));
        assertEquals(4, DeathDropMath.meatCount(d, 5));
    }
}
