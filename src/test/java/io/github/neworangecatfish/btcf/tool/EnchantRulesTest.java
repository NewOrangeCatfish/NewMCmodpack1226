package io.github.neworangecatfish.btcf.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class EnchantRulesTest {
    @Test
    void costsFollowBtw() {
        assertEquals(1, EnchantRules.requiredLevel(n -> 0, 0, 30));
        assertEquals(15, EnchantRules.requiredLevel(n -> 0, 2, 30));
        assertEquals(15, EnchantRules.requiredLevel(n -> 0, 2, 99)); // shelves above 30 do not help
        assertEquals(3, EnchantRules.requiredLevel(n -> 0, 2, 6));
        assertEquals(1, EnchantRules.requiredLevel(n -> 0, 2, 0));
        assertEquals(2, EnchantRules.requiredLevel(n -> 0, 1, 30));
        assertEquals(14, EnchantRules.requiredLevel(n -> n - 1, 1, 30)); // 2 + (13 - 1) with max 15
        assertEquals(1, EnchantRules.requiredLevel(n -> 0, 1, 2)); // max 1 gives 1
        assertEquals(2, EnchantRules.requiredLevel(n -> 5, 1, 6)); // max 3: always 2
    }

    @Test
    void cubeHoldsEveryCellButTheTable() {
        List<int[]> cube = EnchantRules.cubeOffsets();
        assertEquals(7 * 7 * 5 - 1, cube.size());
        Set<String> seen = new HashSet<>();
        for (int[] o : cube) seen.add(o[0] + "," + o[1] + "," + o[2]);
        assertTrue(seen.contains("3,2,3") && seen.contains("-3,-2,-3") && seen.contains("0,1,0"));
        assertTrue(!seen.contains("0,0,0") && !seen.contains("4,0,0"));
    }
}
