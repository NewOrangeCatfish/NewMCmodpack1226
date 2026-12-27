package io.github.neworangecatfish.btcf.placedtool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

class ToolPoseTest {
    @Test
    void aSwordInANorthWallLiesAtMidHeightHalfSunkIn() {
        double[] c = ToolPose.of(ToolPose.Kind.SWORD, Direction.NORTH, 0).iconCentre();
        assertEquals(0.5, c[0], 0.001);
        assertEquals(0.53, c[1], 0.01);
        assertEquals(0.08, c[2], 0.01);
    }

    @Test
    void everyWallToolSitsNearItsWallAndEveryIconStaysInTheBlock() {
        for (ToolPose.Kind kind : ToolPose.Kind.values()) {
            for (Direction attached : Direction.values()) {
                for (int turn = 0; turn < 4; turn++) {
                    double[] c = ToolPose.of(kind, attached, turn).iconCentre();
                    for (double v : c) assertTrue(v > -0.1 && v < 1.1, kind + " " + attached + " " + turn + " " + v);
                    if (attached.getAxis().isHorizontal() && kind != ToolPose.Kind.CHISEL) {
                        int i = attached.getAxis() == Direction.Axis.X ? 0 : 2;
                        double fromWall = attached.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1.0 - c[i] : c[i];
                        assertTrue(fromWall < 0.5, kind + " " + attached + " is " + fromWall + " from its wall");
                    }
                }
            }
        }
    }
}
