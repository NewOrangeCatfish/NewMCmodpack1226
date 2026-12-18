package io.github.neworangecatfish.btcf.block;

/** Pure box math for {@link PartBlock} (no Minecraft classes, so JUnit can test it). */
public final class PartGeometry {
    private PartGeometry() {}

    /**
     * Rotate a box (pixels, 0 to 16) like a blockstate does: x steps first, then y steps, each step 90 degrees.
     * An x step sends a point (x, y, z) to (x, z, 16 - y), a y step sends it to (16 - z, y, x).
     * The result is {x0, y0, z0, x1, y1, z1}.
     */
    public static double[] rotate(double[] b, int xSteps, int ySteps) {
        double[] lo = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
        double[] hi = {-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (int i = 0; i < 8; i++) {
            double[] p = {(i & 1) == 0 ? b[0] : b[3], (i & 2) == 0 ? b[1] : b[4], (i & 4) == 0 ? b[2] : b[5]};
            for (int k = 0; k < xSteps; k++) p = new double[]{p[0], p[2], 16 - p[1]};
            for (int k = 0; k < ySteps; k++) p = new double[]{16 - p[2], p[1], p[0]};
            for (int d = 0; d < 3; d++) {
                lo[d] = Math.min(lo[d], p[d]);
                hi[d] = Math.max(hi[d], p[d]);
            }
        }
        return new double[]{lo[0], lo[1], lo[2], hi[0], hi[1], hi[2]};
    }
}
