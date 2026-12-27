package io.github.neworangecatfish.oat.hiding.core;

/**
 * Is a box completely behind solid cubes? No Minecraft classes, so plain unit tests can check it against brute force.
 *
 * <p>The answer "hidden" is meant to be a proof, not a guess: every straight line from anywhere in a small cube around the
 * eye to anywhere in the box runs into a solid cube. In all doubt the answer is "not hidden".
 *
 * <p>How: take the layer of blocks cut by the plane {@code a = k + 0.5} (a is x, y or z) that lies between the eye and the
 * box. All lines from the eye cube to the box cross that plane inside one rectangle. If every block in the rectangle is
 * solid, no line gets through. When no single layer covers the whole box, the box is cut in half and each half is tested on
 * its own, so two walls side by side, or stairs of rock, also hide things.
 */
public final class WallTest {
    /** Which block cells are solid cubes that nothing can be seen through. */
    public interface Solid {
        boolean at(int x, int y, int z);
    }

    private static final int MAX_DEPTH = 6;
    private static final double SMALLEST = 0.5;
    /** Keeps lines that graze a block edge, and rounding, on the safe side. */
    private static final double EPS = 1e-4;
    /** A plane this close to the eye cube could be in front of the camera's near plane. */
    private static final double NEAR = 0.1;

    private final Solid solid;
    private final double[] eye = new double[3];
    private double slack;
    private int budget;

    /** One instance per thread: it keeps the values of the running test. */
    public WallTest(Solid solid) {
        this.solid = solid;
    }

    /**
     * @param ex     eye position
     * @param slack  half the size of the cube around the eye for which the answer must hold
     * @param budget how many block cells may be looked at; when it runs out the answer is "not hidden"
     */
    public boolean hidden(double ex, double ey, double ez, double slack, double minX, double minY, double minZ, double maxX,
            double maxY, double maxZ, int budget) {
        eye[0] = ex;
        eye[1] = ey;
        eye[2] = ez;
        this.slack = slack;
        this.budget = budget;
        return covered(new double[] {minX, minY, minZ}, new double[] {maxX, maxY, maxZ}, 0);
    }

    private boolean covered(double[] min, double[] max, int depth) {
        for (int a = 0; a < 3; a++) {
            if (min[a] > eye[a] + slack && someLayer(a, 1, min, max)) {
                return true;
            }
            if (max[a] < eye[a] - slack && someLayer(a, -1, min, max)) {
                return true;
            }
        }
        if (depth >= MAX_DEPTH || budget <= 0) {
            return false;
        }
        int longest = 0;
        for (int a = 1; a < 3; a++) {
            if (max[a] - min[a] > max[longest] - min[longest]) {
                longest = a;
            }
        }
        double size = max[longest] - min[longest];
        if (size < SMALLEST) {
            return false;
        }
        double middle = min[longest] + size / 2;
        double[] low = max.clone();
        low[longest] = middle;
        double[] high = min.clone();
        high[longest] = middle;
        return covered(min, low, depth + 1) && covered(high, max, depth + 1);
    }

    /** Whether one layer of blocks across axis a, between the eye cube and the box, is solid wherever a line could cross it. */
    private boolean someLayer(int a, int side, double[] min, double[] max) {
        int b = a == 0 ? 1 : 0;
        int c = a == 2 ? 1 : 2;
        // Distances along a, counted from the eye towards the box.
        double nearBox = side > 0 ? min[a] - eye[a] : eye[a] - max[a];
        double farBox = side > 0 ? max[a] - eye[a] : eye[a] - min[a];
        int k = side > 0 ? (int) Math.floor(eye[a] + slack + NEAR - 0.5) + 1 : (int) Math.ceil(eye[a] - slack - NEAR - 0.5) - 1;
        for (; budget > 0; k += side) {
            double d = (k + 0.5 - eye[a]) * side;
            if (d >= nearBox) {
                return false;
            }
            // How far along a line from the eye to the box the plane is reached (0 at the eye, 1 at the box).
            double first = (d - slack) / (farBox - slack);
            double last = (d + slack) / (nearBox + slack);
            first = Math.max(0, Math.min(1, first));
            last = Math.max(0, Math.min(1, last));
            double lowB = Math.min(cross(eye[b] - slack, min[b], first), cross(eye[b] - slack, min[b], last)) - EPS;
            double highB = Math.max(cross(eye[b] + slack, max[b], first), cross(eye[b] + slack, max[b], last)) + EPS;
            double lowC = Math.min(cross(eye[c] - slack, min[c], first), cross(eye[c] - slack, min[c], last)) - EPS;
            double highC = Math.max(cross(eye[c] + slack, max[c], first), cross(eye[c] + slack, max[c], last)) + EPS;
            if (allSolid(a, k, (int) Math.floor(lowB), (int) Math.floor(highB), (int) Math.floor(lowC), (int) Math.floor(highC))) {
                return true;
            }
        }
        return false;
    }

    private static double cross(double from, double to, double t) {
        return from + (to - from) * t;
    }

    private boolean allSolid(int a, int k, int b0, int b1, int c0, int c1) {
        for (int b = b0; b <= b1; b++) {
            for (int c = c0; c <= c1; c++) {
                if (--budget < 0) {
                    return false;
                }
                boolean full = a == 0 ? solid.at(k, b, c) : a == 1 ? solid.at(b, k, c) : solid.at(b, c, k);
                if (!full) {
                    return false;
                }
            }
        }
        return true;
    }
}
