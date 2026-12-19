package io.github.neworangecatfish.btcf.log;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Box geometry of chewed logs and charred stumps (BTW {@code ChewedLogBlock.initModels}), in sixteenths, for a log standing on
 * the Y axis. Damage d is an hourglass: caps (inset 1, 3 high), ring 1 (inset 2, 2 high, d >= 2), ring 2 (inset 3, 2 high,
 * d == 3) at each open end and a centre column (inset 1 + d) between them. An end that joins another log has no cap or rings
 * and the column reaches the end. Damage 0 is one column inset 1. {@code tools/gen_log_models.py} writes the same boxes as models.
 */
public final class ChewedLogShapes {
    private ChewedLogShapes() {}

    /** Boxes as {x0, y0, z0, x1, y1, z1}. */
    public static List<double[]> boxes(int damage, boolean joinNeg, boolean joinPos) {
        List<double[]> out = new ArrayList<>();
        if (damage == 0) {
            out.add(box(1, 0, 16));
            return out;
        }
        double h0 = 3.0 + 2.0 * (damage - 1);
        out.add(box(1 + damage, joinNeg ? 0 : h0, joinPos ? 16 : 16 - h0));
        double[][] layers = {{1, 0, 3}, {2, 3, 5}, {3, 5, 7}};
        for (int i = 0; i < Math.min(damage, 3); i++) {
            double[] l = layers[i];
            if (!joinNeg) out.add(box(l[0], l[1], l[2]));
            if (!joinPos) out.add(box(l[0], 16 - l[2], 16 - l[1]));
        }
        return out;
    }

    private static double[] box(double inset, double y0, double y1) {
        return new double[] {inset, y0, inset, 16 - inset, y1, 16 - inset};
    }

    /** The union of the boxes for the given axis; the positive end is the high end of the axis. */
    public static VoxelShape shape(Direction.Axis axis, List<double[]> boxes) {
        VoxelShape s = Shapes.empty();
        for (double[] b : boxes) {
            double[] r = switch (axis) {
                case X -> new double[] {b[1], b[0], b[2], b[4], b[3], b[5]};
                case Z -> new double[] {b[0], b[2], b[1], b[3], b[5], b[4]};
                default -> b;
            };
            s = Shapes.or(s, net.minecraft.world.level.block.Block.box(r[0], r[1], r[2], r[3], r[4], r[5]));
        }
        return s;
    }
}
