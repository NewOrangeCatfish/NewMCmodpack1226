package io.github.neworangecatfish.btcf.brick;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Shape and axis shared by the two brick blocks (BTW CE: 12 x 4 x 6 sixteenths, lying along one axis). */
public final class BrickShape {
    public static final EnumProperty<Direction.Axis> AXIS = EnumProperty.create("axis", Direction.Axis.class, Direction.Axis.X, Direction.Axis.Z);
    /** Brick lying along X: x 2..14, z 5..11 (BTW "I aligned"). */
    public static final VoxelShape ALONG_X = Block.box(2, 0, 5, 14, 4, 11);
    public static final VoxelShape ALONG_Z = Block.box(5, 0, 2, 11, 4, 14);

    private BrickShape() {}

    public static VoxelShape shape(Direction.Axis axis) {
        return axis == Direction.Axis.X ? ALONG_X : ALONG_Z;
    }

    public static Direction.Axis axisFor(Direction clickedFace, Direction playerHorizontal) {
        return BrickAxis.axisFor(clickedFace, playerHorizontal);
    }
}
