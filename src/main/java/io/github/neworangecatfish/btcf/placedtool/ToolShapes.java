package io.github.neworangecatfish.btcf.placedtool;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Selection box of a placed tool: a thin plate (2 sixteenths) against the support, 12 sixteenths across. */
public final class ToolShapes {
    private ToolShapes() {}

    private static final VoxelShape[] SHAPES = new VoxelShape[6];

    static {
        for (Direction d : Direction.values()) {
            double lo = 2.0, hi = 14.0;
            switch (d) {
                case DOWN -> SHAPES[d.ordinal()] = box(lo, 0, lo, hi, 2, hi);
                case UP -> SHAPES[d.ordinal()] = box(lo, 14, lo, hi, 16, hi);
                case NORTH -> SHAPES[d.ordinal()] = box(lo, lo, 0, hi, hi, 2);
                case SOUTH -> SHAPES[d.ordinal()] = box(lo, lo, 14, hi, hi, 16);
                case WEST -> SHAPES[d.ordinal()] = box(0, lo, lo, 2, hi, hi);
                case EAST -> SHAPES[d.ordinal()] = box(14, lo, lo, 16, hi, hi);
            }
        }
    }

    private static VoxelShape box(double x1, double y1, double z1, double x2, double y2, double z2) {
        return net.minecraft.world.level.block.Block.box(x1, y1, z1, x2, y2, z2);
    }

    /** The plate for a tool stuck to {@code attached} (the side of the support block). */
    public static VoxelShape of(Direction attached) {
        return SHAPES[attached.ordinal()];
    }

    public static VoxelShape none() {
        return Shapes.empty();
    }
}
