package io.github.neworangecatfish.btcf.log;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ChewedLogShapesTest {
    @Test
    void damageZeroIsOneColumn() {
        var b = ChewedLogShapes.boxes(0, false, false);
        assertEquals(1, b.size());
        assertArrayEquals(new double[] {1, 0, 1, 15, 16, 15}, b.get(0));
    }

    @Test
    void openLogIsAnHourglass() {
        var b = ChewedLogShapes.boxes(3, false, false);
        assertEquals(7, b.size()); // column, three rings at each end
        assertArrayEquals(new double[] {4, 7, 4, 12, 9, 12}, b.get(0)); // column inset 1 + 3, between 7 and 9
        assertArrayEquals(new double[] {1, 0, 1, 15, 3, 15}, b.get(1)); // bottom cap
    }

    @Test
    void joinedEndsLoseTheirCapsAndTheColumnReachesThem() {
        assertEquals(1, ChewedLogShapes.boxes(3, true, true).size());
        assertArrayEquals(new double[] {4, 0, 4, 12, 16, 12}, ChewedLogShapes.boxes(3, true, true).get(0));
        var oneSide = ChewedLogShapes.boxes(2, true, false);
        assertEquals(3, oneSide.size()); // column plus two rings at the open (top) end
        assertArrayEquals(new double[] {3, 0, 3, 13, 11, 13}, oneSide.get(0));
    }
}
