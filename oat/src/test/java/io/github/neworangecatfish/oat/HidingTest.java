package io.github.neworangecatfish.oat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import io.github.neworangecatfish.oat.hiding.core.OpenedLog;
import io.github.neworangecatfish.oat.hiding.core.SolidMap;
import io.github.neworangecatfish.oat.hiding.core.WallTest;
import org.junit.jupiter.api.Test;

/** The wall test must never say "hidden" for something that can be seen. */
class HidingTest {
    private static final int BUDGET = 100_000;

    private static final class World implements WallTest.Solid {
        final Set<Long> blocks = new HashSet<>();

        void fill(int x0, int y0, int z0, int x1, int y1, int z1) {
            for (int x = x0; x <= x1; x++) {
                for (int y = y0; y <= y1; y++) {
                    for (int z = z0; z <= z1; z++) {
                        blocks.add(key(x, y, z));
                    }
                }
            }
        }

        void clear(int x, int y, int z) {
            blocks.remove(key(x, y, z));
        }

        static long key(int x, int y, int z) {
            return SolidMap.key(x, 0, z) * 512 + y;
        }

        @Override
        public boolean at(int x, int y, int z) {
            return blocks.contains(key(x, y, z));
        }

        boolean hidden(double ex, double ey, double ez, double slack, double[] box) {
            return new WallTest(this).hidden(ex, ey, ez, slack, box[0], box[1], box[2], box[3], box[4], box[5], BUDGET);
        }
    }

    private static final double[] MOB = {-0.8, 0, 9.2, 0.8, 2.4, 10.8};

    @Test
    void openAirIsSeen() {
        assertFalse(new World().hidden(0.5, 1.6, 0.5, 0.3, MOB));
    }

    @Test
    void aBigWallHides() {
        World w = new World();
        w.fill(-10, -1, 5, 10, 10, 5);
        assertTrue(w.hidden(0.5, 1.6, 0.5, 0.3, MOB));
        assertTrue(w.hidden(0.5, 1.6, 0.5, 1.0, MOB));
    }

    @Test
    void oneHoleInTheWallShows() {
        World w = new World();
        w.fill(-10, -1, 5, 10, 10, 5);
        w.clear(0, 1, 5);
        assertFalse(w.hidden(0.5, 1.6, 0.5, 0.3, MOB));
    }

    @Test
    void theFloorHidesWhatIsBelow() {
        World w = new World();
        w.fill(-30, -1, -30, 30, -1, 30);
        assertTrue(w.hidden(0.5, 1.6, 0.5, 0.3, new double[] {3, -8, 3, 5, -5, 5}));
    }

    @Test
    void theWallBesideACorridorHides() {
        World w = new World();
        w.fill(2, -1, -10, 2, 6, 30);
        assertTrue(w.hidden(0.5, 1.6, 0.5, 0.3, new double[] {4, 0, 8, 5, 2, 9}));
    }

    @Test
    void twoWallsSideBySideHideTogether() {
        World w = new World();
        w.fill(-10, -1, 4, 0, 10, 4);
        w.fill(1, -1, 6, 10, 10, 6);
        w.fill(0, -1, 5, 1, 10, 5);
        assertTrue(w.hidden(0.5, 1.6, 0.5, 0.2, MOB));
    }

    @Test
    void besideASmallWallIsSeen() {
        World w = new World();
        w.fill(0, 0, 5, 0, 2, 5);
        assertFalse(w.hidden(0.5, 1.6, 0.5, 0.1, MOB));
    }

    @Test
    void nothingHidesWhatTheEyeIsInside() {
        World w = new World();
        w.fill(-3, -3, -3, 3, 3, 3);
        assertFalse(w.hidden(0.5, 0.5, 0.5, 0.3, new double[] {0, 0, 0, 1, 1, 1}));
    }

    @Test
    void anEmptyBudgetSeesEverything() {
        World w = new World();
        w.fill(-10, -1, 5, 10, 10, 5);
        assertFalse(new WallTest(w).hidden(0.5, 1.6, 0.5, 0.3, MOB[0], MOB[1], MOB[2], MOB[3], MOB[4], MOB[5], 3));
    }

    /**
     * Random worlds of walls, floors and scattered blocks with holes. Whenever the test says "hidden", thousands of lines
     * from the eye cube to the box (walked exactly, cell by cell) must all hit a block.
     */
    @Test
    void hiddenNeverDisagreesWithStraightLines() {
        Random r = new Random(1226);
        int saidHidden = 0;
        for (int world = 0; world < 6000; world++) {
            World w = new World();
            int slabs = 1 + r.nextInt(6);
            for (int i = 0; i < slabs; i++) {
                int[] from = {r.nextInt(24) - 12, r.nextInt(24) - 12, r.nextInt(24) - 12};
                int[] size = {2 + r.nextInt(14), 2 + r.nextInt(14), 2 + r.nextInt(14)};
                size[r.nextInt(3)] = r.nextInt(2);
                w.fill(from[0], from[1], from[2], from[0] + size[0], from[1] + size[1], from[2] + size[2]);
            }
            for (int i = r.nextInt(30); i > 0; i--) {
                w.clear(r.nextInt(24) - 12, r.nextInt(24) - 12, r.nextInt(24) - 12);
            }
            for (int i = r.nextInt(100); i > 0; i--) {
                int x = r.nextInt(24) - 12;
                int y = r.nextInt(24) - 12;
                int z = r.nextInt(24) - 12;
                w.fill(x, y, z, x, y, z);
            }
            double[] eye = {r.nextDouble() * 20 - 10, r.nextDouble() * 20 - 10, r.nextDouble() * 20 - 10};
            double slack = r.nextDouble() * 0.8;
            double[] box = new double[6];
            for (int a = 0; a < 3; a++) {
                box[a] = r.nextDouble() * 20 - 10;
                box[a + 3] = box[a] + 0.1 + r.nextDouble() * 3;
            }
            if (!w.hidden(eye[0], eye[1], eye[2], slack, box)) {
                continue;
            }
            saidHidden++;
            for (int ray = 0; ray < 3000; ray++) {
                double[] from = new double[3];
                double[] to = new double[3];
                for (int a = 0; a < 3; a++) {
                    from[a] = eye[a] + (pick(r) * 2 - 1) * slack;
                    to[a] = box[a] + pick(r) * (box[a + 3] - box[a]);
                }
                assertTrue(blocked(w, from, to), "world " + world + ": a line gets through to a box that was called hidden");
            }
        }
        assertTrue(saidHidden > 200, "the test hid only " + saidHidden + " boxes, too few to mean anything");
    }

    /** Favours corners and faces, where a mistake would show first. */
    private static double pick(Random r) {
        int k = r.nextInt(5);
        return k == 0 ? 0 : k == 1 ? 1 : r.nextDouble();
    }

    private static boolean blocked(World w, double[] from, double[] to) {
        int[] cell = new int[3];
        int[] step = new int[3];
        double[] next = new double[3];
        double[] per = new double[3];
        for (int a = 0; a < 3; a++) {
            cell[a] = (int) Math.floor(from[a]);
            double d = to[a] - from[a];
            step[a] = d > 0 ? 1 : -1;
            per[a] = d == 0 ? Double.POSITIVE_INFINITY : Math.abs(1 / d);
            next[a] = d == 0 ? Double.POSITIVE_INFINITY : (d > 0 ? cell[a] + 1 - from[a] : from[a] - cell[a]) * per[a];
        }
        while (true) {
            if (w.at(cell[0], cell[1], cell[2])) {
                return true;
            }
            int a = next[0] < next[1] ? (next[0] < next[2] ? 0 : 2) : (next[1] < next[2] ? 1 : 2);
            if (next[a] > 1) {
                return false;
            }
            cell[a] += step[a];
            next[a] += per[a];
        }
    }

    @Test
    void theSolidMapKeepsWhatItWasGiven() {
        SolidMap map = new SolidMap();
        WallTest.Solid reader = map.reader();
        assertFalse(reader.at(-5, 70, 33));
        assertTrue(map.wanted().contains(SolidMap.key(-1, 4, 2)));
        map.put(SolidMap.key(-1, 4, 2), null);
        assertFalse(reader.at(-5, 70, 33));
        assertFalse(map.set(-5, 70, 33, true));
        assertTrue(reader.at(-5, 70, 33));
        assertFalse(reader.at(-6, 70, 33));
        assertTrue(map.set(-5, 70, 33, false));
        assertFalse(reader.at(-5, 70, 33));
        long key = SolidMap.key(-3, -4, -5);
        assertEquals(-3, SolidMap.cubeX(key));
        assertEquals(-4, SolidMap.cubeY(key));
        assertEquals(-5, SolidMap.cubeZ(key));
    }

    @Test
    void holesAreRememberedWhereTheyWere() {
        OpenedLog log = new OpenedLog();
        long before = log.now();
        log.add(5, 5, 5, 5, 5, 5);
        assertTrue(log.openedSince(before, 0, 0, 0, 10, 10, 10));
        assertFalse(log.openedSince(before, 20, 0, 0, 30, 10, 10));
        assertFalse(log.openedSince(log.now(), 0, 0, 0, 10, 10, 10));
        for (int i = 0; i < 300; i++) {
            log.add(100, 100, 100, 100, 100, 100);
        }
        assertTrue(log.openedSince(before, 20, 0, 0, 30, 10, 10), "too old to know: must count as opened");
    }
}
