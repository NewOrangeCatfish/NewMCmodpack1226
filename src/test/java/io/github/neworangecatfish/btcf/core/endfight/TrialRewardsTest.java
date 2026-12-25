package io.github.neworangecatfish.btcf.core.endfight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TrialRewardsTest {
    @Test
    void playersShareOneDragonsXp() {
        assertEquals(1000, TrialRewards.share(1));
        assertEquals(333, TrialRewards.share(3));
        assertEquals(0, TrialRewards.share(0));
    }

    @Test
    void theThreeTogetherStayWellBelowTheEnderDragon() {
        assertTrue(Element.values().length * TrialRewards.XP_PER_DRAGON <= 12000 / 2);
    }
}
