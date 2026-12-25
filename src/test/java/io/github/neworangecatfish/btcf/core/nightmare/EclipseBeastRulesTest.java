package io.github.neworangecatfish.btcf.core.nightmare;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EclipseBeastRulesTest {
    @Test
    void slimesSplitLessInAnEclipse() {
        assertEquals(3, EclipseBeastRules.maxSplits(false));
        assertEquals(1, EclipseBeastRules.maxSplits(true));
        assertEquals(2, EclipseBeastRules.splitBound(false, 1.0F));
        assertEquals(20, EclipseBeastRules.splitBound(true, 5.0F));
        assertEquals(2, EclipseBeastRules.childSize(false, 4));
        assertEquals(3, EclipseBeastRules.childSize(true, 4));
        assertEquals(80, EclipseBeastRules.dashThreshold(true));
        assertEquals(200, EclipseBeastRules.dashThreshold(false));
    }
}
