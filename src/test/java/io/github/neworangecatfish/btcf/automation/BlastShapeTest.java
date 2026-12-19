package io.github.neworangecatfish.btcf.automation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

class BlastShapeTest {
    /** A world of stone (6.0) with a few overrides; air is -1. */
    private static Map<BlockPos, Double> world = new HashMap<>();

    private static double res(BlockPos p) {
        return world.getOrDefault(p, -1.0);
    }

    private static void fill(int x0, int x1, int y0, int y1, int z0, int z1, double r) {
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) world.put(new BlockPos(x, y, z), r);
    }

    @Test
    void cubeAroundTheAnchorPlusOneMore() {
        world = new HashMap<>();
        fill(-5, 5, -5, 5, 2, 8, 6.0);
        List<BlockPos> out = BlastShape.blocks(new BlockPos(0, 0, 1), Direction.SOUTH, BlastShapeTest::res);
        // centre (0,0,2): cube x -1..1, y -1..1, z 1..3, but z=1 is air: 3*3*2 = 18 stone blocks, plus (0,0,4)
        assertEquals(19, out.size());
        assertTrue(out.contains(new BlockPos(0, 0, 4)));
        assertFalse(out.contains(new BlockPos(0, 0, 5)));
    }

    @Test
    void hardBlockBehindStopsTheExtraBlock() {
        world = new HashMap<>();
        fill(-5, 5, -5, 5, 2, 8, 6.0);
        fill(-5, 5, -5, 5, 4, 4, 1200.0); // obsidian plate at z=4
        List<BlockPos> out = BlastShape.blocks(new BlockPos(0, 0, 1), Direction.SOUTH, BlastShapeTest::res);
        assertEquals(18, out.size()); // the cube only; (centre+F) = z 3 is soft, far cell z=4 is obsidian and stays
        assertFalse(out.contains(new BlockPos(0, 0, 4)));
    }

    @Test
    void anchoredToHardBlockUsesItsOwnCell() {
        world = new HashMap<>();
        fill(-5, 5, -5, 5, 1, 1, 1200.0); // obsidian at z=1
        fill(-5, 5, -5, 5, -4, 0, 6.0);   // stone behind the charge cell
        List<BlockPos> out = BlastShape.blocks(new BlockPos(0, 0, 0), Direction.SOUTH, BlastShapeTest::res);
        // the charge cell itself holds stone here (z=0): centre = S, cube z -1..1: 9 + 9 stone, plus nothing for z=1 (obsidian)
        assertTrue(out.contains(new BlockPos(0, 0, 0)));
        assertFalse(out.contains(new BlockPos(0, 0, 1)));
        assertEquals(18, out.size());
    }

    @Test
    void nothingBreaksWhenTheChargeCellIsHard() {
        world = new HashMap<>();
        fill(-2, 2, -2, 2, -2, 2, 1200.0);
        assertTrue(BlastShape.blocks(new BlockPos(0, 0, 0), Direction.DOWN, BlastShapeTest::res).isEmpty());
    }

    @Test
    void waterAndLavaCountAsHard() {
        world = new HashMap<>();
        fill(-2, 2, -2, 2, 2, 4, 100.0); // fluids have 100
        List<BlockPos> out = BlastShape.blocks(new BlockPos(0, 0, 1), Direction.SOUTH, BlastShapeTest::res);
        assertTrue(out.isEmpty());
    }
}
