package io.github.neworangecatfish.oat.memory;

import java.util.Arrays;

import io.github.neworangecatfish.oat.mixin.memory.shared_shapes.VoxelShapeAccessor;
import it.unimi.dsi.fastutil.Hash;
import it.unimi.dsi.fastutil.doubles.DoubleList;
import it.unimi.dsi.fastutil.objects.ObjectOpenCustomHashSet;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.DiscreteVoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Keeps one copy of each equal block shape. Vanilla makes a new object for every side of every block variant, mostly with
 * the same content. Only vanilla's own shape classes are compared, and the two shapes the game checks by identity (the full
 * block and the empty shape) are never swapped for anything or handed out for anything.
 */
public final class SharedShapes {
    private static final Direction.Axis[] AXES = Direction.Axis.values();

    private static final Hash.Strategy<VoxelShape> SAME_SHAPE = new Hash.Strategy<>() {
        @Override
        public int hashCode(VoxelShape shape) {
            DiscreteVoxelShape cells = ((VoxelShapeAccessor) shape).oat$cells();
            int h = shape.getClass().hashCode();
            for (Direction.Axis axis : AXES) {
                DoubleList coords = ((VoxelShapeAccessor) shape).oat$coords(axis);
                for (int i = 0; i < coords.size(); i++) {
                    h = h * 31 + Long.hashCode(Double.doubleToLongBits(coords.getDouble(i)));
                }
                h = (h * 31 + cells.firstFull(axis)) * 31 + cells.lastFull(axis);
            }
            for (int x = 0; x < cells.getXSize(); x++) {
                for (int y = 0; y < cells.getYSize(); y++) {
                    for (int z = 0; z < cells.getZSize(); z++) {
                        h = h * 31 + (cells.isFull(x, y, z) ? 1 : 0);
                    }
                }
            }
            return h;
        }

        @Override
        public boolean equals(VoxelShape a, VoxelShape b) {
            if (a == b || a == null || b == null) {
                return a == b;
            }
            if (a.getClass() != b.getClass()) {
                return false;
            }
            DiscreteVoxelShape ca = ((VoxelShapeAccessor) a).oat$cells();
            DiscreteVoxelShape cb = ((VoxelShapeAccessor) b).oat$cells();
            if (ca.getXSize() != cb.getXSize() || ca.getYSize() != cb.getYSize() || ca.getZSize() != cb.getZSize()) {
                return false;
            }
            for (Direction.Axis axis : AXES) {
                if (ca.firstFull(axis) != cb.firstFull(axis) || ca.lastFull(axis) != cb.lastFull(axis)) {
                    return false;
                }
                DoubleList x = ((VoxelShapeAccessor) a).oat$coords(axis);
                DoubleList y = ((VoxelShapeAccessor) b).oat$coords(axis);
                if (x.size() != y.size()) {
                    return false;
                }
                for (int i = 0; i < x.size(); i++) {
                    if (Double.doubleToLongBits(x.getDouble(i)) != Double.doubleToLongBits(y.getDouble(i))) {
                        return false;
                    }
                }
            }
            for (int x = 0; x < ca.getXSize(); x++) {
                for (int y = 0; y < ca.getYSize(); y++) {
                    for (int z = 0; z < ca.getZSize(); z++) {
                        if (ca.isFull(x, y, z) != cb.isFull(x, y, z)) {
                            return false;
                        }
                    }
                }
            }
            return true;
        }
    };

    private static final Hash.Strategy<VoxelShape[]> SAME_SIDES = new Hash.Strategy<>() {
        @Override
        public int hashCode(VoxelShape[] sides) {
            int h = 1;
            for (VoxelShape s : sides) {
                h = h * 31 + System.identityHashCode(s);
            }
            return h;
        }

        @Override
        public boolean equals(VoxelShape[] a, VoxelShape[] b) {
            if (a == b || a == null || b == null || a.length != b.length) {
                return a == b;
            }
            for (int i = 0; i < a.length; i++) {
                if (a[i] != b[i]) {
                    return false;
                }
            }
            return true;
        }
    };

    private static final ObjectOpenCustomHashSet<VoxelShape> SHAPES = new ObjectOpenCustomHashSet<>(SAME_SHAPE);
    private static final ObjectOpenCustomHashSet<VoxelShape[]> SIDES = new ObjectOpenCustomHashSet<>(SAME_SIDES);
    private static final ObjectOpenCustomHashSet<boolean[]> FLAGS = new ObjectOpenCustomHashSet<>(new Hash.Strategy<boolean[]>() {
        @Override
        public int hashCode(boolean[] a) {
            return Arrays.hashCode(a);
        }

        @Override
        public boolean equals(boolean[] a, boolean[] b) {
            return Arrays.equals(a, b);
        }
    });

    private SharedShapes() {}

    private static boolean comparable(VoxelShape shape) {
        if (shape == null || shape == Shapes.block() || shape == Shapes.empty()) {
            return false;
        }
        String name = shape.getClass().getName();
        // by package and simple name, which are the same in the game and in development
        return name.equals(ARRAY) || name.equals(CUBE) || name.equals(SLICE);
    }

    private static final String ARRAY = net.minecraft.world.phys.shapes.ArrayVoxelShape.class.getName();
    private static final String CUBE = net.minecraft.world.phys.shapes.CubeVoxelShape.class.getName();
    private static final String SLICE = net.minecraft.world.phys.shapes.SliceShape.class.getName();

    public static synchronized VoxelShape share(VoxelShape shape) {
        return comparable(shape) ? SHAPES.addOrGet(shape) : shape;
    }

    /** True for a shape that is the kept copy, so what hangs off it may be shared too without growing without end. */
    public static synchronized boolean isShared(VoxelShape shape) {
        return comparable(shape) && SHAPES.get(shape) == shape;
    }

    /** The six side shapes of a variant; the array is never written after the game made it. */
    public static synchronized VoxelShape[] shareSides(VoxelShape[] sides) {
        if (sides == null) {
            return null;
        }
        for (int i = 0; i < sides.length; i++) {
            sides[i] = share(sides[i]);
        }
        return SIDES.addOrGet(sides);
    }

    public static synchronized boolean[] shareFlags(boolean[] flags) {
        return flags == null ? null : FLAGS.addOrGet(flags);
    }
}
