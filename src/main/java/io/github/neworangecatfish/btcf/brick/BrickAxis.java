package io.github.neworangecatfish.btcf.brick;

import net.minecraft.core.Direction;

/** Pure placement rule of the brick blocks (no block classes, so a plain JUnit test can load it). */
public final class BrickAxis {
    private BrickAxis() {}

    /**
     * Axis for a brick placed on a face: a click on a west or east face lays it along X, north or south along Z (BTW
     * isFacingIAligned: facing >= 4); a click on top or bottom lays it along the player's looking direction (inferred
     * from BTW using the player's orientation; the exact BTW rule is unknown).
     */
    public static Direction.Axis axisFor(Direction clickedFace, Direction playerHorizontal) {
        return switch (clickedFace.getAxis()) {
            case X -> Direction.Axis.X;
            case Z -> Direction.Axis.Z;
            default -> playerHorizontal.getAxis() == Direction.Axis.X ? Direction.Axis.X : Direction.Axis.Z;
        };
    }
}
