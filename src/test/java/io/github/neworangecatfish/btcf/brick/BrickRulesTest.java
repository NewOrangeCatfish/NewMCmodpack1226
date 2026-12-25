package io.github.neworangecatfish.btcf.brick;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

class BrickRulesTest {
    @Test
    void stageFollowsTheCounter() {
        assertEquals(0, CrudeBrickBlockEntity.stage(0));
        assertEquals(1, CrudeBrickBlockEntity.stage(1));
        // drying time is half of BTW's (grind cut): 5950 ticks
        assertEquals(5950, CrudeBrickBlockEntity.TIME_TO_COOK);
        assertEquals(1, CrudeBrickBlockEntity.stage(849));
        assertEquals(2, CrudeBrickBlockEntity.stage(850));
        assertEquals(4, CrudeBrickBlockEntity.stage(2975));
        assertEquals(7, CrudeBrickBlockEntity.stage(5949));
        assertEquals(7, CrudeBrickBlockEntity.stage(20000), "clamped");
    }

    @Test
    void sunAddsOneRainTakesTenNeverBelowZero() {
        assertEquals(11, CrudeBrickBlockEntity.step(10, true, false));
        assertEquals(11, CrudeBrickBlockEntity.step(10, true, true), "sun wins over rain");
        assertEquals(0, CrudeBrickBlockEntity.step(7, false, true));
        assertEquals(90, CrudeBrickBlockEntity.step(100, false, true));
        assertEquals(100, CrudeBrickBlockEntity.step(100, false, false), "dry shade changes nothing");
    }

    @Test
    void axisFollowsTheClickedFaceThenThePlayer() {
        assertEquals(Direction.Axis.X, BrickAxis.axisFor(Direction.EAST, Direction.NORTH));
        assertEquals(Direction.Axis.X, BrickAxis.axisFor(Direction.WEST, Direction.SOUTH));
        assertEquals(Direction.Axis.Z, BrickAxis.axisFor(Direction.NORTH, Direction.EAST));
        assertEquals(Direction.Axis.Z, BrickAxis.axisFor(Direction.UP, Direction.NORTH));
        assertEquals(Direction.Axis.X, BrickAxis.axisFor(Direction.UP, Direction.WEST));
    }
}
