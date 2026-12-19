package io.github.neworangecatfish.btcf.automation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class WaterSourceTest {
    /** A tiny world: positions with a water level, and pumps that feed the water above them. */
    private static class Fake implements WaterSource.Grid {
        final Map<BlockPos, Integer> water = new HashMap<>();
        final Map<BlockPos, BlockPos> feeding = new HashMap<>(); // water pos -> intake of the pump below

        Fake put(int x, int y, int z, int level) {
            water.put(new BlockPos(x, y, z), level);
            return this;
        }

        @Override
        public int level(BlockPos pos) {
            return water.getOrDefault(pos, -1);
        }

        @Override
        public BlockPos feedingPumpIntake(BlockPos waterPos) {
            return feeding.get(waterPos);
        }
    }

    @Test
    void sourceBlockIsValid() {
        assertTrue(WaterSource.hasValidSource(new Fake().put(0, 0, 0, 0), new BlockPos(0, 0, 0), 4));
    }

    @Test
    void flowingWaterWithoutAnythingBehindItIsInvalid() {
        assertFalse(WaterSource.hasValidSource(new Fake().put(0, 0, 0, 3), new BlockPos(0, 0, 0), 128));
    }

    @Test
    void waterFlowsDownhillFromASource() {
        // 0 1 2 3 along x: the source is at x=0, the pump drinks at x=3
        Fake g = new Fake().put(0, 0, 0, 0).put(1, 0, 0, 1).put(2, 0, 0, 2).put(3, 0, 0, 3);
        assertTrue(WaterSource.hasValidSource(g, new BlockPos(3, 0, 0), 128));
    }

    @Test
    void reachCanBeTooShort() {
        // the source is 6 hops away but the budget is 4: the walk uses its whole budget and counts as valid
        Fake g = new Fake();
        for (int x = 0; x <= 7; x++) g.put(x, 0, 0, x == 0 ? 0 : Math.min(x, 7));
        assertTrue(WaterSource.hasValidSource(g, new BlockPos(7, 0, 0), 4));
        // with a budget of 100 it must really find the source; remove it and the water is orphaned
        g.put(0, 0, 0, 7);
        assertFalse(WaterSource.hasValidSource(g, new BlockPos(7, 0, 0), 100));
    }

    @Test
    void fallingWaterLooksUpward() {
        // a column: source at y=3, falling water (8) at y=2 and y=1; start at y=1
        Fake g = new Fake().put(0, 3, 0, 0).put(0, 2, 0, 8).put(0, 1, 0, 8);
        assertTrue(WaterSource.hasValidSource(g, new BlockPos(0, 1, 0), 128));
        g.water.put(new BlockPos(0, 3, 0), 5);
        assertFalse(WaterSource.hasValidSource(g, new BlockPos(0, 1, 0), 128));
    }

    @Test
    void aSourceMadeByAPumpIsNotARealSource() {
        // pump at (0,5,0) makes a source at (0,6,0) that spreads: (1,6,0)=1, (2,6,0)=2, (3,6,0)=3, which falls to (3,5,0)=8.
        // Another pump drinks at (3,5,0). The walk goes up, along the surface to the pump's source and on to its intake.
        Fake g = new Fake().put(3, 5, 0, 8).put(3, 6, 0, 3).put(2, 6, 0, 2).put(1, 6, 0, 1).put(0, 6, 0, 0);
        g.feeding.put(new BlockPos(0, 6, 0), new BlockPos(0, 5, 1));
        g.put(0, 5, 1, 2); // the pump's intake: orphaned flowing water
        assertFalse(WaterSource.hasValidSource(g, new BlockPos(3, 5, 0), 128));
        // a real source behind the intake makes the whole chain valid
        g.put(0, 5, 2, 0);
        g.water.put(new BlockPos(0, 5, 1), 1);
        assertTrue(WaterSource.hasValidSource(g, new BlockPos(3, 5, 0), 128));
    }

    @Test
    void aPumpBelowTheStartCannotLoopBack() {
        // the pump's water is lower than where the walk began: BTW calls that valid at once
        Fake g = new Fake().put(0, 6, 0, 0).put(1, 6, 0, 1);
        g.feeding.put(new BlockPos(0, 6, 0), new BlockPos(0, 5, 1));
        assertTrue(WaterSource.hasValidSource(g, new BlockPos(1, 6, 0), 128));
    }

    @Test
    void randomDistances() {
        assertEquals(512, WaterSource.randomDistance(0));
        assertEquals(256, WaterSource.randomDistance(1));
        assertEquals(256, WaterSource.randomDistance(2));
        assertEquals(128, WaterSource.randomDistance(3));
        assertEquals(128, WaterSource.randomDistance(6));
        assertEquals(64, WaterSource.randomDistance(7));
        assertEquals(64, WaterSource.randomDistance(14));
        assertEquals(32, WaterSource.randomDistance(15));
        assertEquals(32, WaterSource.randomDistance(31));
    }
}
