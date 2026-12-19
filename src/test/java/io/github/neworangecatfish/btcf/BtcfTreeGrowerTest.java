package io.github.neworangecatfish.btcf;

import static org.junit.jupiter.api.Assertions.*;

import io.github.neworangecatfish.btcf.flora.BtcfTreeGrower;
import io.github.neworangecatfish.btcf.flora.BtcfTreeGrower.Choice;
import java.util.List;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/** The grower table of a BTW sapling: weights, and the 2x2 rule of the big jungle tree (data/worldgen.json "trees"). */
class BtcfTreeGrowerTest {
    private static int count(List<Choice> table, boolean big, String feature, int draws) {
        RandomSource r = RandomSource.create(1234L);
        int n = 0;
        for (int i = 0; i < draws; i++) if (BtcfTreeGrower.pick(table, big, r).equals(feature)) n++;
        return n;
    }

    @Test
    void oakSaplingMakesTheBigOakOneTimeInTen() {
        int big = count(BtcfTreeGrower.oak().choices(), false, "big_oak", 20000);
        assertTrue(big > 1700 && big < 2300, "big oak share was " + big + " of 20000");
    }

    @Test
    void spruceSaplingSplitsTaigaAndPineEvenly() {
        int pine = count(BtcfTreeGrower.spruce().choices(), false, "taiga_pine", 20000);
        assertTrue(pine > 9000 && pine < 11000, "pine share was " + pine + " of 20000");
    }

    @Test
    void birchSaplingAlwaysMakesABirch() {
        assertEquals(1000, count(BtcfTreeGrower.birch().choices(), false, "birch", 1000));
    }

    @Test
    void theBigJungleTreeNeedsFourSaplings() {
        assertEquals(0, count(BtcfTreeGrower.jungle().choices(), false, "big_jungle", 5000), "never without a 2x2");
        int big = count(BtcfTreeGrower.jungle().choices(), true, "big_jungle", 20000);
        assertTrue(big > 9000 && big < 11000, "big jungle share with a 2x2 was " + big + " of 20000");
    }
}
